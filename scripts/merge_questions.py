"""Stage 4: merge identical questions across sets and sessions, compare keys by answer CONTENT.
Input: data/questions_raw/*.json. Output: data/questions_merged.json, data/merge_report.json.
Merge rule: same question text and the same SET of four option texts (order irrelevant), compared
after normalising case, quote style, whitespace, punctuation and Polish diacritics (KNF typos such as
"ubezpieczajacemu"). Any other difference (a number, "nie", a different word) keeps questions apart."""
import collections, difflib, glob, json, re, unicodedata

def base(s):
    s = unicodedata.normalize("NFKD", s.replace("ł", "l").replace("Ł", "L"))
    s = "".join(c for c in s if not unicodedata.combining(c)).lower()
    s = re.sub(r"[^\w%§]+", " ", s)
    return " ".join(s.split())

def qkey(q):
    return base(q["text"]) + " || " + " | ".join(sorted(base(o) for o in q["options"].values()))

NOSHUFFLE = re.compile(
    r"(powyższ|wszystkie\s+(?:wymienione|odpowiedzi)|żadn[aey]\s+z|żadna\s+odpowied|odpowied\w*\s+[a-d]\b|"
    r"\b[a-d]\s*\)?\s*(?:i|oraz|,|-|–|lub)\s*[a-d]\b\s*\)?|\bodp\.\s*[a-d]|tylko\s+[a-d]\b|wyżej)", re.I)

def no_shuffle(options):
    return any(NOSHUFFLE.search(o) for o in options)

raw = []
for f in sorted(glob.glob("data/questions_raw/*.json")):
    d = json.load(open(f, encoding="utf-8"))
    for q in d["questions"]:
        raw.append({**q, "examDate": d["examDate"], "set": d["set"], "stem": d["stem"]})

groups = collections.OrderedDict()
for q in sorted(raw, key=lambda q: (q["examDate"], q["set"], q["number"]), reverse=True):  # newest first
    groups.setdefault(qkey(q), []).append(q)

# --- typo-level merging (KNF prints the same question with different typos/spacing in other sets/years)
def loose(s):
    return base(s).replace(" ", "")

def lev(a, b):
    prev = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        cur = [i]
        for j, cb in enumerate(b, 1):
            cur.append(min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (ca != cb)))
        prev = cur
    return prev[-1]

NEG = {"nie", "niе", "bez", "tylko", "wylacznie", "zawsze", "nigdy", "co", "do", "zasady"}

def typo_level(ta, tb):
    """True if token lists differ only by typo-level word edits."""
    sm = difflib.SequenceMatcher(None, ta, tb, autojunk=False)
    for op, i1, i2, j1, j2 in sm.get_opcodes():
        if op == "equal":
            continue
        A, B = ta[i1:i2], tb[j1:j2]
        if "".join(A) == "".join(B):          # split/joined words
            continue
        if op != "replace" or len(A) != len(B):
            return False
        for x, y in zip(A, B):
            if x == y:
                continue
            if re.search(r"\d", x + y) or x in NEG or y in NEG or min(len(x), len(y)) < 4 or lev(x, y) > 2:
                return False
    return True

def flat_tokens(q):
    return (base(q["text"]) + " || " + " | ".join(sorted(base(o) for o in q["options"].values()))).split()

keys = list(groups)
parent = {k: k for k in keys}
def find(k):
    while parent[k] != k:
        parent[k] = parent[parent[k]]; k = parent[k]
    return k
by_loose = {}
for k in keys:
    lk = loose(groups[k][0]["text"]) + "|" + "|".join(sorted(loose(o) for o in groups[k][0]["options"].values()))
    if lk in by_loose:
        parent[find(k)] = find(by_loose[lk])
    else:
        by_loose[lk] = k
buckets = collections.defaultdict(list)
for k in keys:
    buckets[base(groups[k][0]["text"])[:20]].append(k)
typo_merges = []
for ks in buckets.values():
    for x in range(len(ks)):
        for y in range(x + 1, len(ks)):
            a, b = ks[x], ks[y]
            if find(a) == find(b):
                continue
            if difflib.SequenceMatcher(None, a, b).ratio() > 0.9 and typo_level(flat_tokens(groups[a][0]), flat_tokens(groups[b][0])):
                typo_merges.append((groups[a][0]["text"][:80], groups[b][0]["text"][:80]))
                parent[find(b)] = find(a)
merged_groups = collections.OrderedDict()
for k in keys:
    merged_groups.setdefault(find(k), []).extend(groups[k])
groups = collections.OrderedDict((k, sorted(v, key=lambda q: (q["examDate"], q["set"], q["number"]), reverse=True))
                                 for k, v in merged_groups.items())

