"""Stage 8 audit.

make_audit.py sample <seed> [n=150]  -> data/audit/audit_XX_q.json (question only) + audit_XX_full.json (app answer + explanation)
make_audit.py score <results.json>   -> error rate (substantive_error / n), per stratum; writes data/audit/summary.json
"""
import glob
import json
import os
import random
import sys
from collections import Counter

merged = {q["id"]: q for q in json.load(open("data/questions_merged.json", encoding="utf-8"))}


def final_expl():
    out = {}
    for f in sorted(glob.glob("data/explanations/batch_*.json")):
        d = json.load(open(f, encoding="utf-8"))
        if d["batch"] < 9000:
            for e in d["questions"]:
                out[e["id"]] = e
    return out


def sample(seed, n):
    expl = final_expl()
    ids = sorted(expl)
    pick = random.Random(seed).sample(ids, n)
    os.makedirs("data/audit", exist_ok=True)
    files = []
    for i in range(0, n, 10):
        base = f"data/audit/audit_{i // 10 + 1:02d}"
        qs = [{"id": x, "topic": merged[x]["topic"], "text": merged[x]["text"],
               "options": [{"id": o["id"], "text": o["text"]} for o in merged[x]["options"]]} for x in pick[i:i + 10]]
        full = [dict(q, **{k: expl[q["id"]].get(k) for k in ("officialOptionId", "currentOptionId", "status", "statusNote", "explanation", "lawChange")})
                for q in qs]
        json.dump({"questions": qs}, open(base + "_q.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        json.dump({"questions": full}, open(base + "_full.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        files.append(base)
    json.dump({"seed": seed, "n": n, "ids": pick, "files": files}, open("data/audit/sample.json", "w"), indent=1)
    print(json.dumps(files))


def score(path):
    expl = final_expl()
    runs = json.load(open(path, encoding="utf-8"))
    res = {r["id"]: r for run in runs if run and run.get("results") for r in run["results"]}
    blind = {a["id"]: a for run in runs if run and run.get("blind") for a in run["blind"]}
    ids = json.load(open("data/audit/sample.json"))["ids"]
    missing = [i for i in ids if i not in res]
    verdicts = Counter(res[i]["verdict"] for i in ids if i in res)
    strata = {}
    for i in ids:
        if i not in res:
            continue
        e = expl[i]
        key = ("z kluczem KNF" if e.get("officialOptionId") else "bez klucza KNF") + ("" if e["status"] == "confirmed" else f", {e['status']}")
        s = strata.setdefault(key, Counter())
        s["n"] += 1
        s[res[i]["verdict"]] += 1
    blind_agree = sum(1 for i in ids if i in blind and blind[i]["optionId"] == expl[i]["currentOptionId"])
    errors = [dict(id=i, status=expl[i]["status"], details=res[i]["details"]) for i in ids if i in res and res[i]["verdict"] == "substantive_error"]
    summary = {"n": len(ids), "reviewed": len(ids) - len(missing), "missing": missing, "verdicts": dict(verdicts),
               "errorRate": round(len(errors) / max(1, len(ids) - len(missing)), 4),
               "blindAgreement": f"{blind_agree}/{sum(1 for i in ids if i in blind)}",
               "strata": {k: dict(v) for k, v in strata.items()}, "errors": errors}
    json.dump(summary, open("data/audit/summary.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(json.dumps({k: v for k, v in summary.items() if k != "errors"}, ensure_ascii=False, indent=1))
    for e in errors:
        print("-", e["id"], e["status"], e["details"][:300])


if __name__ == "__main__":
    if sys.argv[1] == "sample":
        sample(int(sys.argv[2]), int(sys.argv[3]) if len(sys.argv) > 3 else 150)
    else:
        score(sys.argv[2])
