"""Apply resolver corrections, settle the key from all reads, write data/questions_raw/<stem>.json,
and validate every file (Stage 3 completion check).
Usage: ocr_finalize.py [stem ...]   (default: all in manifest)"""
import collections, json, os, re, sys

manifest = {f["file"][:-4]: f for f in json.load(open("data/manifest.json", encoding="utf-8"))["files"]}
stems = sys.argv[1:] or list(manifest)
os.makedirs("data/questions_raw", exist_ok=True)

QUOTES = str.maketrans({"„": '"', "”": '"', "“": '"', "‘": "'", "’": "'"})

def clean(s):
    s = s.translate(QUOTES)  # one quote style everywhere (agents/resolvers mixed „” and "")
    lines = [re.sub(r"[ \t ]+", " ", ln).strip() for ln in s.replace("\\n", "\n").split("\n")]
    return "\n".join(ln for ln in lines if ln)

def settle_key(stem, plan):
    """Return ({n: letter or None}, problems, deviations)."""
    reads = {"pixel": {n: v["marked"] for n, v in plan["pixelKey"].items()}}
    for r in "ABC":
        p = f"data/ocr/{stem}/key_vision_{r}.json"
        if os.path.exists(p):
            reads[r] = {str(k): v for k, v in json.load(open(p, encoding="utf-8"))["rows"].items()}
    key, problems, deviations = {}, [], []
    for n in map(str, range(1, 101)):
        # third read C only covers disputed rows; it joins the vote for the rows it contains
        vals = [v.get(n) for k, v in reads.items() if k != "C" or n in v]
        c = collections.Counter(vals)
        top, cnt = c.most_common(1)[0]
        third = "C" in reads and n in reads["C"]
        if cnt == len(vals) or (third and cnt >= len(vals) - 1 and reads["C"][n] == top):
            if top is not None and len(top) == 1:
                key[n] = top
            else:
                key[n] = None; deviations.append(f"Q{n}: key row marks = '{top}' (no single answer marked)")
        else:
            key[n] = None; problems.append(f"Q{n}: key reads disagree {dict(zip([k for k in reads if k != 'C' or n in reads[k]], vals))}")
    return key, problems, deviations, reads

report = {}
for stem in stems:
    plan = json.load(open(f"data/ocr/{stem}/plan.json", encoding="utf-8"))
    mv = {q["number"]: q for q in json.load(open(f"data/ocr/{stem}/merged_vision.json", encoding="utf-8"))["questions"]}
    res_path = f"data/ocr/{stem}/resolved.json"
    problems, deviations = [], []
    if not os.path.exists(res_path):
        problems.append("resolved.json missing")
        resolved = {}
    else:
        resolved = json.load(open(res_path, encoding="utf-8"))["questions"]
    task_path = f"data/ocr/{stem}/resolve_task.json"
    if os.path.exists(task_path):
        asked = {str(i["n"]) for i in json.load(open(task_path, encoding="utf-8"))["items"]}
        missing = asked - set(resolved)
        if missing:
            problems.append(f"resolver skipped questions {sorted(missing, key=int)}")
    for n, r in resolved.items():
        for f, v in r.get("fields", {}).items():
            if f == "text":
                mv[int(n)]["text"] = v
            elif f in "ABCD":
                mv[int(n)]["options"][f] = v
            else:
                problems.append(f"Q{n}: unknown field {f}")
    key, reads = {}, {}
    if plan["keyPages"]:
        key, kp, kd, reads = settle_key(stem, plan)
        problems += kp; deviations += kd
        m = manifest[stem]
        for r in "AB":
            p = f"data/ocr/{stem}/key_vision_{r}.json"
            if os.path.exists(p):
                h = json.load(open(p, encoding="utf-8")).get("header") or {}
                want_set = {"I": "1", "II": "2"}[m["set"]]
                if str(h.get("set")) not in (want_set, m["set"]):
                    deviations.append(f"key header (reader {r}) set={h.get('set')} vs manifest {m['set']}")
                if h.get("date") and h["date"] != m["examDate"]:
                    deviations.append(f"key header (reader {r}) date={h.get('date')} vs page heading {m['examDate']}")
    qs = []
    for n in range(1, 101):
        q = mv.get(n)
        if q is None:
            problems.append(f"Q{n} missing"); continue
        opts = {L: clean(q["options"].get(L, "")) for L in "ABCD"}
        rec = {"number": n, "text": clean(q["text"]), "options": opts,
               "officialLetter": key.get(str(n)) if plan["keyPages"] else None, "page": q.get("page")}
        if not rec["text"] or not all(opts.values()):
            problems.append(f"Q{n}: empty text/option")
        if plan["keyPages"] and rec["officialLetter"] not in ("A", "B", "C", "D"):
            if not any(d.startswith(f"Q{n}:") for d in deviations):
                problems.append(f"Q{n}: no key letter")
        qs.append(rec)
    if not plan["keyPages"]:
        deviations.append("brak klucza w pliku KNF (sesja 2025+)")
    if sorted(mv) != list(range(1, 101)):
        problems.append(f"numbering {sorted(set(mv) ^ set(range(1, 101)))}")
    m = manifest[stem]
    json.dump({"stem": stem, "examDate": m["examDate"], "set": m["set"], "hasKey": bool(plan["keyPages"]),
               "questions": qs}, open(f"data/questions_raw/{stem}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    report[stem] = {"problems": problems, "deviations": deviations}
    print(f"{stem}: {'OK' if not problems else 'PROBLEMS'} {problems[:6]} deviations={deviations[:4]}")
bad = [s for s, r in report.items() if r["problems"]]
print(f"\n{len(report) - len(bad)}/{len(report)} files pass" + (f"; failing: {bad}" if bad else ""))
if len(sys.argv) == 1:
    json.dump(report, open("data/ocr_validation.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
sys.exit(1 if bad else 0)
