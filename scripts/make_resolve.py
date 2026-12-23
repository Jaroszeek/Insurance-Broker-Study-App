"""Targeted pass after the first audit (3/150 = 2.0 %, threshold < 2 %): at-risk questions are re-examined.

make_resolve.py items            -> data/resolve/in_XX.json (6 questions each)
make_resolve.py more <remarks.json> -> further files from {id: [remarks]}
make_resolve.py apply <run.json> -> adds verified proposals to data/explanations/corrections.json
At risk: needs_review, key_disputed, audit findings, and confirmed questions whose text hedges about the key, whose
writer suspected a law change, had low confidence against a key, or missed the key.
"""
import glob
import json
import os
import re
import sys

L = lambda p: json.load(open(p, encoding="utf-8"))
Q = {q["id"]: q for q in L("data/questions_merged.json")}
HEDGE = re.compile(r"klucz|uproszcz|nieprecyzyjn|nieścisł|niezgodn\w+ z prawem|dziś już|dawniej|przestarzał|najbliższ\w+ (odpowied|prawd)|najlepsz\w+ z|obecnie już|ujęci\w+ egzaminacyjn|literalnie", re.I)
E, W = {}, {}
for f in sorted(glob.glob("data/explanations/batch_0*.json")):
    E.update({e["id"]: e for e in L(f)["questions"]})
for f in glob.glob("data/explanations/drafts/batch_0*.writer.json"):
    W.update({q["id"]: q for q in L(f)["questions"]})


def two_rounds(e):
    lc = e["review"].get("lastCheck")
    return bool(lc and not lc["ok"])


def items():
    audit = {x["id"]: x["details"] for g in L("data/audit/result.json") for x in g["results"] if x["verdict"] != "correct"}
    pick = []
    for i, e in sorted(E.items()):
        x, w = e["explanation"], W[i]
        if (e["status"] != "confirmed" or i in audit or HEDGE.search(x["summary"] + x["whyCorrect"]) or w.get("lawChangeSuspected")
                or (e["officialOptionId"] and w.get("confidence") == "low") or e["review"]["verdict"] == "key_correct"):
            q = Q[i]
            pick.append({"id": i, "topic": q["topic"], "text": q["text"], "options": [{"id": o["id"], "text": o["text"]} for o in q["options"]],
                         "examDates": sorted({o["examDate"] for o in q["occurrences"]}),
                         **{k: e.get(k) for k in ("officialOptionId", "currentOptionId", "status", "statusNote", "lawChange", "explanation")},
                         "secondSolver": e["review"].get("solver2"), "openRemarks": [r for r in (e.get("reviewNote"), (e["review"].get("lastCheck") or {}).get("problems"), audit.get(i)) if r]})
    pick.sort(key=lambda p: (p["topic"], p["id"]))
    os.makedirs("data/resolve", exist_ok=True)
    n = 0
    for k in range(0, len(pick), 6):
        n += 1
        json.dump({"questions": pick[k:k + 6]}, open(f"data/resolve/in_{n:02d}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(len(pick), "questions", n, "files")


def entry(i, remarks):
    e, q = E[i], Q[i]
    return {"id": i, "topic": q["topic"], "text": q["text"], "options": [{"id": o["id"], "text": o["text"]} for o in q["options"]],
            "examDates": sorted({o["examDate"] for o in q["occurrences"]}),
            **{k: e.get(k) for k in ("officialOptionId", "currentOptionId", "status", "statusNote", "lawChange", "explanation")},
            "secondSolver": e["review"].get("solver2"), "openRemarks": [r for r in remarks if r]}


def more(remarks):
    """Next round: {id: [remarks]}; files are numbered after the existing ones."""
    n = first = len(glob.glob("data/resolve/in_*.json")) + 1
    ids = sorted(remarks, key=lambda i: (Q[i]["topic"], i))
    for k in range(0, len(ids), 6):
        json.dump({"questions": [entry(i, remarks[i]) for i in ids[k:k + 6]]}, open(f"data/resolve/in_{n:02d}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        n += 1
    print(len(ids), "questions, files", list(range(first, n)))


def apply(path):
    cp = "data/explanations/corrections.json"
    C, stat, rejected = L(cp), {}, []
    for g in L(path):
        n = g["n"]
        prop = {q["id"]: q for q in L(f"data/resolve/out_{n:02d}.json")["questions"]}
        ver = {v["id"]: v for v in (g["verify"] or [])}
        for q in L(f"data/resolve/in_{n:02d}.json")["questions"]:
            i, p, v = q["id"], prop.get(q["id"]), ver.get(q["id"])
            if not p or not v or not v["ok"]:
                rejected.append((i, q["status"], (v or {}).get("problems", "brak wyniku")))
                continue
            st, note, key = p["status"], p.get("statusNote"), q["officialOptionId"]
            if st == "confirmed" and key and p["currentOptionId"] != key:
                rejected.append((i, q["status"], "confirmed ≠ klucz")); continue
            if st in ("changed_by_law", "obsolete") and not p.get("lawChange"):
                rejected.append((i, q["status"], "brak lawChange")); continue
            if st == "confirmed" and q["status"] == "needs_review" and two_rounds(E[i]):
                # PROMPT rule: not accepted after 2 fix rounds -> stays needs_review, but with the corrected text
                st, note = "needs_review", "To wyjaśnienie wymagało więcej niż dwóch rund poprawek. Obecna wersja przeszła dodatkową niezależną kontrolę, ale w razie wątpliwości sprawdź wskazany przepis."
            stat[(q["status"], st)] = stat.get((q["status"], st), 0) + 1
            C[i] = {"reason": p["reason"], "explanation": p["explanation"], "currentOptionId": p["currentOptionId"], "status": st,
                    "statusNote": None if st in ("confirmed", "changed_by_law") else note or (p["lawChange"]["description"] if st == "obsolete" else None), "lawChange": p.get("lawChange")}
    json.dump(C, open(cp, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    for k, v in sorted(stat.items()):
        print(k, v)
    print("rejected", len(rejected))
    for r in rejected:
        print(" -", r[0], r[1], r[2][:500])
    json.dump(rejected, open("data/resolve/rejected.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)


if __name__ == "__main__":
    if sys.argv[1] == "items":
        items()
    elif sys.argv[1] == "more":
        more(L(sys.argv[2]))
    else:
        apply(sys.argv[2])
