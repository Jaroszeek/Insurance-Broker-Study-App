# Raport etapu 6 – próbka wyjaśnień

Data: 2026-12-16. Stan prawny: 2026-12-16 (biblioteka `research/law/`, 109 aktów).

## Próbka

- 30 pytań w 3 paczkach (9001–9003), losowanie z ziarnem 20261216, warstwowo po działach; 12 pytań z sesji sprzed 2021 r. (wymagane ≥ 5).
- 23 pytania z kluczem KNF, 7 bez klucza (sesje 2025+).
- Proces (workflow `scripts/workflows/explain.js`): ślepy piszący (bez klucza) + ślepy drugi rozwiązujący → porównanie skryptem z kluczem KNF / ze sobą → rozstrzygający przy sporze → sprawdzający na najmocniejszym modelu (Claude Fable 5.2) z maks. 2 rundami poprawek → drugi sprawdzający zmiany prawa (Fable 5.2). Status ustala skrypt `scripts/assemble_explanations.py`, nie agent.
- Ślepota sprawdzona w transkryptach: piszący i rozwiązujący czytali tylko własny plik wejściowy i bibliotekę prawa (0 odczytów `questions_merged`, `expl_args`, cudzych szkiców).

## Iteracja 1 (paczki 9001–9003)

| Miara | Wynik |
|---|---|
| Ślepy piszący = klucz KNF | 22/23 (jedyna różnica: zmiana prawa q_001518) |
| Piszący = drugi rozwiązujący | 30/30 |
| Kontrola 1 – odrzucone | 3/30 (wszystkie w paczce 9003, dział II.6) |
| Wynik końcowy | 28 confirmed, 1 changed_by_law, 1 needs_review |

Wykryte błędy i reakcja:
- **q_001518** (kara Rzecznika Finansowego): klucz KNF 100 000 zł był zgodny z prawem w 2022 r.; od 2023-01-01 art. 32 ust. 1 ustawy o reklamacjach przewiduje 1 000 000 zł (Dz.U. 2022 poz. 2640). Rozstrzygający i niezależny drugi sprawdzający zgodnie: `changed_by_law`. Klucz KNF zachowany w `officialOptionId`.
- **q_000459, q_002116**: wyjaśnienia cytowały nieobowiązujące OWU Warty (C 8390, C8030). Po poprawce – aktualne OWU (C8392, C8032), przepisy sprawdzone w tekście. → Zmiana instrukcji: cytować aktualną wersję OWU z datą obowiązywania.
- **q_000767** (EML): obaj ślepi rozwiązujący zgodnie wybrali odpowiedź, którą sprawdzający uznał za wątpliwą; definicje rynkowe EML są sprzeczne, KNF nie opublikowała klucza. Wynik: `needs_review` z uczciwym wyjaśnieniem. → Zmiany: zgodność dwóch ślepych rozwiązań nie wystarcza przy niskiej pewności (niska pewność → `needs_review`); przy pojęciach rynkowych o sprzecznych definicjach porównać źródła i obniżyć pewność; sprawdzający może oznaczyć „odpowiedź najlepiej uzasadniona, ale niepewna” (`answerUncertain`) bez odrzucania poprawnego tekstu.

Inne poprawki procesu po iteracji 1:
- osobny krótki komunikat dla uczącego się (`statusNote`) i szczegółowe uwagi dla przeglądu (`reviewNote`, trafiają do `docs/REVIEW.md`);
- składanie wyników rozróżnia „sprawdzający odrzucił” od „kontrola nie została wykonana” (paczka niekompletna = ponowne uruchomienie, nie `needs_review`);
- o wyniku kontroli decyduje ustrukturyzowany wynik, na którym działał workflow (zapis w `data/explanations/runs/`).

## Iteracja 2 (paczki 9013 = ponownie 9003 oraz 9004 = 10 nowych pytań z działu II.6)

ITERACJA2

## Ocena

OCENA
