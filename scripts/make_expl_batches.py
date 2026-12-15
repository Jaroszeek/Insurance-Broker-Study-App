"""Build explanation batches (Stage 6 sample / Stage 8 full run).
Input files for agents contain NO answer key. Keys go only into the workflow args (never into a prompt).
Usage:
  make_expl_batches.py full            -> batches of 10, same topic, newest sessions first
  make_expl_batches.py sample N SEED   -> N questions from different topics/years (>=5 before 2021), batches of 10
Writes data/explanations/input/batch_XXXX.json and prints workflow args (JSON) to data/tasks/expl_args_<mode>.json."""
import collections, json, os, random, sys

m = json.load(open("data/questions_merged.json", encoding="utf-8"))
mode = sys.argv[1]
os.makedirs("data/explanations/input", exist_ok=True)

def newest(q):
    return max(o["examDate"] for o in q["occurrences"])

def record(q):
    return {"id": q["id"], "topic": q["topic"], "text": q["text"],
            "options": [{"id": o["id"], "text": o["text"]} for o in q["options"]],
            "examDates": sorted({o["examDate"] for o in q["occurrences"]}),
            "hasKnfKey": q["officialOptionId"] is not None}

batches = []
if mode == "full":
    done = set()
    if os.path.exists("data/tasks/expl_sample_ids.json"):
        done = set()  # sample questions are re-done in the full run with the final instructions
    by_topic = collections.defaultdict(list)
    for q in sorted(m, key=newest, reverse=True):
        by_topic[q["topic"]].append(q)
    chunks = []
    for t, qs in by_topic.items():
        for i in range(0, len(qs), 10):
            chunks.append(qs[i:i + 10])
    chunks.sort(key=lambda c: max(newest(q) for q in c), reverse=True)   # newest sessions first
    start = 1
    batches = [(start + i, c) for i, c in enumerate(chunks)]
elif mode == "sample":
    n, seed = int(sys.argv[2]), int(sys.argv[3])
    rnd = random.Random(seed)
    old = [q for q in m if min(o["examDate"] for o in q["occurrences"]) < "2021-01-01"]
    pick = rnd.sample(old, 5)
    by_topic = collections.defaultdict(list)
    for q in m:
        if q not in pick:
            by_topic[q["topic"]].append(q)
    topics = sorted(by_topic, key=lambda t: -len(by_topic[t]))
    i = 0
    while len(pick) < n:
        t = topics[i % len(topics)]; i += 1
        if by_topic[t]:
            q = by_topic[t].pop(rnd.randrange(len(by_topic[t])))
            if q not in pick:
                pick.append(q)
    pick.sort(key=lambda q: q["topic"])
    json.dump([q["id"] for q in pick], open("data/tasks/expl_sample_ids.json", "w"), indent=0)
    batches = [(9001 + i // 10, pick[i:i + 10]) for i in range(0, len(pick), 10)]

args = []
for no, qs in batches:
    json.dump({"batch": no, "questions": [record(q) for q in qs]},
              open(f"data/explanations/input/batch_{no:04d}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    args.append({"b": no, "keys": {q["id"]: q["officialOptionId"] for q in qs}})
json.dump({"batches": args}, open(f"data/tasks/expl_args_{mode}.json", "w"), separators=(",", ":"))
print(len(batches), "batches,", sum(len(c) for _, c in batches), "questions;",
      sum(1 for _, c in batches for q in c if q["officialOptionId"] is None), "without KNF key")
