"""Final report docs/RAPORT_KONCOWY.md (+ PDF via md2pdf.py), numbers computed from the data.

Usage: make_final_report.py [extra_notes.md]   (extra notes = hand-written "co nie wyszło", appended verbatim)
"""
import glob
import json
import os
import subprocess
import sys
from collections import Counter, defaultdict

J = lambda p: json.load(open(p, encoding="utf-8"))
merged = {q["id"]: q for q in J("data/questions_merged.json")}
topics = {t["id"]: t["name"] for t in J("data/topics.json")["topics"]}
manifest = J("data/manifest.json")
law = J("research/law/index.json")
expl = {}
for f in sorted(glob.glob("data/explanations/batch_*.json")):
    d = J(f)
    if d["batch"] < 9000:
        for e in d["questions"]:
            expl[e["id"]] = e
runs = [r for f in glob.glob("data/explanations/runs/*.json") for r in (J(f) or []) if r and r.get("b", 0) < 9000]

st = Counter(e["status"] for e in expl.values())
keyed = [e for e in expl.values() if e.get("officialOptionId")]
keyless = [e for e in expl.values() if not e.get("officialOptionId")]
sessions = sorted({o["examDate"] for q in merged.values() for o in q["occurrences"]})

L = ["# Broker KNF – nauka: raport końcowy", "",
     f"Stan na {max(sessions) if sessions else ''} (ostatnia sesja KNF); stan prawny wyjaśnień: 16–23 grudnia 2026 r. (data sprawdzenia przy każdym źródle). Wersja aplikacji 1.0.0.", "",
     "## Podsumowanie", "",
     "| Miara | Wartość |", "|---|---|",
     f"| Pliki testów KNF | {len(manifest['files'])} ({len(sessions)} sesji × zestawy I i II, {sessions[0]} – {sessions[-1]}) |",
     f"| Pytania po scaleniu (unikalne) | {len(merged)} |",
     f"| Pytania z wyjaśnieniem i statusem | {len(expl)} ({100 * len(expl) / len(merged):.1f}%) |",
     f"| Z kluczem KNF / bez klucza (sesje 2025+) | {sum(1 for q in merged.values() if q['officialOptionId'])} / {sum(1 for q in merged.values() if not q['officialOptionId'])} |"]
for s in ("confirmed", "changed_by_law", "key_disputed", "obsolete", "needs_review"):
    L.append(f"| Status `{s}` | {st.get(s, 0)} |")
aud = J("data/audit/summary.json") if os.path.exists("data/audit/summary.json") else None
if aud:
    L.append(f"| Audyt 150 losowych pytań (świeży agenci) | błędy merytoryczne: {aud['verdicts'].get('substantive_error', 0)}/{aud['reviewed']} = {100 * aud['errorRate']:.1f}% (próg < 2%) |")
L.append(f"| Akty prawne w bibliotece | {len(law)} ({sum(1 for a in law if a['kind'] == 'EU')} UE) |")
L.append("")

