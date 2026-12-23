## Co nie wyszło lub odbiega od założeń

- **Modele.** Założenie mówiło o kontroli na najmocniejszym dostępnym modelu. Limity użycia wyczerpały się 16 i 19 grudnia 2026 r., więc kontrolowały kolejno Claude Fable 5.2, Opus 5.5 i (od 23 grudnia, decyzją użytkownika) Sonnet 5.6. Piszącym był Opus 5.5. Kontrola spójności, porównanie ze skanami, ponowne rozstrzyganie i oba audyty to Sonnet 5.6.
- **Pierwszy audyt niezaliczony** (3/150): jedna błędna odpowiedź (klucz sprzeczny z obecnym prawem), jedno mylące zdanie, jeden niesłuszny status. Szukając podobnych przypadków, znaleziono 19 pytań, w których po zmianie prawa żadna opcja nie jest już poprawna (`obsolete`); wcześniejsza kontrola za słabo sprawdzała aktualność klucza na dziś.
- **Audyt to próba, nie dowód.** Wynik 0 błędów na 150 pytań oznacza, że odsetek błędów w całej bazie jest z 95-procentową pewnością niższy niż ok. 2%, a nie że błędów nie ma. Audytorem było AI, nie prawnik.
- **Błąd w skrypcie scalającym:** w q_000734 klucz KNF był przypisany do niewłaściwej opcji; poprawiono skrypt i dane.
- **`needs_review`:** 89 pytań pozostaje do ostrożnego traktowania; część to wyjaśnienia, które nie przeszły kontroli w dwóch rundach i zostały poprawione później (zgodnie z zasadą zachowują ten status). Lista: `docs/REVIEW.md`.
- **Pytania bez klucza KNF (sesje od 2025 r.)** mają odpowiedzi ustalone z przepisów i źródeł, a nie oficjalne.
- **Prawo się zmienia.** Aplikacja działa offline i nie aktualizuje treści sama.
- **Test końcowy** wykrył, że niedokończony egzamin zapisywał pytania bez odpowiedzi jako błędne; poprawiono przed wydaniem i dodano test.
