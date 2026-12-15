"""Compare vision transcription with Tesseract (word-level diff over the whole file) and the
three key reads (pixel, vision A, vision B). Writes data/ocr/<stem>/merged_vision.json,
diff.json, key_compare.json.
Usage: ocr_compare.py [--variant visionfull] stem ..."""
import difflib, glob, json, re, sys, unicodedata

QUOTES = str.maketrans({"„": '"', "”": '"', "“": '"', "«": '"', "»": '"', "‘": "'", "’": "'", "`": "'",
                        "–": "-", "—": "-", "‑": "-", "−": "-"})
HEADER = re.compile(r"(PYTANIA|EGZAM|ZAKRES|ZESTAW|Data\s*:|Nazwisko|Komisji\s+Egzamin|kopiowanie|Strona\s*\d+\s*z\s*\d+)")

def norm_tok(t):
    t = unicodedata.normalize("NFC", t).translate(QUOTES)
    return t

def tess_tokens(stem, qpages):
    lines = []
    for p in qpages:
        for ln in open(f"data/pages/{stem}/p{p:02d}.tess.txt", encoding="utf-8").read().splitlines():
            if HEADER.search(ln):
                continue
            lines.append(ln.strip())
    text = ""
    for ln in lines:
        if not ln:
            continue
        if text.endswith("-") and re.search(r"\w-$", text) and ln[:1].islower():
            text = text[:-1] + ln
        else:
            text += " " + ln
    text = re.sub(r"\b[Pp]yt\s*\.?\s*\d{1,3}\b\.?", " ", text)          # question labels
    text = re.sub(r"(?<!\S)[A-Da-d]{1,2}\s*[/|]\s*", " ", text)           # option markers A/ B/ c/ Cc/ ...
    return [norm_tok(w) for w in text.split()]

def vision_tokens(qs):
    toks, where = [], []
    for q in qs:
        for field, s in [("text", q["text"])] + [(L, q["options"][L]) for L in "ABCD"]:
            for w in s.replace("\\n", " ").split():
                toks.append(norm_tok(w)); where.append((q["number"], field))
    return toks, where

def strip_p(t):
    return re.sub(r"[^\w%§]", "", t)

def compare(stem, variant="vision"):
    plan = json.load(open(f"data/ocr/{stem}/plan.json", encoding="utf-8"))
    qs, problems = {}, []
    files = sorted(glob.glob(f"data/ocr/{stem}/{variant}_c*.json"))
    for f in files:
        d = json.load(open(f, encoding="utf-8"))
        for q in d["questions"]:
            n = q["number"]
            if n in qs and qs[n] != q:
                problems.append(f"Q{n} transcribed twice differently ({f})")
            qs[n] = q
    nums = sorted(qs)
    if nums != list(range(1, 101)):
        problems.append(f"numbers: missing {sorted(set(range(1, 101)) - set(nums))}, extra {sorted(set(nums) - set(range(1, 101)))}")
    for n in nums:
        o = qs[n].get("options", {})
        if sorted(o) != list("ABCD") or not all(o[L].strip() for L in o) or not qs[n]["text"].strip():
            problems.append(f"Q{n}: bad options/text")
    ordered = [qs[n] for n in nums]
    if variant == "vision":
        json.dump({"stem": stem, "questions": ordered}, open(f"data/ocr/{stem}/merged_vision.json", "w", encoding="utf-8"),
                  ensure_ascii=False, indent=1)
    vt, where = vision_tokens(ordered)
    pages = sorted({q["page"] for q in ordered}) if variant != "vision" else plan["questionPages"]
    if variant != "vision":
        pages = list(range(min(pages), max(pages) + 1))
    tt = tess_tokens(stem, pages)
    sm = difflib.SequenceMatcher(None, vt, tt, autojunk=False)
    diffs = {}
    n_diff_words = 0
    for op, i1, i2, j1, j2 in sm.get_opcodes():
        if op == "equal":
            continue
        a, b = vt[i1:i2], tt[j1:j2]
        kind = "punct" if [strip_p(x) for x in a if strip_p(x)] == [strip_p(x) for x in b if strip_p(x)] else "word"
        loc = where[i1] if i1 < len(where) else where[-1]
        if i1 == i2 and i1 > 0:
            loc = where[i1 - 1]
        n_diff_words += max(len(a), len(b))
        diffs.setdefault(str(loc[0]), []).append({
            "field": loc[1], "kind": kind, "vision": " ".join(a), "tesseract": " ".join(b),
            "context": " ".join(vt[max(0, i1 - 5):i1]) + " [...] " + " ".join(vt[i2:i2 + 5])})
    word_q = sorted(int(k) for k, v in diffs.items() if any(d["kind"] == "word" for d in v))
    res = {"stem": stem, "variant": variant, "visionWords": len(vt), "tessWords": len(tt),
           "ratio": round(sm.ratio(), 4), "diffWords": n_diff_words, "problems": problems,
           "questionsWithWordDiff": word_q, "diffs": diffs}
    if variant == "vision":
        json.dump(res, open(f"data/ocr/{stem}/diff.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    return res

def compare_key(stem):
    plan = json.load(open(f"data/ocr/{stem}/plan.json", encoding="utf-8"))
    if not plan["keyPages"]:
        return None
    reads = {"pixel": {n: v["marked"] for n, v in plan["pixelKey"].items()}}
    headers = {}
    for r in "AB":
        try:
            d = json.load(open(f"data/ocr/{stem}/key_vision_{r}.json", encoding="utf-8"))
            reads[r] = {str(k): v for k, v in d["rows"].items()}; headers[r] = d.get("header")
        except FileNotFoundError:
            pass
    third = glob.glob(f"data/ocr/{stem}/key_vision_C.json")
    if third:
        d = json.load(open(third[0], encoding="utf-8")); reads["C"] = {str(k): v for k, v in d["rows"].items()}
    disagree = {}
    for n in map(str, range(1, 101)):
        vals = {k: v.get(n) for k, v in reads.items()}
        if len(set(vals.values())) != 1:
            disagree[n] = vals
    res = {"stem": stem, "readers": list(reads), "headers": headers, "disagreements": disagree}
    json.dump(res, open(f"data/ocr/{stem}/key_compare.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    return res

if __name__ == "__main__":
    a = sys.argv[1:]
    variant = "vision"
    if a and a[0] == "--variant":
        variant = a[1]; a = a[2:]
    for stem in a:
        r = compare(stem, variant)
        print(f"{stem} [{variant}] ratio={r['ratio']} diffWords={r['diffWords']} wordDiffQs={len(r['questionsWithWordDiff'])} problems={r['problems'][:5]}")
        if variant == "vision":
            k = compare_key(stem)
            if k:
                print(f"   key readers={k['readers']} headers={k['headers']} disagreements={k['disagreements']}")