L += ["## Jak powstały dane", "",
      "1. **Pobranie** – wszystkie testy dla brokerów ubezpieczeniowych ze strony KNF (skany PDF), z sumami SHA-256 (`data/manifest.json`).",
      "2. **Odczyt** – każda strona odczytana przez agenta AI i niezależnie przez Tesseract; każda różnica rozstrzygnięta przez agenta patrzącego na skan; "
      "klucz odczytany trzema niezależnymi metodami (piksele + 2 odczyty wizualne), zgodność 100%; kontrola 100 losowych pytań bez błędów sensu.",
      "3. **Scalanie** – te same pytania z różnych sesji połączone (klucze porównane po treści; ponowna kontrola 4000 wystąpień kluczy wykryła i usunęła 1 błąd przypisania, q_000734), przypisanie do 22 działów z rozporządzenia (Dz.U. 2019 poz. 879).",
      "4. **Biblioteka prawa** – teksty jednolite aktów (ISAP/ELI, EUR-Lex) z datą stanu prawnego, późniejszymi zmianami i statusem obowiązywania na dziś (`research/law/INDEX.md`).",
      "5. **Wyjaśnienia** – dla każdej paczki 10 pytań: piszący ustala odpowiedź bez znajomości klucza; drugi niezależny rozwiązujący (pytania bez klucza); "
      "spór → rozstrzygający; osobny agent sprawdzający otwiera przepisy i próbuje obalić wyjaśnienie; do 2 rund poprawek; "
      "zmiana prawa wymaga zgody drugiego niezależnego sprawdzającego. Status nadaje skrypt, nie agent. Agenci nie mogą zmienić `officialOptionId` (klucz KNF).",
      "6. **Kontrole końcowe** – spójność pytań pokrewnych, porównanie spornych kluczy ze skanem, audyt 150 losowych pytań; po pierwszym audycie dodatkowo ponowne rozstrzygnięcie 228 ryzykownych pytań (z niezależną weryfikacją) i przegląd aktualności 1087 potwierdzonych pytań z kluczem.", ""]

# calibration: blind writer vs KNF key, per topic
cal = defaultdict(lambda: [0, 0])
for e in keyed:
    w = (e.get("review") or {}).get("writer")
    t = merged[e["id"]]["topic"]
    cal[t][1] += 1
    cal[t][0] += (w == e["officialOptionId"])
rounds = Counter()
for r in runs:
    for c in (r.get("checks") or {}).values():
        rounds[c["round"]] += 1
L += ["## Wyjaśnienia – liczby", "",
      f"- Ślepy piszący zgodny z kluczem KNF: {sum(v[0] for v in cal.values())}/{sum(v[1] for v in cal.values())} pytań z kluczem "
      f"({100 * sum(v[0] for v in cal.values()) / max(1, sum(v[1] for v in cal.values())):.1f}%). Różnice rozstrzygał osobny agent (zmiana prawa / błąd klucza / klucz poprawny).",
      f"- Pytania bez klucza KNF: {len(keyless)}; z nich `confirmed` (zgodne dwa niezależne ślepe rozwiązania + kontrola): {sum(1 for e in keyless if e['status'] == 'confirmed')}, "
      f"`needs_review`: {sum(1 for e in keyless if e['status'] == 'needs_review')}.",
      f"- Ostatnia runda kontroli (liczba pytań): 1 – {rounds.get(1, 0)}, 2 (po 1 poprawce) – {rounds.get(2, 0)}, 3 (po 2 poprawkach) – {rounds.get(3, 0)}.", "",
      "| Dział | Nazwa | Pytań | confirmed | changed_by_law | key_disputed | obsolete | needs_review | piszący = klucz KNF |",
      "|---|---|---|---|---|---|---|---|---|"]
by_topic = defaultdict(Counter)
for e in expl.values():
    by_topic[merged[e["id"]]["topic"]][e["status"]] += 1
for t in sorted(topics, key=lambda c: (c.startswith("II"), int(c.split(".")[1]))):
    c = by_topic.get(t, Counter())
    n = sum(1 for q in merged.values() if q["topic"] == t)
    if not n:
        continue
    k = cal.get(t)
    L.append(f"| {t} | {topics[t]} | {n} | {c['confirmed']} | {c['changed_by_law']} | {c['key_disputed']} | {c['obsolete']} | {c['needs_review']} | "
             + (f"{k[0]}/{k[1]}" if k else "–") + " |")
L.append("")

lawq = sorted((e for e in expl.values() if e["status"] in ("changed_by_law", "obsolete")), key=lambda e: e["id"])
if lawq:
    L += ["## Zmiany prawa od dnia egzaminu", ""]
    for e in lawq:
        lc = e.get("lawChange") or {}
        L.append(f"- **{e['id']}** ({e['status']}): {lc.get('description', '')} – {lc.get('amendingAct', '')}, w mocy od {lc.get('effectiveDate', '')}.")
    L.append("")

