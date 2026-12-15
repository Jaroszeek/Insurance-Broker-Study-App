# Insurance Broker Study App

Aplikacja na Androida (min. Android 15, API 35) do nauki do egzaminu KNF
dla brokerów ubezpieczeniowych. Pytania pochodzą z testów opublikowanych przez KNF:
https://www.knf.gov.pl/dla_rynku/egzaminy/Brokerzy_ubezpieczeniowi_egzaminy/testy
Wyjaśnienia przygotowała AI na podstawie tekstów aktów prawnych.

## Wymagania
- JDK 25 (np. JBR z Android Studio), Android SDK z platformą 37.
- Opcjonalnie do odtworzenia danych: Python 3.13, Tesseract 5 z językiem `pol`.

## Budowanie
```
gradlew.bat assembleDebug          # APK debug: app/build/outputs/apk/debug/
gradlew.bat test lint              # testy jednostkowe i lint
gradlew.bat connectedAndroidTest   # testy UI (emulator API 35)
```

Wersja podpisana (release) wymaga pliku `keystore.properties` w katalogu głównym
(poza repozytorium), z polami `storeFile`, `storePassword`, `keyAlias`, `keyPassword`:
```
gradlew.bat assembleRelease
```

## Dane
Pipeline danych w `scripts/` (Python, venv `.venv`):
pobranie PDF-ów → odczyt pytań (OCR + weryfikacja) → scalanie → wyjaśnienia → baza Room
(`app/src/main/assets/questions.db`). Szczegóły i liczby: `PROGRESS.md`.
