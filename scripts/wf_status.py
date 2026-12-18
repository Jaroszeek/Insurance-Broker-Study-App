"""Progress of a workflow run from its journal: started/finished agents per phase. Usage: wf_status.py <runId>"""
import glob, json, os, sys
from collections import Counter
d = glob.glob(os.path.expanduser(f"~/.claude/projects/*/*/subagents/workflows/{sys.argv[1]}"))[0]
started, done = {}, set()
for line in open(os.path.join(d, "journal.jsonl"), encoding="utf-8"):
    e = json.loads(line)
    if e.get("type") == "started":
        started[e["agentId"]] = e.get("phase") or e.get("label", "?").split()[0]
    elif e.get("type") in ("result", "error", "skipped"):
        done.add(e.get("agentId"))
ph = Counter(started.values()); act = Counter(p for a, p in started.items() if a not in done)
print("started", len(started), "done", len(done), "active", len(started) - len(done & set(started)))
print("by phase (started/active):", {p: f"{ph[p]}/{act.get(p, 0)}" for p in ph})
import time
now = time.time()
recent = Counter()
for a, p in started.items():
    if a in done:
        continue
    f = os.path.join(d, f"agent-{a}.jsonl")
    age = (now - os.path.getmtime(f)) / 60 if os.path.exists(f) else None
    recent["writing <5min" if age is not None and age < 5 else f"idle/none ({p})"] += 1
print("unfinished agents by transcript activity:", dict(recent))
