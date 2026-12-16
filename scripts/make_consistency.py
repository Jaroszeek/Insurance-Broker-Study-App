"""Consistency pass after stage 8: related questions answered in different batches must agree.

make_consistency.py groups  -> data/consistency/group_XX.json (+ data/tasks/consistency_args.json)
Related = similar text (merge report, ratio >= 0.9) or the same set of option texts. Groups of 2+ questions,
packed into files of <= 12 questions. Each file is checked by one agent (scripts/workflows/consistency.js).
"""
import glob
import json
import os
import sys
from collections import defaultdict

merged = {q["id"]: q for q in json.load(open("data/questions_merged.json", encoding="utf-8"))}
report = json.load(open("data/merge_report.json", encoding="utf-8"))
expl = {}
for f in sorted(glob.glob("data/explanations/batch_*.json")):
    d = json.load(open(f, encoding="utf-8"))
    if d["batch"] < 9000:
        for e in d["questions"]:
            expl[e["id"]] = e

parent = {}


def find(x):
    parent.setdefault(x, x)
    while parent[x] != x:
        parent[x] = parent[parent[x]]
        x = parent[x]
    return x


def union(a, b):
    parent[find(a)] = find(b)


for p in report["similarButSeparate"]:
    union(p["a"], p["b"])
by_opts = defaultdict(list)
for q in merged.values():
    by_opts[tuple(sorted(o["text"].strip().lower() for o in q["options"]))].append(q["id"])
for ids in by_opts.values():
    for x in ids[1:]:
        union(ids[0], x)

# Families of market terms with conflicting definitions (found in stage 6): answer them together.
import re
fam = [q["id"] for q in merged.values() if re.search(r"\b(EML|PML|MPL)\b", q["text"] + " ".join(o["text"] for o in q["options"]))]
for x in fam[1:]:
    union(fam[0], x)

groups = defaultdict(list)
for x in parent:
    groups[find(x)].append(x)
groups = [sorted(g) for g in groups.values() if len(g) > 1]
groups.sort(key=lambda g: (merged[g[0]]["topic"], g[0]))

files, cur = [], []
for g in groups:
    if cur and sum(map(len, cur)) + len(g) > max(12, len(g)):
        files.append(cur); cur = []
    cur.append(g)
if cur:
    files.append(cur)

os.makedirs("data/consistency", exist_ok=True)
names = []
for i, f in enumerate(files, 1):
    out = []
    for g in f:
        out.append([dict(id=x, topic=merged[x]["topic"], text=merged[x]["text"],
                         options=[{"id": o["id"], "text": o["text"]} for o in merged[x]["options"]],
                         examDates=sorted({o["examDate"] for o in merged[x]["occurrences"]}),
                         **{k: (expl.get(x) or {}).get(k) for k in ("officialOptionId", "currentOptionId", "status", "statusNote", "explanation", "lawChange")})
                    for x in g])
    name = f"data/consistency/group_{i:02d}.json"
    json.dump({"groups": out}, open(name, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    names.append(name)
json.dump({"today": sys.argv[2] if len(sys.argv) > 2 else None, "files": names}, open("data/tasks/consistency_args.json", "w"), indent=1)
print(f"{len(groups)} groups, {sum(map(len, groups))} questions, {len(names)} files")
