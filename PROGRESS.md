# PROGRESS — Insurance Broker Study App

Plik stanu prac. Po przerwaniu sesji wznów od pierwszego etapu, który nie jest „gotowy”.

## Etapy

| Etap | Nazwa | Stan | Warunek ukończenia |
|---|---|---|---|
| 0 | Środowisko | GOTOWY 2026-12-15 | `gradlew.bat assembleDebug` przechodzi |
| 1 | Repozytorium | GOTOWY 2026-12-15 | `gh repo view` = PRIVATE |
| 2 | Pobranie testów | GOTOWY 2026-12-15 | każda sesja ma 2 zestawy, braki opisane |
| 3 | Odczyt pytań | w toku | walidator OK + 100 losowych pytań bez błędów sensu |
| 4 | Scalanie i działy | — | raport: przed/po, na dział, rozbieżności kluczy |
| 5 | Biblioteka prawa | — | każdy akt: źródło, data, status |
| 6 | Próbka wyjaśnień | — | 30 pytań bez błędów merytorycznych |
| 7 | Aplikacja | — | testy+lint, emulator API 35, zrzuty obu motywów |
| 8 | Wyjaśnienia (30 agentów) | — | 100% pytań, audyt 150 < 2% błędów |
| 9 | Wydanie | — | podpisany APK, release v1.0.0, docs/REVIEW.md |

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

## Liczby
(uzupełniane w kolejnych etapach)

## Problemy

(brak)