def map_options(head, q):
    """Map occurrence letters to head option ids by content (exact, loose, then closest)."""
    hl = {L: loose(head["options"][L]) for L in "ABCD"}
    out, used = {}, set()
    # exact matches first, so that a reworded option cannot take another option's exact counterpart (q_000734)
    for L in "ABCD":
        cand = [H for H in "ABCD" if hl[H] == loose(q["options"][L]) and H not in used]
        if cand:
            out[L] = f"o{'ABCD'.index(cand[0]) + 1}"; used.add(cand[0])
    for L in "ABCD":
        if L not in out:
            H = max((H for H in "ABCD" if H not in used), key=lambda H: difflib.SequenceMatcher(None, hl[H], loose(q["options"][L])).ratio())
            out[L] = f"o{'ABCD'.index(H) + 1}"; used.add(H)
    return out

merged, key_issues = [], []
for i, (k, occ) in enumerate(groups.items(), 1):
    head = occ[0]                                        # newest occurrence: canonical literal text
    options = [{"id": f"o{j}", "text": head["options"][L]} for j, L in enumerate("ABCD", 1)]
    occurrences, answers = [], []
    for q in occ:
        letter_to_id = map_options(head, q)
        oid = letter_to_id.get(q["officialLetter"]) if q["officialLetter"] else None
        occurrences.append({"examDate": q["examDate"], "set": q["set"], "number": q["number"],
                            "officialLetter": q["officialLetter"], "optionOrder": [letter_to_id[L] for L in "ABCD"]})
        if oid:
            answers.append((q["examDate"], q["set"], q["number"], oid))
    distinct = sorted({a[3] for a in answers})
    official = answers[0][3] if answers else None        # newest keyed occurrence
    note = None
    if len(distinct) > 1:
        by_date = collections.defaultdict(set)
        for d, s, n, oid in answers:
            by_date[d].add(oid)
        same_session = [d for d, ids in by_date.items() if len(ids) > 1]
        kind = "same_session" if same_session else "across_sessions"
        key_issues.append({"id": f"q_{i:06d}", "kind": kind, "answers": [
            {"examDate": d, "set": s, "number": n, "optionId": oid,
             "text": next(o["text"] for o in options if o["id"] == oid)} for d, s, n, oid in answers]})
        note = ("Rozbieżne klucze KNF w różnych sesjach: " if kind == "across_sessions" else
                "Rozbieżne klucze KNF w tej samej sesji: ") + "; ".join(
            f"{d} zest. {s} pyt. {n} → {oid}" for d, s, n, oid in answers)
    merged.append({
        "id": f"q_{i:06d}", "occurrences": occurrences, "topic": None,
        "text": head["text"], "options": options,
        "shuffleOptions": not no_shuffle([o["text"] for o in options]),
        "officialOptionId": official, "currentOptionId": official,
        "status": None, "statusNote": note, "explanation": None})

# similar-but-separate pairs (for the report): same options set or very similar text
near = []
bykey = [" ".join(flat_tokens(g[0])) for g in groups.values()]
texts = [base(g[0]["text"]) for g in groups.values()]
buckets = collections.defaultdict(list)
for idx, t in enumerate(texts):
    buckets[t[:25]].append(idx)
for idxs in buckets.values():
    for a in range(len(idxs)):
        for b in range(a + 1, len(idxs)):
            i, j = idxs[a], idxs[b]
            r = difflib.SequenceMatcher(None, bykey[i], bykey[j]).ratio()
            if r > 0.93:
                near.append({"a": merged[i]["id"], "b": merged[j]["id"], "ratio": round(r, 3)})

topics = collections.Counter(q["topic"] for q in merged)
report = {"rawQuestions": len(raw), "mergedQuestions": len(merged), "typoLevelMerges": typo_merges,
          "noShuffle": sum(not q["shuffleOptions"] for q in merged),
          "withoutKnfKey": sum(q["officialOptionId"] is None for q in merged),
          "occurrenceHistogram": dict(sorted(collections.Counter(len(q["occurrences"]) for q in merged).items())),
          "keyDiscrepancies": key_issues, "similarButSeparate": near}
json.dump(merged, open("data/questions_merged.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
json.dump(report, open("data/merge_report.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(f"raw {len(raw)} -> merged {len(merged)}; no-shuffle {report['noShuffle']}; without KNF key {report['withoutKnfKey']}; "
      f"key discrepancies {len(key_issues)} (same session {sum(k['kind'] == 'same_session' for k in key_issues)}); "
      f"similar-but-separate pairs {len(near)}; occurrences {report['occurrenceHistogram']}")
