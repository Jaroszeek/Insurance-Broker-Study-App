"""Own practice questions: make_authored.py <workflow result.json> -> data/authored/questions.json (build_db.py picks it up)."""
import json, os, sys
res = json.load(open(sys.argv[1], encoding="utf-8"))
drop = {d["id"] for d in res["remove"]}
out, n = [], 0
for b in sorted(res["batches"], key=lambda b: b["i"]):
    for q in b["good"]:
        if q["id"] in drop:
            continue
        n += 1
        opts = [o["text"] for o in q["options"]]
        why = {w["id"]: w["why"] for w in q["whyOthersWrong"]}
        assert len(set(opts)) == 4 and set(why) == {"o1", "o2", "o3", "o4"} - {q["currentOptionId"]}, q["id"]
        out.append({"id": f"a_{n:06d}", "occurrences": [], "topic": b["t"], "text": q["text"].strip(), "options": q["options"], "shuffleOptions": True,
                    "officialOptionId": None, "currentOptionId": q["currentOptionId"], "status": "confirmed", "statusNote": None,
                    "explanation": {"summary": q["summary"], "whyCorrect": q["whyCorrect"], "whyOthersWrong": why, "sources": q["sources"]}, "lawChange": None})
os.makedirs("data/authored", exist_ok=True)
json.dump(out, open("data/authored/questions.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
from collections import Counter
print(len(out), Counter(q["topic"] for q in out), "correct longest:", sum(max(q["options"], key=lambda o: len(o["text"]))["id"] == q["currentOptionId"] for q in out))
