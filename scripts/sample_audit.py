"""Draw a reproducible random sample of N transcribed questions for the Stage 3 scan audit.
Usage: sample_audit.py N seed > args.json"""
import glob, json, random, sys
n, seed = int(sys.argv[1]), int(sys.argv[2])
pool = []
for f in sorted(glob.glob("data/questions_raw/*.json")):
    d = json.load(open(f, encoding="utf-8"))
    last = max(q["page"] for q in d["questions"])
    pool += [{"s": d["stem"], "n": q["number"], "pg": q["page"]} for q in d["questions"]]
sample = random.Random(seed).sample(pool, n)
print(json.dumps({"batches": [sample[i:i + 10] for i in range(0, n, 10)]}, separators=(",", ":")))
