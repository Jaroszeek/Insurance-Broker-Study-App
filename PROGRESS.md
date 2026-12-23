# PROGRESS — Insurance Broker Study App

Plik stanu prac. Po przerwaniu sesji wznów od pierwszego etapu, który nie jest „gotowy”.

## Etapy

| Etap | Nazwa | Stan | Warunek ukończenia |
|---|---|---|---|
| 0 | Środowisko | GOTOWY 2026-12-15 | `gradlew.bat assembleDebug` przechodzi |
| 1 | Repozytorium | GOTOWY 2026-12-15 | `gh repo view` = PRIVATE |
| 2 | Pobranie testów | GOTOWY 2026-12-15 | każda sesja ma 2 zestawy, braki opisane |
| 3 | Odczyt pytań | GOTOWY 2026-12-16 | walidator OK + 100 losowych pytań bez błędów sensu |
| 4 | Scalanie i działy | GOTOWY 2026-12-16 | raport: przed/po, na dział, rozbieżności kluczy |
| 5 | Biblioteka prawa | GOTOWY | każdy akt: źródło, data, status |
| 6 | Próbka wyjaśnień | GOTOWY 2026-12-16 (2 iteracje, docs/RAPORT_ETAP6.md) | 30 pytań bez błędów merytorycznych |
| 7 | Aplikacja | GOTOWY | testy+lint, emulator API 35, zrzuty obu motywów |
| 8 | Wyjaśnienia (30 agentów) | GOTOWY: 2123/2123; audyt 1 = 3/150 (niezaliczony) → poprawki klasy błędów → audyt 2 (seed 777001) = 0/150 | 100% pytań, audyt 150 < 2% błędów |
| 9 | Wydanie | GOTOWY: release v1.0.0 (APK + PDF), docs/REVIEW.md, docs/RAPORT_KONCOWY.pdf, przejście na emulatorze (scripts/walk.py) | podpisany APK, release v1.0.0, docs/REVIEW.md |

## Decyzje

- 2026-12-15: Projekt Android Studio powstał w sąsiednim folderze
  `..\InsuranceBrokerStudyApp`, a nie w `Broker app`. Skopiowano go tutaj (bez
  `.gradle`/`build`). Oryginał pozostał nietknięty. Repo = ten folder.

## Środowisko (Etap 0)

- JDK: Oracle Java 25.0.3 w PATH; JBR 25.0.3 w `C:\Program Files\Android\Android Studio1\jbr`
  (`Android Studio\jbr` jest uszkodzony — brak `jvm.cfg`).
- Android SDK: `%LOCALAPPDATA%\Android\Sdk`; platformy 35, 36, 36.1, 37.0; build-tools do 37.0.0;
  obrazy systemu: android-35/36/36.1 google_apis. Brak AVD z API 35 — utworzyć w etapie 7.
- adb w PATH, git 2.51, gh 2.94 (zalogowany), Python 3.13.7.
- Projekt: AGP 9.4.1, Gradle 9.6.0, Kotlin 2.2.10, Compose BOM 2026.02.01, compileSdk/targetSdk 37, minSdk 35.

- Tesseract 5.5.3 (winget `tesseract-ocr.tesseract`), języki eng/osd/pol; dodatkowo `pol` z tessdata_best
  w `tools/tessdata_best/` (lepsza jakość, poza repo).
- venv `.venv`: PyMuPDF, Pillow.
- SDK: najnowszy stabilny poziom API to 37 (38 tylko beta) → compileSdk/targetSdk 37 bez zmian.
  Istnieją wydania pomocnicze 37.1/37.2 — nie są potrzebne (nie używamy ich nowych API).
- `gradlew.bat assembleDebug` — BUILD SUCCESSFUL (Java 25 z PATH).

## Repozytorium (Etap 1)
- https://github.com/Jaroszeek/Insurance-Broker-Study-App — `gh repo view`: visibility PRIVATE.

## Pobranie testów (Etap 2)
- Strona KNF (aktualizacja 9.12.2026): 30 sesji dla brokerów ubezpieczeniowych (2019-02-26 … 2026-12-01),
  w tym nowa sesja 1.12.2026 → 60 plików (zestawy I i II). Zestawy reasekuracyjne pominięte.
- Przypisanie: parser HTML (`scripts/parse_knf_page.py`) przypisuje link do poprzedzającego nagłówka z datą
  i do widocznego tekstu „Zestaw I/II”. 17 pustych, ukrytych linków do `26_09_2023_ubezpieczenia_zestaw_II_84164.pdf`
  zignorowano (lista w `research/knf_links.json`).
