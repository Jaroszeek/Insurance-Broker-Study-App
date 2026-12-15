# CLAUDE.md

Aplikacja na Androida do nauki do egzaminu KNF dla brokerów ubezpieczeniowych.
Pełne zadanie: `PROMPT.md`. Stan prac: `PROGRESS.md` (wznawiaj od niego).

## Zasady
- Poprawność treści > tempo i liczba funkcji. Nie zgaduj; czego nie da się potwierdzić, oznacz `needs_review`.
- Pytania KNF zapisuj dosłownie, bez poprawiania stylu.
- Nigdy nie nadpisuj `officialOptionId`; zmieniaj tylko `currentOptionId` i `status`.
- Wyjaśnienia odwołują się do treści odpowiedzi, nigdy do liter (aplikacja miesza odpowiedzi).
- Interfejs i treści po polsku; kod i nazwy w kodzie po angielsku.
- Bez funkcji spoza `PROMPT.md`. Bez kont, reklam, analityki; aplikacja w pełni offline.
- Pytania w bazie Room dołączonej do APK; postęp użytkownika w osobnej bazie.
- Commit i push po każdym etapie.

## Układ
- `app/` – aplikacja (Kotlin, Compose, Material 3, Room, Navigation, MVVM).
- `scripts/` – Python (venv `.venv`): pobieranie, OCR, walidacja, scalanie, budowa bazy.
- `data/` – `manifest.json`, odczytane pytania, `questions.json`, `explanations/`.
- `research/law/` – teksty aktów prawnych (źródło, data stanu prawnego, status).
- `design-system/` – system wizualny aplikacji.
- `docs/` – raporty, `REVIEW.md`.

## Narzędzia
- Python: `.venv\Scripts\python`. Tesseract: `C:\Program Files\Tesseract-OCR\tesseract.exe`,
  model `pol` z tessdata_best w `tools/tessdata_best/` (nie w repo).
- Build: `gradlew.bat assembleDebug`, testy: `gradlew.bat test connectedAndroidTest lint`.
