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

merged, key_issues = [], []
for i, (k, occ) in enumerate(groups.items(), 1):
    head = occ[0]                                        # newest occurrence: canonical literal text
    opt_ids = {base(head["options"][L]): f"o{j}" for j, L in enumerate("ABCD", 1)}
    options = [{"id": f"o{j}", "text": head["options"][L]} for j, L in enumerate("ABCD", 1)]
    occurrences, answers = [], []
    for q in occ:
        letter_to_id = {L: opt_ids[base(q["options"][L])] for L in "ABCD"}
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
bykey = list(groups.keys())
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
report = {"rawQuestions": len(raw), "mergedQuestions": len(merged),
          "noShuffle": sum(not q["shuffleOptions"] for q in merged),
          "withoutKnfKey": sum(q["officialOptionId"] is None for q in merged),
          "occurrenceHistogram": dict(sorted(collections.Counter(len(q["occurrences"]) for q in merged).items())),
          "keyDiscrepancies": key_issues, "similarButSeparate": near}
json.dump(merged, open("data/questions_merged.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
json.dump(report, open("data/merge_report.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(f"raw {len(raw)} -> merged {len(merged)}; no-shuffle {report['noShuffle']}; without KNF key {report['withoutKnfKey']}; "
      f"key discrepancies {len(key_issues)} (same session {sum(k['kind'] == 'same_session' for k in key_issues)}); "
      f"similar-but-separate pairs {len(near)}; occurrences {report['occurrenceHistogram']}")