- `data/manifest.json`: data, zestaw, URL, SHA-256, rozmiar, liczba stron (22–26), znaki warstwy tekstowej (wszędzie 0 → skany).
- Kontrole (`scripts/check_manifest.py`, `scripts/check_headers.py`): 60 unikalnych SHA-256; każda z 30 sesji ma I i II;
  data/zestaw z nagłówka strony 1 (OCR) nie przeczy przypisaniu.
- Odstępstwa w plikach KNF (nie błędy przypisania):
  - sesja 2025-07-02: na skanach obu zestawów nadrukowano „Data: 2025-07-01”;
  - sesja 2021-10-26: na skanach obu zestawów nadrukowano „Data: 2021-10-25”.
  `examDate` = data z nagłówka strony KNF.
  - Część plików nie ma na stronie 1 nagłówka z datą/zestawem (np. 2026-02-24, 2022-10-25 I, 2022-06-07 II) —
    przypisanie wynika wyłącznie z linku na stronie KNF.
- Braki: brak.
- Sesja 2019-02-26 odbyła się przed wejściem w życie rozporządzenia z 23.04.2019 (26.05.2019), gdy obowiązywało
  rozporządzenie Dz.U. 2014 poz. 1500 — tematy przypisujemy według obecnych 22 tematów.

## Podstawa egzaminu
- Dz.U. 2019 poz. 879 — ELI (2026-12-15): status „obowiązujący”, w mocy od 2019-05-26, bez aktów zmieniających.
- 22 tematy (zał. nr 2 cz. I: 15, cz. II: 7) dosłownie w `data/topics.json`.

