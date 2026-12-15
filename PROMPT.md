# Zadanie: Insurance Broker Study App

Zbuduj natywną aplikację na Androida do nauki do egzaminu KNF na brokera
ubezpieczeniowego. Każde pytanie ma mieć sprawdzoną odpowiedź i pełne
wyjaśnienie. Użytkownik będzie się z tego uczył do prawdziwego egzaminu, więc
poprawność treści jest ważniejsza niż tempo i liczba funkcji.

## Zasady pracy
- Pracuj samodzielnie, etap po etapie. Pytaj tylko, gdy blokuje Cię coś, czego
  nie możesz zrobić sam (np. logowanie).
- Prowadź `PROGRESS.md`: stan etapów, decyzje, liczby, problemy. Po przerwaniu
  sesji wznów pracę od tego pliku.
- Nie przechodź dalej, dopóki warunek ukończenia etapu nie jest spełniony.
- Commit i push po każdym etapie, a w etapie 8 po każdej zakończonej serii.
- Nie zgaduj. Czego nie da się potwierdzić, oznacz `needs_review`.
- Nie dodawaj funkcji spoza tego opisu.
- Interfejs i treści są po polsku, kod i nazwy w kodzie po angielsku.

## Fakty o egzaminie
- 100 pytań jednokrotnego wyboru, 4 odpowiedzi, 120 minut, próg 75 punktów,
  brak punktów ujemnych.
