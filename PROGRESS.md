# PROGRESS — Insurance Broker Study App

Plik stanu prac. Po przerwaniu sesji wznów od pierwszego etapu, który nie jest „gotowy”.

## Etapy

| Etap | Nazwa | Stan | Warunek ukończenia |
|---|---|---|---|
| 0 | Środowisko | GOTOWY 2026-12-15 | `gradlew.bat assembleDebug` przechodzi |
| 1 | Repozytorium | w toku | `gh repo view` = PRIVATE |
| 2 | Pobranie testów | — | każda sesja ma 2 zestawy, braki opisane |
| 3 | Odczyt pytań | — | walidator OK + 100 losowych pytań bez błędów sensu |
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

## Liczby

(uzupełniane w kolejnych etapach)

## Problemy

(brak)
