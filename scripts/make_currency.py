"""Currency sweep: confirmed keyed questions not covered by make_resolve.py -> data/currency/in_XX.json (20 each)."""
import glob, json, os
L = lambda p: json.load(open(p, encoding="utf-8"))
Q = {q["id"]: q for q in L("data/questions_merged.json")}
done = {q["id"] for f in glob.glob("data/resolve/in_*.json") for q in L(f)["questions"]}
pick = []
for f in sorted(glob.glob("data/explanations/batch_0*.json")):
    for e in L(f)["questions"]:
        if e["status"] == "confirmed" and e["officialOptionId"] and e["id"] not in done:
            q = Q[e["id"]]
            pick.append({"id": e["id"], "topic": q["topic"], "text": q["text"], "options": [{"id": o["id"], "text": o["text"]} for o in q["options"]],
                         "examDates": sorted({o["examDate"] for o in q["occurrences"]}), "currentOptionId": e["currentOptionId"],
                         "whyCorrect": e["explanation"]["whyCorrect"], "sources": [f"{s['act']}, {s['provision']}" for s in e["explanation"]["sources"]]})
pick.sort(key=lambda p: (p["topic"], p["id"]))
os.makedirs("data/currency", exist_ok=True)
n = 0
for k in range(0, len(pick), 20):
    n += 1
    json.dump({"questions": pick[k:k + 20]}, open(f"data/currency/in_{n:02d}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(pick), "questions", n, "files")