- Podstawa: rozporządzenie MF z 23.04.2019, Dz.U. 2019 poz. 879
  (https://eli.gov.pl/api/acts/DU/2019/879/text.html). Sprawdź, czy nadal
  obowiązuje.
- Działy: załącznik nr 2, część I (15 tematów wspólnych) i część II
  (7 tematów dla brokerów ubezpieczeniowych). Część III pomiń.

## Etap 0. Środowisko
- Projekt z Android Studio (Empty Activity, Kotlin DSL) już istnieje w tym
  folderze. Sprawdź JDK (może być JBR z Android Studio), ANDROID_HOME, adb,
  git, gh i Python.
- Doinstaluj Tesseract z językiem polskim (`pol`) oraz PyMuPDF i Pillow
  w venv.
- minSdk = 35 (VanillaIceCream). compileSdk i targetSdk: najnowsze stabilne.
  Wersje bibliotek sprawdź w dokumentacji, nie podawaj ich z pamięci.

**Gotowe, gdy:** `gradlew.bat assembleDebug` przechodzi.

## Etap 1. Repozytorium
- Utwórz przez `gh` PRYWATNE repo `Insurance-Broker-Study-App` (GitHub nie
  pozwala na spacje w nazwie). Nazwa aplikacji w telefonie: "Insurance Broker
  Study App".
- Do .gitignore dodaj pobrane PDF-y, obrazy stron, venv, klucze i pliki
  podpisu.
- Utwórz krótki CLAUDE.md z zasadami projektu i README z instrukcją budowania.

**Gotowe, gdy:** `gh repo view` potwierdza widoczność PRIVATE.

## Etap 2. Pobranie testów
- Źródło:
  https://www.knf.gov.pl/dla_rynku/egzaminy/Brokerzy_ubezpieczeniowi_egzaminy/testy
- Pobierz WSZYSTKIE zestawy I i II dla brokerów UBEZPIECZENIOWYCH, od 2019 do
  najnowszego. Pomiń reasekuracyjne.
- Jesienią 2026 było tam 29 sesji, czyli 58 plików. Może być ich już więcej.
- Uwaga: strona zawiera puste, ukryte linki do pliku z 26.09.2023. Przypisuj
  pliki według nagłówka z datą i widocznego tekstu linku, nie według nazwy.
- Pobieraj pojedynczo, z krótką przerwą. Zapisz `data/manifest.json`: data
  egzaminu, zestaw, URL, SHA-256, liczba stron.

**Gotowe, gdy:** każda sesja ma dwa zestawy, a każdy brak jest opisany.

## Etap 3. Odczyt pytań
Sprawdzone pliki z różnych lat nie miały warstwy tekstowej, więc załóż, że to
skany. Klucz odpowiedzi jest na końcu każdego pliku.
- Najpierw sprawdź warstwę tekstową. Jeśli jej nie ma, renderuj strony
  w 300 DPI.
- Przetestuj cały proces na 3 plikach: najstarszym, środkowym i najnowszym.
- Każdą stronę odczytaj dwiema metodami: Tesseract oraz odczyt obrazu przez
  subagenta. Porównaj wyniki, a różnice rozstrzygnij, patrząc na obraz.
- Klucz odczytaj dwa razy niezależnie. Każda różnica wymaga trzeciego odczytu.
- Szczególnie pilnuj: "nie", liczb, kwot, dat, numerów artykułów, ą/ę/ł/ż.
- Zapisuj pytanie dosłownie. Nie poprawiaj stylu ani treści KNF.

**Gotowe, gdy:** skrypt walidujący potwierdza dla każdego pliku numery 1–100,
po 4 odpowiedzi i po 1 literze klucza na pytanie, a ręczne porównanie
100 losowych pytań ze skanem nie wykazuje błędów zmieniających sens. Odstępstwa
wynikające z samego pliku KNF opisz w PROGRESS.md.

## Etap 4. Scalanie i działy
- Zestaw I i II z tej samej sesji mogą zawierać te same pytania w innej
  kolejności. Pytania mogą się też powtarzać między latami.
- Scal tylko pytania o tej samej treści i tych samych odpowiedziach, niezależnie
  od ich kolejności. Zachowaj wszystkie wystąpienia. Pytania podobne, ale
  różniące się liczbą lub słowem "nie", zostają osobne.
- Porównuj klucze po TREŚCI odpowiedzi, nie po literze. Rozbieżność w jednej
  sesji traktuj jako podejrzenie błędu odczytu, a między latami jako możliwą
  zmianę prawa.
- Przypisz każdemu pytaniu jeden z 22 tematów.
- Ustaw `shuffleOptions: false`, gdy odpowiedź odwołuje się do innych
  ("wszystkie powyższe", "a i b").

Format rekordu:
```json
{
  "id": "q_000123",
  "occurrences": [
    {"examDate": "2026-09-22", "set": "I", "number": 17, "officialLetter": "B"}
  ],
  "topic": "I.9",
  "text": "...",
  "options": [{"id": "o1", "text": "..."}, {"id": "o2", "text": "..."},
              {"id": "o3", "text": "..."}, {"id": "o4", "text": "..."}],
  "shuffleOptions": true,
  "officialOptionId": "o2",
  "currentOptionId": "o2",
  "status": "confirmed",
  "statusNote": null,
  "explanation": {
    "summary": "...",
    "whyCorrect": "...",
    "whyOthersWrong": {"o1": "...", "o3": "...", "o4": "..."},
    "sources": [{"act": "...", "provision": "...", "url": "...",
                 "checkedOn": "RRRR-MM-DD"}]
  }
}
```

**Gotowe, gdy:** raport podaje liczbę pytań przed scaleniem i po nim, liczbę
na dział oraz listę wszystkich rozbieżności w kluczach.

## Etap 5. Biblioteka prawa
Zbierz raz, w `research/law/`, aktualne teksty jednolite z ISAP, ELI i EUR-Lex,
żeby agenci pracowali na przepisach, a nie na pamięci. Co najmniej:
- Kodeks cywilny,
- ustawa o działalności ubezpieczeniowej i reasekuracyjnej,
- ustawa o dystrybucji ubezpieczeń,
- ustawa o ubezpieczeniach obowiązkowych, UFG i PBUK,
- ustawa o rozpatrywaniu reklamacji i o Rzeczniku Finansowym,
- ustawy o rachunkowości, o VAT i o przeciwdziałaniu praniu pieniędzy,
- dyrektywy IDD i Wypłacalność II oraz RODO.

Uzupełnij listę o akty, które wynikają z pytań. Przy każdym zapisz datę stanu
prawnego, późniejsze zmiany i to, czy akt nadal obowiązuje.

**Gotowe, gdy:** każdy akt ma źródło, datę i status.

## Etap 6. Próbka wyjaśnień
Przygotuj 30 pytań z różnych działów i lat, w tym 5 sprzed 2021 r. Przepuść je
przez proces z etapu 8. Oceń wynik krytycznie, popraw instrukcje agentów
i powtarzaj, aż żadne wyjaśnienie nie zawiera błędu merytorycznego ani
nieistniejącego przepisu.

## Etap 7. Aplikacja
Technologia: Kotlin, Jetpack Compose, Material 3, Navigation, Room, MVVM.
Działa w całości offline, bez kont, reklam i analityki.

Dane: pytania w gotowej bazie Room dołączonej do aplikacji, postęp użytkownika
w OSOBNEJ bazie. Aktualizacja pytań nie może skasować postępu.

Wygląd: użyj skilla `ui-ux-pro-max` ze stosem Jetpack Compose. Najpierw
wygeneruj spójny system (kolory, typografia, odstępy, komponenty), zapisz go
w `design-system/`, potem buduj ekrany. Wymagany jasny i ciemny motyw, wygodne
czytanie długich tekstów, obsługa powiększonej czcionki i TalkBack. Poprawność
odpowiedzi pokazuj kolorem ORAZ ikoną i tekstem.

Ekrany i tryby:
1. Start: kontynuuj naukę, liczba powtórek na dziś, postęp.
2. Nauka z wyjaśnieniem: pytanie, wybór, od razu wynik. Kolejno: krótkie
   podsumowanie, czemu ta odpowiedź, czemu nie każda z pozostałych, przepis
   z linkiem.
3. Egzamin próbny: 100 pytań, 120 minut, próg 75. Bez podpowiedzi w trakcie,
   z oznaczaniem pytań i powrotem do nich. Dwa warianty: losowy albo konkretna
   sesja KNF. Na końcu wynik, podział na działy i omówienie błędów. Czas
   i odpowiedzi przetrwają zamknięcie aplikacji.
4. Inteligentne powtórki: algorytm SM-2. Błędne pytania wracają szybciej.
5. Nauka według działów: 22 tematy, skuteczność w każdym, wskazanie
   najsłabszych.
6. O aplikacji: źródło pytań z adresem strony KNF (wymóg KNF), data stanu
   prawnego i informacja, że wyjaśnienia przygotowała AI.

Statusy w aplikacji:
- `changed_by_law`: pokaż odpowiedź według obecnego prawa, a pod nią klucz KNF
  z dnia egzaminu i opis zmiany.
- `needs_review` i `key_disputed`: zalicza klucz KNF, widoczna plakietka
  "do sprawdzenia".
- `obsolete`: poza losowym egzaminem i powtórkami, dostępne w archiwalnej sesji.
- W archiwalnej sesji KNF wynik licz według oryginalnego klucza.

Testy: logika egzaminu, SM-2, mieszanie odpowiedzi, statusy, zachowanie postępu
po aktualizacji bazy oraz test UI trybu nauki i egzaminu.

**Gotowe, gdy:** testy i lint przechodzą, aplikacja działa na emulatorze API 35,
a zrzuty wszystkich ekranów w obu motywach zostały obejrzane i poprawione.

## Etap 8. Wyjaśnienia: 30 agentów
Użyj workflow z 30 agentami piszącymi pracującymi równolegle. Jeden agent nie
dostaje setek pytań naraz, bo jakość spada. Dziel na paczki po 10 pytań z tego
samego działu. Wolny agent bierze następną paczkę. Zacznij od najnowszych sesji.
Dziel pracę na serie, żeby nie przekroczyć limitu 1000 agentów na uruchomienie.

**Agent piszący**, dla każdego pytania:
1. Zanim spojrzy na klucz, samodzielnie ustala odpowiedź na podstawie
   `research/law/`.
2. Porównuje ją z kluczem KNF.
3. Pisze: podsumowanie w 1 zdaniu, uzasadnienie poprawnej odpowiedzi
   (3–6 zdań) i po 1–3 zdania, czemu błędna jest KAŻDA z pozostałych.
4. Podaje konkretny przepis (artykuł, ustęp, punkt) i link. Przy pytaniach
   nieprawnych podaje wiarygodne źródło.
5. Odwołuje się do treści odpowiedzi, nigdy do liter, bo aplikacja je miesza.
6. Pisze prostym językiem i wyjaśnia trudne pojęcia.

**Agent sprawdzający** (inny niż piszący, najmocniejszy dostępny model) otwiera
wskazany przepis i potwierdza, że istnieje, obowiązuje i naprawdę uzasadnia
odpowiedź. Próbuje obalić wyjaśnienie. Błędy wracają do poprawy, najwyżej
2 razy, potem `needs_review`.

**Poprawianie odpowiedzi.** Nigdy nie nadpisuj `officialOptionId`. Zmieniasz
tylko `currentOptionId` i status:
- `confirmed`: klucz zgodny z obecnym prawem.
- `changed_by_law`: prawo się zmieniło. Wymaga wskazania nowelizacji, daty
  i linku oraz zgody dwóch niezależnych agentów sprawdzających.
- `obsolete`: po zmianach żadna odpowiedź nie jest poprawna albo przepis
  usunięto.
- `key_disputed`: klucz wygląda na błędny mimo braku zmiany prawa. Najpierw
  porównaj ze skanem, czy to nie błąd odczytu.
- `needs_review`: brak pewności.

Każdy agent zapisuje wynik tylko do własnego pliku
`data/explanations/batch_XXXX.json`. Skrypt sprawdza schemat, scala paczki
i buduje bazę. Po wyczerpaniu limitu wznów tylko brakujące paczki.

**Gotowe, gdy:** 100% pytań ma wyjaśnienie i status, każda paczka przeszła
kontrolę, a dodatkowy audyt 150 losowych pytań przez świeżych agentów daje mniej
niż 2% błędów merytorycznych. Przy gorszym wyniku popraw proces i powtórz
słabe działy.

## Etap 9. Wydanie
- Zbuduj podpisany APK. Keystore trzymaj poza repo i powiedz mi, gdzie jest
  i że muszę zrobić jego kopię.
- Przejdź na emulatorze pełną ścieżkę: nauka, egzamin, powtórki, działy,
  restart.
- Utwórz release v1.0.0 na GitHubie z APK.
- Zapisz `docs/REVIEW.md`: wszystkie pytania `changed_by_law`, `key_disputed`,
  `obsolete` i `needs_review` z uzasadnieniem, żebym mógł je sam przejrzeć.

Na koniec napisz krótko: liczba pytań, liczba w każdym statusie, wynik audytu,
co nie wyszło i jak zainstalować APK na telefonie.