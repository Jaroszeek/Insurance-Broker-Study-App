"""Build resolver tasks from diff.json: questions where vision and Tesseract differ in words
(or in punctuation with content on both sides). Writes compact workflow args to stdout file.
Usage: make_resolve_tasks.py out.json stem ..."""
import json, os, sys

STRAY = {"-", "|", ".", ":", ",", "_", "—", "/", "\\", "'", '"', ";"}

def wanted(it):
    if it["kind"] == "word":
        return True
    v, t = it["vision"].strip(), it["tesseract"].strip()
    if not v and all(x in STRAY for x in t.split()):
        return False
    return bool(v) and bool(t)

out, stems = sys.argv[1], sys.argv[2:]
tasks = []
for stem in stems:
    if os.path.exists(f"data/ocr/{stem}/resolved.json"):
        continue
    d = json.load(open(f"data/ocr/{stem}/diff.json", encoding="utf-8"))
    qs = {q["number"]: q for q in json.load(open(f"data/ocr/{stem}/merged_vision.json", encoding="utf-8"))["questions"]}
    last_page = max(json.load(open(f"data/ocr/{stem}/plan.json", encoding="utf-8"))["questionPages"])
    items = []
    for n, its in sorted(d["diffs"].items(), key=lambda x: int(x[0])):
        its = [i for i in its if wanted(i)]
        if not its:
            continue
        q = qs[int(n)]
        items.append({"n": int(n), "pg": q["page"], "pg2": min(q["page"] + 1, last_page),
                      "q": {"text": q["text"], **q["options"]},
                      "d": [{"f": i["field"], "v": i["vision"], "t": i["tesseract"], "c": i["context"]} for i in its]})
    if items:
        pages = sorted({p for i in items for p in (i["pg"], i["pg2"])})
        json.dump({"stem": stem, "items": items}, open(f"data/ocr/{stem}/resolve_task.json", "w", encoding="utf-8"),
                  ensure_ascii=False, indent=1)
        tasks.append({"s": stem, "pages": pages, "nq": len(items)})
    else:
        json.dump({"stem": stem, "questions": {}}, open(f"data/ocr/{stem}/resolved.json", "w", encoding="utf-8"))
json.dump({"r": tasks}, open(out, "w", encoding="utf-8"), ensure_ascii=False)
print(len(tasks), "resolver tasks;", sum(t["nq"] for t in tasks), "questions")
print(json.dumps({"r": tasks}, separators=(",", ":")))
