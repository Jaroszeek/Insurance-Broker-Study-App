"""key_disputed (and key-vs-answer conflicts): compare the stored question, options and KNF key with the original scan.

make_scancheck.py items           -> data/scancheck/items_XX.json (<= 5 questions each) + prints the file list
make_scancheck.py apply <run.json> -> data/scancheck/result.json; questions whose scan shows a reading error are listed
Selected: status key_disputed, or needs_review with a KNF key where the app answer differs from the key.
"""
import glob
import json
import os
import sys

ROOT = os.getcwd().replace("\\", "/")
merged = {q["id"]: q for q in json.load(open("data/questions_merged.json", encoding="utf-8"))}


def final_expl():
    out = {}
    for f in sorted(glob.glob("data/explanations/batch_*.json")):
        d = json.load(open(f, encoding="utf-8"))
        if d["batch"] < 9000:
            for e in d["questions"]:
                out[e["id"]] = e
    return out


def items():
    expl = final_expl()
    sel = [e for e in expl.values() if e["status"] == "key_disputed"
           or (e["status"] == "needs_review" and e.get("officialOptionId") and e["currentOptionId"] != e["officialOptionId"])]
    out = []
    for e in sel:
        q = merged[e["id"]]
        occ = []
        for o in q["occurrences"]:
            if not o.get("officialLetter"):
                continue
            stem = f"{o['examDate']}_{o['set']}"
            raw = json.load(open(f"data/questions_raw/{stem}.json", encoding="utf-8"))
            rq = next(x for x in raw["questions"] if x["number"] == o["number"])
            occ.append({"session": stem, "number": o["number"], "storedLetter": o["officialLetter"],
                        "storedOptionsByLetter": rq["options"], "storedText": rq["text"],
                        "questionPage": f"{ROOT}/data/pages/{stem}/p{rq['page']:02d}.png",
                        "keyCrops": sorted(f"{ROOT}/{p}".replace("\\", "/") for p in glob.glob(f"data/crops/{stem}/p*_k*.png"))})
        out.append({"id": e["id"], "status": e["status"], "appAnswer": next(x["text"] for x in q["options"] if x["id"] == e["currentOptionId"]),
                    "occurrences": occ})
    os.makedirs("data/scancheck", exist_ok=True)
    files = []
    for i in range(0, len(out), 5):
        f = f"data/scancheck/items_{i // 5 + 1:02d}.json"
        json.dump({"questions": out[i:i + 5]}, open(f, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        files.append(f)
    print(json.dumps(files))


def apply(path):
    runs = json.load(open(path, encoding="utf-8"))
    res = [r for run in runs if run for r in (run.get("results") or [])]
    json.dump(res, open("data/scancheck/result.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    bad = [r for r in res if not r["scanMatches"]]
    print(f"{len(res)} sprawdzonych, {len(bad)} z niezgodnością ze skanem")
    for r in bad:
        print("-", r["id"], r["details"][:300])


if __name__ == "__main__":
    items() if sys.argv[1] == "items" else apply(sys.argv[2])