for path, title in (("data/consistency/summary.json", "Spójność pytań pokrewnych"), ("data/scancheck/summary.json", "Porównanie spornych kluczy ze skanem")):
    if os.path.exists(path):
        s = J(path)
        L += [f"## {title}", "", s.get("text", ""), ""]

if aud:
    L += ["## Audyt", "",
          f"Próba: {aud['n']} losowych pytań z bazy końcowej (ziarno w `data/audit/sample.json`). Każde pytanie: świeży agent odpowiada bez wglądu w aplikację, "
          f"potem inny świeży agent ocenia odpowiedź, status i wyjaśnienie. Zgodność ślepej odpowiedzi z aplikacją: {aud['blindAgreement']}.", "",
          "| Ocena | Liczba |", "|---|---|"] + [f"| {k} | {v} |" for k, v in sorted(aud["verdicts"].items())] + [""]
    a1 = J("data/audit/summary_round1.json")
    L += [f"To drugi audyt. **Pierwszy nie przeszedł**: {a1['verdicts'].get('substantive_error', 0)}/{a1['reviewed']} = {100 * a1['errorRate']:.1f}% przy progu poniżej 2%. Błędy z pierwszego audytu:", ""] + [f"- {x['id']}: {x['details'][:330].rsplit(' ', 1)[0]}…" for x in a1["errors"]] + ["", "Poprawiono całą klasę podobnych pytań, a nie tylko te trzy, i wylosowano nową próbę (7 z 150 pytań się powtórzyło). Drobne uwagi z drugiego audytu też poprawiono.", ""]
    if aud["errors"]:
        L += ["Błędy merytoryczne wskazane przez audyt i ich obsługa:", ""] + [f"- {x['id']} ({x['status']}): {x['details'][:400]}" for x in aud["errors"]] + [""]

L += ["## Aplikacja", "",
      "- Kotlin, Jetpack Compose, Material 3, Navigation, Room, MVVM; Android 15+ (minSdk 35), w pełni offline, bez kont, reklam i analityki.",
      "- Nauka z wyjaśnieniem (skrót → dlaczego ta odpowiedź → dlaczego nie pozostałe → przepisy z linkami), egzamin próbny (100 pytań, 120 minut, próg 75, "
      "oznaczanie pytań, losowy lub konkretna sesja KNF, wynik z podziałem na działy i omówieniem błędów, stan zachowany po zamknięciu), powtórki SM-2, działy z najsłabszymi, ekran „O aplikacji”.",
      "- Odpowiedzi w aplikacji są mieszane; wyjaśnienia odwołują się do treści, nie do liter. Archiwalne sesje KNF liczone według klucza z dnia egzaminu.",
      "- Testy: logika egzaminu, SM-2, mieszanie, statusy, zachowanie postępu po aktualizacji bazy pytań, UI nauki i egzaminu; lint bez błędów; jasny i ciemny motyw, duża czcionka, TalkBack.", "",
      "## Instalacja", "",
      "1. Pobierz `broker-knf-1.0.0.apk` z wydania v1.0.0 na GitHubie (Releases).",
      "2. Otwórz plik na telefonie (Android 15 lub nowszy) i zezwól na instalację z tego źródła.",
      "3. Lista pytań wątpliwych z uzasadnieniem: `docs/REVIEW.md` w repozytorium.", ""]
if len(sys.argv) > 1 and os.path.exists(sys.argv[1]):
    L += [open(sys.argv[1], encoding="utf-8").read(), ""]

open("docs/RAPORT_KONCOWY.md", "w", encoding="utf-8").write("\n".join(L))
subprocess.run([sys.executable, "scripts/md2pdf.py", "docs/RAPORT_KONCOWY.md", "docs/RAPORT_KONCOWY.pdf"], check=True)
print("docs/RAPORT_KONCOWY.md + .pdf")
