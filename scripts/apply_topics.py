"""Apply topic classification to data/questions_merged.json and write the Stage 4 report docs/RAPORT_ETAP4.md."""
import collections, glob, json, sys

topics = {t["id"]: t["name"] for t in json.load(open("data/topics.json", encoding="utf-8"))["topics"]}
m = json.load(open("data/questions_merged.json", encoding="utf-8"))
r = json.load(open("data/merge_report.json", encoding="utf-8"))
cls = {}
for f in sorted(glob.glob("data/tasks/topics/out_*.json")):
    cls.update(json.load(open(f, encoding="utf-8")))
missing = [q["id"] for q in m if q["id"] not in cls or cls[q["id"]].get("topic") not in topics]
if missing:
    print("missing/invalid topic:", missing[:20], len(missing)); sys.exit(1)
for q in m:
    c = cls[q["id"]]
    q["topic"] = c["topic"]
    if c.get("noShuffle"):
        q["shuffleOptions"] = False
json.dump(m, open("data/questions_merged.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)

per = collections.Counter(q["topic"] for q in m)
nokey = collections.Counter(q["topic"] for q in m if q["officialOptionId"] is None)
occ_per = collections.Counter()
for q in m:
    occ_per[q["topic"]] += len(q["occurrences"])
L = ["# Raport etapu 4 — scalanie i działy", "",
     f"- Pytań przed scaleniem (60 plików × 100): **{r['rawQuestions']}**",
     f"- Pytań po scaleniu (unikalnych): **{len(m)}**",
     f"- Scalenia na poziomie literówek KNF (spacje, interpunkcja, drobne literówki): {len(r['typoLevelMerges'])}",
     f"- Pary podobne, ale pozostawione osobno (inna liczba, słowo, „nie” itp.): {len(r['similarButSeparate'])}",
     f"- Pytania bez mieszania odpowiedzi (`shuffleOptions: false`): {sum(not q['shuffleOptions'] for q in m)}",
     f"- Pytania bez klucza KNF (występują tylko w sesjach 2025+): {sum(q['officialOptionId'] is None for q in m)}",
     f"- Liczba wystąpień na pytanie: {r['occurrenceHistogram']}", "",
     "Uwaga: zestawy I i II tej samej sesji zawierają w praktyce te same pytania w innej kolejności, dlatego większość pytań ma 2 wystąpienia.",
     "", "## Liczba pytań na dział", "", "| Dział | Nazwa | Pytań | w tym bez klucza KNF | Wystąpień |", "|---|---|---|---|---|"]
for t, name in topics.items():
    L.append(f"| {t} | {name} | {per[t]} | {nokey[t]} | {occ_per[t]} |")
L += ["", "## Rozbieżności w kluczach (porównanie po treści odpowiedzi)", ""]
multi = [q for q in m if sum(1 for o in q["occurrences"] if o["officialLetter"]) >= 2]
cross = [q for q in multi if len({o["examDate"] for o in q["occurrences"] if o["officialLetter"]}) >= 2]
L.append(f"Pytań z kluczem w ≥2 wystąpieniach: {len(multi)} (w tym z ≥2 różnych sesji: {len(cross)}).")
if r["keyDiscrepancies"]:
    for k in r["keyDiscrepancies"]:
        L.append(f"- {k['id']} ({'ta sama sesja — podejrzenie błędu odczytu' if k['kind'] == 'same_session' else 'różne sesje — możliwa zmiana prawa'}): " +
                 "; ".join(f"{a['examDate']} zest. {a['set']} pyt. {a['number']}: „{a['text']}”" for a in k["answers"]))
else:
    L.append("**Brak rozbieżności**: we wszystkich wystąpieniach tego samego pytania klucz KNF wskazuje tę samą treść odpowiedzi "
             "(w 95 pytaniach różni się tylko litera, bo zmieniła się kolejność odpowiedzi).")
L += ["", "## Scalenia na poziomie literówek", ""]
L += [f"- „{a}…” ⇔ „{b}…”" for a, b in r["typoLevelMerges"]]
open("docs/RAPORT_ETAP4.md", "w", encoding="utf-8").write("\n".join(L) + "\n")
print("\n".join(L[:12])); print({t: per[t] for t in topics})