## Klucze odpowiedzi — ważne ustalenie (Etap 3)
- Pliki z sesji 2019-02-26 … 2024-11-26 (20 sesji, 40 plików) mają klucz na 2 ostatnich stronach (siatka kratek z „X”).
- Pliki z sesji 2025-02-11 … 2026-12-01 (10 sesji, 20 plików) NIE mają klucza. Potwierdza to komunikat KNF
  (https://www.knf.gov.pl/dla_rynku/egzaminy/Informacje_dotyczace_egzaminow_brokerzy): „od 2025 roku na stronie
  internetowej Urzędu będą publikowane pytania z przeprowadzonych egzaminów bez kluczy odpowiedzi”.
- DECYZJA:
  - dla wystąpień z sesji bez klucza `officialLetter: null`;
  - `officialOptionId` pochodzi wyłącznie z wystąpienia tej samej treści w sesji z kluczem (scalanie w etapie 4),
    a w przeciwnym razie zostaje `null`; nigdy nie uzupełniamy go ze źródeł innych niż KNF;
  - dla pytań bez klucza KNF `currentOptionId` ustalają dwa niezależne ślepe rozstrzygnięcia + sprawdzający;
    każda niezgodność albo pytanie praktyczne bez solidnego źródła → `needs_review`;
  - aplikacja pokazuje stałą etykietę „KNF nie opublikowała klucza”, gdy `officialOptionId == null`;
  - w archiwalnej sesji 2025+ wynik liczony jest według `currentOptionId`, z informacją, że to nie klucz KNF.
- Kalibracja (etap 6): ślepe rozstrzygnięcie pytań z kluczem (bez pokazania klucza) i zgodność z KNF w podziale
  na działy = niezależna miara błędu agentów.

## Odczyt pytań — proces (Etap 3)
1. `render_pages.py`: strony 300 DPI (skala szarości) + Tesseract 5.5.3 `pol` (tessdata_best, `--psm 4`).
2. `prepare_ocr.py`: strony pytań (do strony z „Pyt. 100”) i strony klucza; połówki stron z zakładką (`_a`/`_b`)
   dla agentów; wycinki klucza (kolumna × połowa); deterministyczny odczyt klucza z pikseli (`key_pixels.py`:
   pozycje wierszy/kratek z TSV Tesseracta, tusz wewnątrz kratki po usunięciu linii ramki).
3. Workflow `scripts/workflows/ocr_vision.js`: agent na 4 strony przepisuje pytania z obrazu, NIE widząc Tesseracta;
   dwa niezależne odczyty klucza przez agentów (A, B).
4. `ocr_compare.py`: diff słów (cały plik) odczyt agenta ↔ Tesseract; porównanie 3 odczytów klucza.
5. Workflow `scripts/workflows/ocr_resolve.js`: każda różnica rozstrzygana przez agenta patrzącego na skan.
6. `ocr_finalize.py`: poprawki, klucz (zgodność wszystkich odczytów, inaczej 3. odczyt), walidator.
- Pilotaż (2019-02-26 I, 2023-02-07 I, 2026-12-01 I + 2022-10-25 I z odklejonymi etykietami):
  - zgodność agent↔Tesseract 0,996–0,999 (po odfiltrowaniu nagłówków); 38 pytań z różnicami → w 38/38 rację miał agent
    (błędy Tesseracta: „Il”/„II”, „O”/„0”, sklejone słowa, „P8:” zamiast „P&I”);
  - klucz: piksele = agent A = agent B we wszystkich 300 wierszach; margines pikseli ≥0,049 (zaznaczone) vs ≤0,006 (puste);
  - pełna strona vs połówki (2026-12-01 I, pyt. 1–34): jedyna różnica — przy pełnej stronie agent „poprawił”
    literówkę KNF „powyższch” → wybrano połówki;
  - walidator: 4/4 pliki OK.

- Pełny przebieg: 412 agentów (338 odczytów stron + 74 odczyty klucza), 56 agentów rozstrzygających
  (598 pytań z różnicą słów agent↔Tesseract), 1 trzeci odczyt klucza.
- Rozstrzyganie wykryło m.in., że agent czasem „poprawiał” literówki KNF (np. „państowego”, „Warszawskej”) —
  przywrócono wersję drukowaną. Cudzysłowy ujednolicone do prostych.
- Klucz: w 39/40 plików piksele = agent A = agent B dla 100% wierszy. 2019-02-26 II: wiersze 51–53, 76–77 —
  szum w pikselach (agenci A i B zgodni), trzeci odczyt (C, powiększone wiersze) potwierdził A/B.
  Brak wierszy z 0 lub 2 znakami.
- Walidator `ocr_finalize.py` → `data/ocr_validation.json`: 60/60 plików: numery 1–100, po 4 odpowiedzi,
  po 1 literze klucza (40 plików z kluczem); w 20 plikach 2025+ brak klucza (zgodnie z komunikatem KNF).
- Odstępstwa wynikające z plików KNF: daty nadrukowane 2025-07-01 (sesja 2025-07-02) i 2021-10-25 (sesja
  2021-10-26, także na stronach klucza); brak klucza w sesjach 2025+.
- Audyt 100 losowych pytań (ziarno 20261215, 10 świeżych agentów, `ocr_audit.js`): 100 „exact”, 0 kosmetycznych,
  0 zmieniających sens → `data/ocr_audit_100.json`.

## Scalanie i działy (Etap 4) — raport: `docs/RAPORT_ETAP4.md`
- `merge_questions.py`: scalanie po treści pytania i ZBIORZE treści odpowiedzi (kolejność bez znaczenia), po
  normalizacji wielkości liter, cudzysłowów, spacji, interpunkcji i polskich znaków; dodatkowo scalenie wariantów
  literówek KNF (zmiana ≤2 znaków w słowie ≥4 liter, bez cyfr i bez słów typu „nie”/„tylko”/„zawsze”) — 14 scaleń.
  Wszystkie inne różnice (liczby, „jest”/„była”, „w”/„na”, „KNF”/„PIU”) → osobne pytania (72 pary w raporcie).
- 6000 → 2123 pytań. Zestawy I i II tej samej sesji zawierają te same pytania w innej kolejności.
- Klucze porównane po treści: 1212 pytań z kluczem w ≥2 wystąpieniach (410 z ≥2 sesji) — 0 rozbieżności.
  To dodatkowa niezależna kontrola odczytu klucza.
- Bez klucza KNF (tylko sesje 2025+): 908 pytań; 49 pytań z sesji 2025+ ma klucz z wcześniejszych sesji.
- Działy: agenci (54 × 40 pytań, `topics.js`) wg wytycznych w skrypcie. Rozkład skośny, zgodny z treścią testów
  (II.6: 868, I.10: 317, I.9: 227, I.6: 153, II.1: 142, I.5: 125, I.7: 110; VAT, bilans, dokumenty brokerskie ~0
  — potwierdzone wyszukiwaniem słów kluczowych).
- `shuffleOptions: false`: 168 (regex + ocena agenta).

## Biblioteka prawa (Etap 5) — indeks: `research/law/INDEX.md`
- 109 aktów: 96 PL (ELI API Sejmu: najnowszy tekst jednolity, PDF→tekst) + 13 UE (Cellar/EUR-Lex, PL XHTML, najnowsza wersja skonsolidowana obowiązująca dziś).
- Rdzeń z PROMPT.md + akty wskazane w pytaniach + 34 obowiązujące rozporządzenia MF o ubezpieczeniach obowiązkowych (lista z rocznych wykazów ELI 2000–2026).
- Każdy akt: `meta.json` (źródło, ELI/ISAP/EUR-Lex, data stanu prawnego, status, `laterAmendments` = 113 zmian wchodzących w życie po dacie t.j., z tekstami w `amendments/`).
- Status na dziś: ELI inForce + data wejścia w życie + uchylenia (np. rozp. OC radców DU/2026/1652 wchodzi 2026-12-19, uchyla DU/2003/2135). 2 ustawy historyczne z 2003 r. (uchylone) dla starych pytań. Brakujące akty wykryte regexem nazw ustaw w pytaniach i dopisane.
- Skrypty: `scripts/fetch_law.py`, `scripts/law_fix_urls.py`, `scripts/law_index.py` (walidacja: 0 braków).
- Najmocniejszy model do sprawdzania (docs, 2026-12-16): Claude Fable 5.2 (`fable`).

## Aplikacja (Etap 7)
- Kotlin + Compose + Material 3 + Navigation 2.10.2 + Room 2.8.5 (KSP 2.3.15), MVVM, minSdk 35, target 37. Bez uprawnienia INTERNET (w pełni offline; linki do przepisów otwierają przeglądarkę).
- Dwie bazy: `questions.db` (gotowa, z assets, budowana przez `scripts/build_db.py` ze schematu Room) i `progress.db` (postęp, egzaminy, ustawienia; klucz = stabilne id pytania). Nowa treść = podbicie `QuestionDatabase.VERSION` (Room kopiuje asset od nowa, postęp zostaje).
- System wizualny: `design-system/broker-knf/` (MASTER.md ze skilla ui-ux-pro-max: Minimalism & Swiss, granat/niebieski, IBM Plex Sans; `tokens.json` + `scripts/check_contrast.py` – wszystkie pary WCAG AA OK w obu motywach).
- Testy: JVM (SM-2, punktacja/statusy, mieszanie, egzamin, kolejność działów) + instrumentalne na emulatorze API 35 (postęp po wymianie bazy pytań, sesja archiwalna z oryginalnym kluczem, UI nauki i egzaminu). Lint: 0 błędów.
- Zrzuty: `docs/screenshots/{light,dark,large_font}` (obejrzane; poprawki: nakładka listy pytań zamiast dialogu, przyciski egzaminu zawijane przy dużej czcionce, styl pytania 19sp, karty sesji, kolejność działów, krzaczki w ekranie egzaminu po edycji PowerShellem).
- Zrzuty końcowe z pełnymi wyjaśnieniami – w etapie 9.

## Liczby
- Pytania: 6000 surowych → 2123 unikalnych; bez klucza KNF: 908.

## Problemy

(brak)

## Wyjaśnienia (Etap 8) – jak wznowić
- Wejścia: `data/explanations/input/batch_0001..0222.json` (bez kluczy); argumenty serii (z kluczami, tylko dla workflow):
  `data/tasks/expl_args_series{1,2,3}.json` (po 74 paczki, od najnowszych sesji).
- Uruchomienie serii: Workflow `scripts/workflows/explain.js` z args = zawartość pliku serii. Po zakończeniu zapisz wynik
  workflow (pole `result` z pliku .output zadania) do `data/explanations/runs/<runId>.json`.
- Składanie: `scripts/assemble_explanations.py` → `data/explanations/batch_XXXX.json`; paczki niekompletne trafiają do
  `data/explanations/incomplete_batches.json` → usuń ich szkice w `drafts/` i uruchom ponownie tylko te paczki.
- Potem: `scripts/make_consistency.py groups` + `scripts/workflows/consistency.js`, `scripts/build_db.py` (bez --allow-missing),
  audyt `scripts/make_audit.py sample <seed>` + `scripts/workflows/audit.js` + `make_audit.py score`, `scripts/make_review.py`.
- Limity użycia: 2026-12-16 ok. 04:04 wyczerpał się limit modelu Fable, potem tygodniowy limit konta (reset 2026-12-18 15:00).
  Seria 1 stanęła w połowie kontroli (run wf_d08bd650-655, ponowna próba wf_3330650c-b59 – wszyscy agenci odrzuceni przez limit).
- Wznawianie po limicie: `scripts/resume_state.py <args serii> <args wznowienia> <runId>...` czyta journal.jsonl przebiegów,
  koduje zapisane wyniki kroków w polu `r` paczki (explain.js odtwarza je bez agentów) i usuwa szkice kroków bez wyniku.
  Wznowienie serii 1: `data/tasks/expl_args_series1_resume.json` (67 paczek po check1, 7 częściowych).
- Kontroler: najpierw najmocniejszy model (`fable`), a gdy agent nie odpowie (np. limit) – model sesji (Opus 5.5); etykieta
  agenta dostaje wtedy dopisek „(fallback)”. Opisane w raporcie końcowym.
- 2026-12-19 ok. 01:03 sesja Claude Code została przerwana; serie wznowiono przez `resumeFromRunId`. O 12:54 ponownie
  wyczerpał się limit Fable (reset 2026-12-25); agenci Fable nie zwracali wyniku (wisieli), więc runy zatrzymano i wznowiono
  przez `resume_state.py`: pozostałe kontrole i kontrole prawne idą na Opus 5.5 (najmocniejszy dostępny
  model). Skrypty z wbudowanymi argumentami: `data/tasks/explain_s{1,2,3}_resume.js` (args za duże do wklejenia).
- 2026-12-19 ok. 13:40 wyczerpał się tygodniowy limit konta (Opus/Fable, reset 2026-12-25 15:00); runy wf_63c5f487-06b,
  wf_26250eb6-d5c, wf_fea149a8-8ef, wf_8d9ffeab-41e, wf_b12029fa-4e4 zakończyły się błędami limitu.
- 2026-12-23: na polecenie użytkownika wszystkie workflowy działają na `claude-sonnet-5-6` (stała MODEL w `scripts/workflows/*.js`;
  alias `sonnet` to 5.5, więc używamy pełnego id). Limit tygodniowy tego modelu nie blokował. Opisać w raporcie końcowym:
  piszący i serie 1 – Opus 5.5, kontrole – Fable 5.2 / Opus 5.5, od 23.12 – Sonnet 5.6.
- Pozostałe paczki: `data/tasks/expl_args_rest_resume.json` (149 paczek: 74 + 75–222) → `data/tasks/explain_rest{a,b,c}.js`.
  Po zakończeniu: zapisz wyniki do `data/explanations/runs/<runId>.json`, usuń paczkę 74 z `runs/wf_cda9390c-df6.json`,
  uruchom `assemble_explanations.py`. Po kolejnym przerwaniu: `resume_state.py` z args serii i listą WSZYSTKICH runów.
- Klucz podpisu: `C:\Users\jasio\Desktop\Claude Projects\BrokerStudyKeystore\` (poza repo).

## Wersja 1.1.0 (2026-12-23)
Styl premium na prośbę użytkownika: paleta, Plus Jakarta Sans, przejścia, ikona, karta postępu. Baza pytań bez zmian (VERSION = 1). Zasady: `design-system/broker-knf/MASTER.md`.

## Wersja 1.2.0 (2026-12-23)
Przebudowa interfejsu (kafle, pływający pasek, panel wyniku, karty wyjaśnień). Baza pytań bez zmian.

## Wersja 1.3.0 (2026-12-23) – pytania autorskie
95 pytań dla działów bez pytań KNF (I.3, I.14, I.15, II.4, II.7), id `a_...`, plakietka „Pytanie autorskie”, tylko nauka i powtórki (egzamin losowy bierze `q_*`).
Źródło: `scripts/workflows/authored.js` (Sonnet 5.6: autor → ślepy rozwiązujący → sprawdzający → poprawki) → `data/authored/run.json` → `make_authored.py` → `build_db.py`. QuestionDatabase.VERSION = 2.

## Wersja 1.4.0 (2026-12-23) – po 50 pytań autorskich na dział
500 pytań autorskich: po 50 w I.2, I.3, I.4, I.13, I.14, I.15, II.3, II.4, II.5, II.7 (95 z wersji 1.3.0 bez zmian, id stałe). QuestionDatabase.VERSION = 3.
Przebiegi: `data/authored/run2.json`–`run5.json` (run5 = dogrywka przez `extra` w `authored.js`); w `remove` pozycje `sameAs: editor` to ręcznie usunięte powtórki i pytania oparte tylko na Wikipedii.
Audyt 60 losowych nowych pytań z run2–run4 (`audit_01`–`audit_06`): 60/60 poprawnych odpowiedzi, 1 poprawka w wyjaśnieniu. Pytania z dogrywki przeszły ślepe rozwiązanie i sprawdzenie, ale nie ten audyt.
