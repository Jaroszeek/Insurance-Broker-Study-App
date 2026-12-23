# Insurance Broker Study App

Aplikacja na Androida (Android 15 lub nowszy, API 35+) do nauki do egzaminu KNF
dla brokerów ubezpieczeniowych. Pytania pochodzą z testów opublikowanych przez KNF:
https://www.knf.gov.pl/dla_rynku/egzaminy/Brokerzy_ubezpieczeniowi_egzaminy/testy
Odpowiedzi i wyjaśnienia przygotowała AI na podstawie tekstów aktów prawnych; każde wyjaśnienie
sprawdził niezależny agent. Pytania wątpliwe mają w aplikacji plakietkę „Do sprawdzenia”
(lista z uzasadnieniem: `docs/REVIEW.md`). Raport końcowy: `docs/RAPORT_KONCOWY.pdf`.

## Instalacja na telefonie
1. Pobierz `broker-knf-1.1.0.apk` z zakładki Releases (wydanie v1.0.0).
2. Otwórz plik na telefonie i zezwól na instalację z tego źródła („Instaluj nieznane aplikacje”).
3. Wymagany Android 15 lub nowszy. Aplikacja działa w pełni offline (bez uprawnienia do internetu).

## Wymagania (budowanie)
- JDK 25 (np. JBR z Android Studio), Android SDK z platformą 37.
- Opcjonalnie do odtworzenia danych: Python 3.13 (venv `.venv`), Tesseract 5 z językiem `pol`.

## Budowanie
```
gradlew.bat assembleDebug          # APK debug: app/build/outputs/apk/debug/
gradlew.bat test lint              # testy jednostkowe i lint
gradlew.bat connectedAndroidTest   # testy UI (emulator API 35)
gradlew.bat assembleRelease        # APK podpisany (R8): app/build/outputs/apk/release/
```
Podpis release: plik `keystore.properties` (pola `storeFile`, `storePassword`, `keyAlias`, `keyPassword`)
poza repozytorium – domyślnie `..\BrokerStudyKeystore\keystore.properties` albo ścieżka w zmiennej
`BROKER_KEYSTORE_PROPS`. Bez tego pliku powstaje APK niepodpisany.

## Dane
Pipeline w `scripts/` (Python): pobranie PDF-ów → odczyt pytań (OCR + weryfikacja agentami) → scalanie
i działy → biblioteka prawa (`research/law/`) → wyjaśnienia (workflow `scripts/workflows/explain.js`,
składanie `assemble_explanations.py`) → baza Room `app/src/main/assets/databases/questions.db`
(`build_db.py`). Po zmianie treści podnieś `QuestionDatabase.VERSION` – postęp użytkownika jest
w osobnej bazie i zostaje. Szczegóły i liczby: `PROGRESS.md`, raporty w `docs/`.
