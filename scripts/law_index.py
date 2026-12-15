"""Build research/law/INDEX.md and index.json from research/law/*/meta.json (Stage 5 completion check)."""
import glob, json, os, sys

metas = [json.load(open(f, encoding="utf-8")) for f in sorted(glob.glob("research/law/*/meta.json"))]
reg = {a["slug"]: a for a in json.load(open("research/law/acts.json", encoding="utf-8"))}
problems = []
for m in metas:
    if not m.get("sourceUrl") or not m.get("legalStatusDate") or m.get("inForce") is None or m.get("textChars", 0) < 300:
        problems.append(f"{m['slug']}: source={bool(m.get('sourceUrl'))} date={m.get('legalStatusDate')} inForce={m.get('inForce')} chars={m.get('textChars')}")
missing = sorted(set(reg) - {m["slug"] for m in metas})
L = ["# Biblioteka prawa (research/law)", "",
     "Teksty aktów do pracy agentów: `research/law/<slug>/text.txt` (tekst jednolity lub skonsolidowany, jeśli istnieje).",
     "Zmiany wprowadzone po dacie stanu prawnego tekstu: `research/law/<slug>/amendments/` i `meta.json` → `laterAmendments`.",
     "Kolumna „Stan prawny” = data stanu prawnego tekstu jednolitego (PL) lub wersji skonsolidowanej (UE).", "",
     "| Folder (slug) | Akt | Źródło | Stan prawny | Późniejsze zmiany (wejście w życie) | Obowiązuje |", "|---|---|---|---|---|---|"]
for m in sorted(metas, key=lambda m: (m["kind"], m["slug"])):
    am = "; ".join(f"{a.get('eli') or a.get('celex')} ({a['effectiveDate']})" for a in m.get("laterAmendments", []))
    am = "; ".join(x for x in [am] + [f"{e} (bez daty – sprawdzić)" for e in m.get("undatedAmendments", [])] if x) or "—"
    force = 'tak' if m.get('inForce') else ('nie' if m.get('inForce') is False else '?')
    if m.get("statusNote"):
        force += f" ({m['statusNote']})"
    ref = m.get("displayAddress") or m.get("celex")
    cons = f" — t.j. {m['consolidatedText']}" if m.get("consolidatedText") else (f" — wersja skonsolidowana {m['consolidatedCelex']}" if m.get("consolidatedCelex") else "")
    src = m.get("eliUrl") or m["sourceUrl"]
    L.append(f"| `{m['slug']}` | {m.get('title') or m['name']} ({ref}{cons}) | [{'ELI' if m['kind'] == 'PL' else 'EUR-Lex'}]({src}) | "
             f"{m.get('legalStatusDate')} | {am} | {force} |")
L += ["", f"Aktów: {len(metas)}. Pobrano: {metas[0]['fetchedOn'] if metas else '-'}."]
if problems or missing:
    L += ["", "## Braki", ""] + [f"- {p}" for p in problems] + [f"- nie pobrano: {s}" for s in missing]
open("research/law/INDEX.md", "w", encoding="utf-8").write("\n".join(L) + "\n")
json.dump(metas, open("research/law/index.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(metas), "acts;", len(problems), "with problems;", len(missing), "missing")
for p in problems + missing:
    print("  ", p)
sys.exit(1 if problems or missing else 0)
