"""Own practice questions: make_authored.py <workflow result.json>... appends to data/authored/questions.json.

Ids of existing questions never change (the learner's progress is stored by id). At most 50 per topic.
"""
import json, os, sys
from collections import Counter

P, LIMIT = "data/authored/questions.json", 50
out = json.load(open(P, encoding="utf-8")) if os.path.exists(P) else []
per, texts, n = Counter(q["topic"] for q in out), {q["text"] for q in out}, max((int(q["id"][2:]) for q in out), default=0)
skipped = Counter()
for path in sys.argv[1:]:
    res = json.load(open(path, encoding="utf-8"))
    drop = {d["id"] for d in res["remove"]}
    good = [(b["t"], q) for b in res["batches"] for q in b["good"] if q["id"] not in drop]
    # Round-robin over batches, so the limit does not cut one whole subject.
    good.sort(key=lambda x: int(x[1]["id"].split("_")[1]))
    for t, q in good:
        why = {w["id"]: w["why"] for w in q["whyOthersWrong"]}
        assert len({o["text"] for o in q["options"]}) == 4 and set(why) == {"o1", "o2", "o3", "o4"} - {q["currentOptionId"]}, q["id"]
        if per[t] >= LIMIT or q["text"].strip() in texts:
            skipped[t] += 1
            continue
        n += 1; per[t] += 1; texts.add(q["text"].strip())
        out.append({"id": f"a_{n:06d}", "occurrences": [], "topic": t, "text": q["text"].strip(), "options": q["options"], "shuffleOptions": True,
                    "officialOptionId": None, "currentOptionId": q["currentOptionId"], "status": "confirmed", "statusNote": None,
                    "explanation": {"summary": q["summary"], "whyCorrect": q["whyCorrect"], "whyOthersWrong": why, "sources": q["sources"]}, "lawChange": None})
json.dump(out, open(P, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(out), dict(per), "over limit/duplicate:", dict(skipped))
