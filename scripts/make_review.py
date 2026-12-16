"""Write docs/REVIEW.md: every changed_by_law / key_disputed / obsolete / needs_review question with the reason.

Usage: make_review.py [--include-samples]
"""
import glob
import json
import sys
from collections import Counter

SAMPLES = "--include-samples" in sys.argv
merged = {q["id"]: q for q in json.load(open("data/questions_merged.json", encoding="utf-8"))}
expl = {}
for f in sorted(glob.glob("data/explanations/batch_*.json")):
    d = json.load(open(f, encoding="utf-8"))
    if d["batch"] >= 9000 and not SAMPLES:
        continue
    for e in d["questions"]:
        expl[e["id"]] = e

ORDER = [("changed_by_law", "Zmiana prawa (changed_by_law)"), ("key_disputed", "Klucz KNF sporny (key_disputed)"),
         ("obsolete", "Nieaktualne (obsolete)"), ("needs_review", "Do sprawdzenia (needs_review)")]
counts = Counter(e["status"] for e in expl.values())


def opt(q, oid):
    if not oid:
        return "—"
    o = next((o for o in q["options"] if o["id"] == oid), None)
    return f"„{o['text']}”" if o else oid


def sessions(q):
    return ", ".join(sorted({f"{o['examDate']} ({o['set']})" for o in q["occurrences"]}))


out = ["# Pytania do samodzielnego przejrzenia", "",
       f"Stan na: {max((s.get('checkedOn') or '') for e in expl.values() for s in ((e.get('explanation') or {}).get('sources') or [])) or '—'}. "
       f"Pytań z wyjaśnieniem: {len(expl)} z {len(merged)}.", "",
       "| Status | Liczba |", "|---|---|"]
out += [f"| {s} | {counts.get(s, 0)} |" for s in ["confirmed"] + [s for s, _ in ORDER]]
out += ["", "W aplikacji: `changed_by_law` pokazuje odpowiedź według obecnego prawa i klucz KNF z opisem zmiany; "
        "`needs_review` i `key_disputed` liczą klucz KNF (gdy istnieje) i mają plakietkę „do sprawdzenia”; "
        "`obsolete` jest wyłączone z egzaminu losowego i powtórek.", ""]

for status, title in ORDER:
    items = sorted((e for e in expl.values() if e["status"] == status), key=lambda e: (merged[e["id"]]["topic"], e["id"]))
    out += [f"## {title} – {len(items)}", ""]
    for e in items:
        q = merged[e["id"]]
        out += [f"### {e['id']} · dział {q['topic']} · sesje: {sessions(q)}", "", f"> {q['text']}", ""]
        for o in q["options"]:
            marks = []
            if o["id"] == e.get("officialOptionId"):
                marks.append("klucz KNF")
            if o["id"] == e.get("currentOptionId"):
                marks.append("odpowiedź w aplikacji")
            out.append(f"- {o['text']}" + (f" **[{', '.join(marks)}]**" if marks else ""))
        out.append("")
        if not e.get("officialOptionId"):
            out.append("- KNF nie opublikowała klucza do tego pytania.")
        if e.get("statusNote"):
            out.append(f"- **Komunikat w aplikacji:** {e['statusNote']}")
        lc = e.get("lawChange")
        if lc:
            out.append(f"- **Zmiana prawa:** {lc.get('description')} – {lc.get('amendingAct')}, {lc.get('reference')}, "
                       f"w mocy od {lc.get('effectiveDate')}, {lc.get('url')}")
        rv = e.get("review") or {}
        out.append(f"- **Rozwiązania:** piszący {opt(q, rv.get('writer'))} (pewność: {rv.get('writerConfidence') or '—'}); "
                   f"drugi rozwiązujący {opt(q, rv.get('solver2'))} (pewność: {rv.get('solver2Confidence') or '—'}); "
                   f"rozstrzygnięcie: {rv.get('verdict') or '—'}")
        if e.get("reviewNote"):
            out.append(f"- **Uzasadnienie / uwagi sprawdzających:** {e['reviewNote']}")
        lc_ = rv.get("lastCheck") or {}
        if lc_ and not lc_.get("ok"):
            out.append(f"- **Ostatnia kontrola:** {lc_.get('severity')} – {lc_.get('problems')}")
        out.append("")

open("docs/REVIEW.md", "w", encoding="utf-8").write("\n".join(out) + "\n")
print("docs/REVIEW.md:", dict(counts))
