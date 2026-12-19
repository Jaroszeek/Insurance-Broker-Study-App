"""Build resume args for scripts/workflows/explain.js from the journal(s) of stopped run(s).

Usage: resume_state.py <series_args.json> <out.json> <runId> [runId ...] [--session-checker]
For every batch, the recorded structured results of finished steps (write, solve2, reconcile, checkN, fixN, lawcheck)
are encoded compactly in bt.r and replayed by the workflow; missing steps run live. Draft files of steps that have no
recorded result (stale output of killed/limited agents) are deleted, so the assembler never mixes them in.
A step is kept only if every earlier step it depends on is kept (prefix of the batch's step sequence).
"""
import glob
import json
import os
import sys

ORDER = ["write", "solve2", "reconcile", "check1", "fix1", "check2", "fix2", "check3", "lawcheck"]
DR = "data/explanations/drafts"


def journal(run):
    d = glob.glob(os.path.expanduser(f"~/.claude/projects/*/*/subagents/workflows/{run}"))[0]
    label, res = {}, {}
    for line in open(os.path.join(d, "journal.jsonl"), encoding="utf-8"):
        e = json.loads(line)
        if e["type"] == "started":
            label[e["agentId"]] = e.get("label")
        elif e["type"] == "result" and isinstance(e.get("result"), dict):
            res[e["agentId"]] = e["result"]
    out = {}
    for a, r in res.items():
        lab = label.get(a)
        if lab:
            kind, b = lab.replace(" (fallback)", "").rsplit(" ", 1)
            out[(int(b), kind)] = r
    return out


def enc_answers(r, ids):
    m = {a["id"]: a for a in r.get("answers", [])}
    return "".join(f"{m[i]['optionId'][1]}{m[i]['confidence'][0]}" if i in m else "--" for i in ids)


def enc_checks(r, ids):
    m = {x["id"]: x for x in r.get("results", [])}
    sev = {"none": "n", "minor": "m", "major": "M", "critical": "c"}
    return "".join(f"{int(bool(m[i]['ok']))}{sev[m[i]['severity']]}{'u' if m[i].get('answerUncertain') else '-'}" if i in m else "..." for i in ids)


def main():
    session_checker = "--session-checker" in sys.argv
    series, out_path, *runs = [a for a in sys.argv[1:] if a != "--session-checker"]
    rec = {}
    for run in runs:
        rec.update(journal(run))
    args = json.load(open(series))
    stats = {"full": 0, "partial": 0, "fresh": 0}
    removed = 0
    for bt in args["batches"]:
        b, ids = bt["b"], list(bt["keys"])
        keyless = any(v is None for v in bt["keys"].values())
        r = {}
        for kind in ORDER:
            x = rec.get((b, kind))
            if x is None:
                # steps after a missing one cannot be trusted (they may not be needed or may differ)
                if kind == "solve2" and not keyless:
                    continue
                if kind == "reconcile":
                    continue  # only exists when there were disputes; the workflow decides
                break
            if kind in ("write", "solve2") or kind.startswith("fix"):
                r[kind] = enc_answers(x, ids)
            elif kind.startswith("check"):
                r[kind] = enc_checks(x, ids)
            elif kind == "reconcile":
                r[kind] = [[ids.index(d["id"]), int(d["finalOptionId"][1]), d["verdict"]] for d in x["decisions"] if d["id"] in ids]
            elif kind == "lawcheck":
                r[kind] = [[ids.index(d["id"]), int(bool(d["agree"])), d["status"]] for d in x["results"] if d["id"] in ids]
        if r:
            bt["r"] = r
        stats["fresh" if not r else ("full" if "check1" in r else "partial")] += 1
        for f in glob.glob(f"{DR}/batch_{b:04d}.*.json"):
            kind = {"writer": "write", "solver2": "solve2"}.get(f.split(".")[-2], f.split(".")[-2])
            if kind not in r:
                os.remove(f)
                removed += 1
    args.pop("checkerModel", None)
    if session_checker:
        args["checkerModel"] = ""  # strongest model unavailable (usage limit): checks run on the session model
    json.dump(args, open(out_path, "w"), separators=(",", ":"))
    print(stats, "usunięte nieaktualne szkice:", removed, "rozmiar args:", os.path.getsize(out_path))


if __name__ == "__main__":
    main()
