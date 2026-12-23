# Broker KNF – nauka: raport końcowy

Stan na 2026-12-01 (ostatnia sesja KNF); stan prawny wyjaśnień: 16–23 grudnia 2026 r. (data sprawdzenia przy każdym źródle). Wersja aplikacji 1.0.0.

## Podsumowanie

| Miara | Wartość |
|---|---|
| Pliki testów KNF | 60 (30 sesji × zestawy I i II, 2019-02-26 – 2026-12-01) |
| Pytania po scaleniu (unikalne) | 2123 |
| Pytania z wyjaśnieniem i statusem | 2123 (100.0%) |
| Z kluczem KNF / bez klucza (sesje 2025+) | 1215 / 908 |
| Status `confirmed` | 2000 |
| Status `changed_by_law` | 2 |
| Status `key_disputed` | 13 |
| Status `obsolete` | 19 |
| Status `needs_review` | 89 |
| Audyt 150 losowych pytań (świeży agenci) | błędy merytoryczne: 0/150 = 0.0% (próg < 2%) |
| Akty prawne w bibliotece | 109 (13 UE) |

## Jak powstały dane

1. **Pobranie** – wszystkie testy dla brokerów ubezpieczeniowych ze strony KNF (skany PDF), z sumami SHA-256 (`data/manifest.json`).
2. **Odczyt** – każda strona odczytana przez agenta AI i niezależnie przez Tesseract; każda różnica rozstrzygnięta przez agenta patrzącego na skan; klucz odczytany trzema niezależnymi metodami (piksele + 2 odczyty wizualne), zgodność 100%; kontrola 100 losowych pytań bez błędów sensu.
3. **Scalanie** – te same pytania z różnych sesji połączone (klucze porównane po treści; ponowna kontrola 4000 wystąpień kluczy wykryła i usunęła 1 błąd przypisania, q_000734), przypisanie do 22 działów z rozporządzenia (Dz.U. 2019 poz. 879).
4. **Biblioteka prawa** – teksty jednolite aktów (ISAP/ELI, EUR-Lex) z datą stanu prawnego, późniejszymi zmianami i statusem obowiązywania na dziś (`research/law/INDEX.md`).
5. **Wyjaśnienia** – dla każdej paczki 10 pytań: piszący ustala odpowiedź bez znajomości klucza; drugi niezależny rozwiązujący (pytania bez klucza); spór → rozstrzygający; osobny agent sprawdzający otwiera przepisy i próbuje obalić wyjaśnienie; do 2 rund poprawek; zmiana prawa wymaga zgody drugiego niezależnego sprawdzającego. Status nadaje skrypt, nie agent. Agenci nie mogą zmienić `officialOptionId` (klucz KNF).
6. **Kontrole końcowe** – spójność pytań pokrewnych, porównanie spornych kluczy ze skanem, audyt 150 losowych pytań; po pierwszym audycie dodatkowo ponowne rozstrzygnięcie 228 ryzykownych pytań (z niezależną weryfikacją) i przegląd aktualności 1087 potwierdzonych pytań z kluczem.

## Wyjaśnienia – liczby

- Ślepy piszący zgodny z kluczem KNF: 1176/1215 pytań z kluczem (96.8%). Różnice rozstrzygał osobny agent (zmiana prawa / błąd klucza / klucz poprawny).
- Pytania bez klucza KNF: 908; z nich `confirmed` (zgodne dwa niezależne ślepe rozwiązania + kontrola): 858, `needs_review`: 50.
- Ostatnia runda kontroli (liczba pytań): 1 – 1358, 2 (po 1 poprawce) – 586, 3 (po 2 poprawkach) – 179.

| Dział | Nazwa | Pytań | confirmed | changed_by_law | key_disputed | obsolete | needs_review | piszący = klucz KNF |
|---|---|---|---|---|---|---|---|---|
| I.1 | podstawowe wiadomości z historii ubezpieczeń gospodarczych | 32 | 28 | 0 | 0 | 0 | 4 | 25/30 |
| I.2 | cechy rozwoju współczesnych ubezpieczeń gospodarczych | 1 | 1 | 0 | 0 | 0 | 0 | 1/1 |
| I.4 | funkcje i zasady ubezpieczeń | 3 | 3 | 0 | 0 | 0 | 0 | 2/2 |
| I.5 | wybrane zagadnienia z prawa cywilnego i gospodarczego | 125 | 120 | 0 | 0 | 1 | 4 | 72/72 |
| I.6 | źródła i zasady prawa ubezpieczeniowego | 153 | 147 | 0 | 0 | 0 | 6 | 83/83 |
| I.7 | podstawy prawne działalności brokerskiej | 110 | 108 | 0 | 0 | 1 | 1 | 59/59 |
| I.8 | podstawy prawne działalności agencyjnej w zakresie ubezpieczeń | 23 | 22 | 0 | 0 | 1 | 0 | 10/10 |
| I.9 | umowa ubezpieczenia i stosunek ubezpieczenia | 227 | 218 | 0 | 0 | 0 | 9 | 111/113 |
| I.10 | polski i jednolity europejski rynek ubezpieczeniowy i reasekuracyjny | 317 | 302 | 1 | 4 | 3 | 7 | 188/191 |
| I.11 | rola i znaczenie reasekuracji i koasekuracji w podziale ryzyka | 11 | 9 | 0 | 0 | 0 | 2 | 7/7 |
| I.12 | kryteria wyboru i oceny zakładu ubezpieczeń i zakładu reasekuracji | 49 | 44 | 0 | 1 | 3 | 1 | 36/37 |
| I.13 | etyka zawodowa brokera | 1 | 1 | 0 | 0 | 0 | 0 | – |
| II.1 | podstawowe pojęcia związane z obsługą ubezpieczeń gospodarczych - definicje stosowane w ogólnych warunkach ubezpieczeń | 142 | 135 | 0 | 2 | 0 | 5 | 62/68 |
| II.2 | procedury zarządzania ryzykiem | 57 | 43 | 0 | 0 | 0 | 14 | 29/29 |
| II.3 | umowa brokerska i odpowiedzialność brokera | 1 | 1 | 0 | 0 | 0 | 0 | 1/1 |
| II.5 | ubezpieczenia nietypowe | 3 | 2 | 0 | 0 | 0 | 1 | 2/2 |
| II.6 | znajomość podstawowych produktów ubezpieczeniowych funkcjonujących na polskim rynku | 868 | 816 | 1 | 6 | 10 | 35 | 488/510 |

## Zmiany prawa od dnia egzaminu

- **q_001399** (obsolete): Zmieniono § 4 ust. 1: minimalna suma gwarancyjna wynosi 1 564 610 euro na jedno zdarzenie i 2 315 610 euro na wszystkie zdarzenia (poprzednio 1 300 380 i 1 924 560 euro). – Rozporządzenie Ministra Finansów z dnia 19 września 2024 r. zmieniające rozporządzenie w sprawie obowiązkowego ubezpieczenia odpowiedzialności cywilnej z tytułu wykonywania działalności brokerskiej, w mocy od 2024-10-09.
- **q_001410** (obsolete): W art. 8a ust. 3 Prawa o adwokaturze właściwość okręgowej rady adwokackiej do kontroli ubezpieczenia OC ustala się według miejsca siedziby zawodowej adwokata zamiast miejsca zamieszkania. – Ustawa z dnia 4 września 2026 r. o zmianie ustawy – Prawo o adwokaturze oraz ustawy o świadczeniu przez prawników zagranicznych pomocy prawnej w Rzeczypospolitej Polskiej, w mocy od 2026-10-17.
- **q_001488** (obsolete): Opłata ewidencyjna nie jest już równowartością 1 euro: jej wysokość określają przepisy o ruchu drogowym, a rozporządzenie (Dz.U. 2023 poz. 1246) ustala ją na 4,68 zł. – Ustawa z dnia 26 maja 2023 r. o zmianie ustawy - Prawo o ruchu drogowym oraz niektórych innych ustaw, w mocy od 2023-07-01.
- **q_001518** (changed_by_law): Do 31 grudnia 2022 r. art. 32 ust. 1 ustawy o rozpatrywaniu reklamacji (t.j. Dz.U. 2022 poz. 187) pozwalał Rzecznikowi Finansowemu nałożyć na podmiot rynku finansowego karę pieniężną do 100 000 zł. Od 1 stycznia 2023 r. limit za naruszenie obowiązków z art. 4, art. 6–10, art. 30 i art. 31 wynosi 1 000 000 zł; kwota 100 000 zł pozostała tylko w nowym art. 32 ust. 1b, za naruszenie obowiązku udziału w pozasądowym postępowaniu przed Rzecznikiem (art. 37). – Ustawa z dnia 1 grudnia 2022 r. o zmianie ustawy o rozpatrywaniu reklamacji przez podmioty rynku finansowego i o Rzeczniku Finansowym oraz niektórych innych ustaw, w mocy od 2023-01-01.
- **q_001525** (obsolete): Obowiązek OC dotyczy operatorów dronów o masie startowej od 0,25 do 20 kg, a minimalna suma gwarancyjna wynosi 50 000 SDR zamiast 3 000 SDR. – Ustawa z dnia 24 stycznia 2025 r. o zmianie ustawy – Prawo lotnicze oraz niektórych innych ustaw, w mocy od 2025-11-13.
- **q_001658** (obsolete): Art. 52 otrzymał nowe brzmienie: minimalne sumy gwarancyjne OC rolników to 29 876 400 zł (szkody na osobie) i 6 021 600 zł (szkody w mieniu) zamiast równowartości 5 210 000 euro i 1 050 000 euro; nowe sumy stosuje się do umów zawartych od 23 grudnia 2023 r. – Ustawa z dnia 13 września 2024 r. o zmianie ustawy o ubezpieczeniach obowiązkowych, UFG i PBUK oraz ustawy o działalności ubezpieczeniowej i reasekuracyjnej, w mocy od 2024-11-06.
- **q_001687** (obsolete): Uchylono art. 98 ust. 9b ustawy o obrocie instrumentami finansowymi, a z nim rozporządzenie o obowiązkowym OC domu maklerskiego (Dz.U. 2020 poz. 487); tego obowiązkowego ubezpieczenia już nie ma. – Ustawa z dnia 1 października 2021 r. o zmianie ustawy o obrocie instrumentami finansowymi oraz niektórych innych ustaw, w mocy od 2021-12-10.
- **q_001703** (obsolete): Od 1 stycznia 2023 r. Rzecznik Finansowy sporządza opinię tylko na wniosek strony postępowania (nowy art. 40), a przepis o załączaniu opinii do protokołu (art. 41 ust. 3) został uchylony. – Ustawa z dnia 1 grudnia 2022 r. o zmianie ustawy o rozpatrywaniu reklamacji przez podmioty rynku finansowego i o Rzeczniku Finansowym oraz niektórych innych ustaw (Dz.U. 2022 poz. 2640), w mocy od 2023-01-01.
- **q_001718** (changed_by_law): Art. 11 pkt 1 tej ustawy uchylił art. 8 ust. 2 i 3 ustawy o ubezpieczeniach obowiązkowych, UFG i PBUK. Do 28 września 2023 r. zakład ubezpieczeń musiał przy każdym ustaleniu lub zmianie taryfy składek za ubezpieczenia z art. 4 pkt 1–3 (OC posiadaczy pojazdów, OC rolników, budynki rolnicze) przedstawić organowi nadzoru w ciągu 14 dni informacje o taryfach i podstawach ich ustalenia, wraz z analizą szkodowości i kosztów. Od 29 września 2023 r. (ustawa ogłoszona 29 sierpnia 2023 r., wchodzi w życie po 30 dniach; art. 11 nie należy do wyjątków z art. 73) takiego obowiązku nie ma. – Ustawa z dnia 16 sierpnia 2023 r. o zmianie niektórych ustaw w związku z zapewnieniem rozwoju rynku finansowego oraz ochrony inwestorów na tym rynku, w mocy od 2023-09-29.
- **q_001754** (obsolete): Z dniem 18 kwietnia 2026 r. uchylono art. 479[45] k.p.c., który był podstawą prowadzenia przez Prezesa UOKiK rejestru postanowień uznanych za niedozwolone; skończył się też 10-letni okres przejściowy. UOKiK udostępnia dawne wpisy w swoim serwisie, ale żaden organ nie ma już ustawowego obowiązku prowadzenia takiego rejestru. – Ustawa z dnia 5 sierpnia 2015 r. o zmianie ustawy o ochronie konkurencji i konsumentów oraz niektórych innych ustaw, w mocy od 2026-04-18.
- **q_001789** (obsolete): Zmieniono § 4 ust. 1: minimalna suma gwarancyjna wynosi 1 564 610 euro na jedno zdarzenie i 2 315 610 euro na wszystkie zdarzenia (poprzednio 1 300 380 i 1 924 560 euro). – Rozporządzenie Ministra Finansów z dnia 19 września 2024 r. zmieniające rozporządzenie w sprawie obowiązkowego ubezpieczenia odpowiedzialności cywilnej z tytułu wykonywania czynności agencyjnych, w mocy od 2024-10-09.
- **q_001809** (obsolete): Kwota bazowa z art. 272 ust. 1 pkt 2 ustawy została zwaloryzowana z 3 700 000 do 4 000 000 euro i ma zastosowanie od początku roku obrotowego następującego po ogłoszeniu komunikatu. – Komunikat Komisji Nadzoru Finansowego z dnia 19 października 2022 r. w sprawie zmiany wartości kwot bazowych nieprzekraczalnego dolnego progu minimalnego wymogu kapitałowego, w mocy od 2023-01-01.
- **q_001870** (obsolete): Od 1 stycznia 2023 r. kara za naruszenie obowiązków z art. 4, art. 6–10, art. 30 i art. 31 wynosi do 1 000 000 zł (art. 32 ust. 1); limit 100 000 zł dotyczy tylko naruszenia art. 37 (art. 32 ust. 1b). – Ustawa z dnia 1 grudnia 2022 r. o zmianie ustawy o rozpatrywaniu reklamacji przez podmioty rynku finansowego i o Rzeczniku Finansowym oraz niektórych innych ustaw (Dz.U. 2022 poz. 2640), w mocy od 2023-01-01.
- **q_001881** (obsolete): Kwota bazowa z art. 272 ust. 1 pkt 1 ustawy została zwaloryzowana z 2 500 000 do 2 700 000 euro i ma zastosowanie od początku roku obrotowego następującego po ogłoszeniu komunikatu. – Komunikat Komisji Nadzoru Finansowego z dnia 19 października 2022 r. w sprawie zmiany wartości kwot bazowych nieprzekraczalnego dolnego progu minimalnego wymogu kapitałowego, w mocy od 2023-01-01.
- **q_001908** (obsolete): Od 31 grudnia 2020 r. kompetencje pilotów dronów określają przepisy unijne; krajowy egzamin państwowy VLOS, przed którym okazywano polisę OC, nie jest już drogą do uzyskania uprawnień. – Rozporządzenie wykonawcze Komisji (UE) 2019/947 (termin stosowania zmieniony rozporządzeniem (UE) 2020/746), w mocy od 2020-12-31.
- **q_001927** (obsolete): Minimalną sumę gwarancyjną OC rolników dla szkód w mieniu określono w złotych: 6 021 600 zł na jedno zdarzenie (stosowaną od 23 grudnia 2023 r. na zasadach art. 3), zamiast równowartości 1 050 000 euro. – Ustawa z dnia 13 września 2024 r. o zmianie ustawy o ubezpieczeniach obowiązkowych, UFG i PBUK oraz ustawy o działalności ubezpieczeniowej i reasekuracyjnej (Dz.U. 2024 poz. 1565), w mocy od 2024-11-06.
- **q_001944** (obsolete): Nowe brzmienie art. 3 ust. 2 usunęło warunek, że reklamację elektroniczną można złożyć tylko środkami wskazanymi do tego celu przez podmiot rynku finansowego. – Ustawa z dnia 17 października 2025 r. o zmianie ustawy o rozpatrywaniu reklamacji przez podmioty rynku finansowego, o Rzeczniku Finansowym i o Funduszu Edukacji Finansowej, w mocy od 2026-02-13.
- **q_002053** (obsolete): Art. 52 otrzymał nowe brzmienie: minimalne sumy gwarancyjne OC rolników to 29 876 400 zł (szkody na osobie) i 6 021 600 zł (szkody w mieniu) na jedno zdarzenie. Wcześniej, od 31.12.2018 r. (Dz.U. 2018 poz. 2448), było to 5 210 000 i 1 050 000 euro. – Ustawa z dnia 13 września 2024 r. o zmianie ustawy o ubezpieczeniach obowiązkowych, Ubezpieczeniowym Funduszu Gwarancyjnym i Polskim Biurze Ubezpieczycieli Komunikacyjnych oraz ustawy o działalności ubezpieczeniowej i reasekuracyjnej, w mocy od 2024-11-06.
- **q_002064** (obsolete): Kwota bazowa z art. 272 ust. 1 pkt 1 ustawy została zwaloryzowana z 2 500 000 do 2 700 000 euro i ma zastosowanie od początku roku obrotowego następującego po ogłoszeniu komunikatu. – Komunikat Komisji Nadzoru Finansowego z dnia 19 października 2022 r. w sprawie zmiany wartości kwot bazowych nieprzekraczalnego dolnego progu minimalnego wymogu kapitałowego, w mocy od 2023-01-01.
- **q_002099** (obsolete): Początek ustawowego okresu przymrozków wiosennych przesunięto z 15 kwietnia na 1 kwietnia (koniec okresu: 30 czerwca), więc żadna z podanych opcji nie jest dziś prawidłowa. – Ustawa z dnia 27 listopada 2024 r. o zmianie ustawy o ubezpieczeniach upraw rolnych i zwierząt gospodarskich, w mocy od 2025-01-01.
- **q_002117** (obsolete): Uchylono progi szkody (franszyzę integralną, art. 6 ust. 2) i wprowadzono franszyzę redukcyjną 10–35% sumy ubezpieczenia (art. 6 ust. 3, stosowany od ogłoszenia pozytywnej decyzji Komisji Europejskiej), więc żadna z odpowiedzi nie jest dziś prawidłowa. – Ustawa z dnia 11 czerwca 2026 r. o zmianie ustawy o ubezpieczeniach upraw rolnych i zwierząt gospodarskich, w mocy od 2026-09-01.

## Spójność pytań pokrewnych

Sprawdzono 202 powiązane pytania w 89 grupach: 194 bez uwag, 0 błędnych odpowiedzi. 5 wyjaśnień miało sprzeczność lub nieścisłość, 3 pytania uznano za niepewne (2 już miały status needs_review). Poprawiono 6 pytań (data/explanations/corrections.json); q_001143 i q_001539 dostały status needs_review.

## Porównanie spornych kluczy ze skanem

10 pytań z kwestionowanym kluczem porównano ze skanami arkuszy i kluczy: treść, opcje i litera klucza zgodne we wszystkich 10. Rozbieżności nie wynikają z błędów odczytu.

## Audyt

Próba: 150 losowych pytań z bazy końcowej (ziarno w `data/audit/sample.json`). Każde pytanie: świeży agent odpowiada bez wglądu w aplikację, potem inny świeży agent ocenia odpowiedź, status i wyjaśnienie. Zgodność ślepej odpowiedzi z aplikacją: 149/150.

| Ocena | Liczba |
|---|---|
| correct | 147 |
| minor_issue | 3 |

To drugi audyt. **Pierwszy nie przeszedł**: 3/150 = 2.0% przy progu poniżej 2%. Błędy z pierwszego audytu:

- q_001808: Art. 94 ust. 1 unijnego kodeksu celnego: gwarant nie wymaga zatwierdzenia, jeżeli jest instytucją kredytową, finansową lub zakładem ubezpieczeń akredytowanym w Unii zgodnie z przepisami unijnymi. Oficjalna strona MF (https://www.podatki.gov.pl/clo/gwaranci-celni/, aktualizacja 15.12.2025) wymienia wprost dwie grupy gwarantów:…
- q_000678: Answer o3 is correct (art. 812 § 4 KC). The 'why wrong' text for o4 makes an overbroad false claim: non-payment of a subsequent instalment (art. 814 § 3) 'może co najwyżej spowodować ustanie odpowiedzialności ubezpieczyciela'. In personal insurance, art. 830 § 2 KC goes further: unless otherwise agreed, the contract is deemed…
- q_000543: Answer o2 (28 000) is correct, but the status is wrong. The app shows needs_review with the note 'Źródła nie rozstrzygają tego jednoznacznie, a KNF nie opublikowała klucza.' The KNF 2024 activity report (rozdz. 11.2.2.1, tabela 45) states unambiguously that 28 365 agents were registered on 31.12.2024. It also gives 30 467, 29…

Poprawiono całą klasę podobnych pytań, a nie tylko te trzy, i wylosowano nową próbę (7 z 150 pytań się powtórzyło). Drobne uwagi z drugiego audytu też poprawiono.

## Aplikacja

- Kotlin, Jetpack Compose, Material 3, Navigation, Room, MVVM; Android 15+ (minSdk 35), w pełni offline, bez kont, reklam i analityki.
- Nauka z wyjaśnieniem (skrót → dlaczego ta odpowiedź → dlaczego nie pozostałe → przepisy z linkami), egzamin próbny (100 pytań, 120 minut, próg 75, oznaczanie pytań, losowy lub konkretna sesja KNF, wynik z podziałem na działy i omówieniem błędów, stan zachowany po zamknięciu), powtórki SM-2, działy z najsłabszymi, ekran „O aplikacji”.
- Odpowiedzi w aplikacji są mieszane; wyjaśnienia odwołują się do treści, nie do liter. Archiwalne sesje KNF liczone według klucza z dnia egzaminu.
- Testy: logika egzaminu, SM-2, mieszanie, statusy, zachowanie postępu po aktualizacji bazy pytań, UI nauki i egzaminu; lint bez błędów; jasny i ciemny motyw, duża czcionka, TalkBack.

## Instalacja

1. Pobierz `broker-knf-1.0.0.apk` z wydania v1.0.0 na GitHubie (Releases).
2. Otwórz plik na telefonie (Android 15 lub nowszy) i zezwól na instalację z tego źródła.
3. Lista pytań wątpliwych z uzasadnieniem: `docs/REVIEW.md` w repozytorium.

## Co nie wyszło lub odbiega od założeń

- **Modele.** Założenie mówiło o kontroli na najmocniejszym dostępnym modelu. Limity użycia wyczerpały się 16 i 19 grudnia 2026 r., więc kontrolowały kolejno Claude Fable 5.2, Opus 5.5 i (od 23 grudnia, decyzją użytkownika) Sonnet 5.6. Piszącym był Opus 5.5. Kontrola spójności, porównanie ze skanami, ponowne rozstrzyganie i oba audyty to Sonnet 5.6.
- **Pierwszy audyt niezaliczony** (3/150): jedna błędna odpowiedź (klucz sprzeczny z obecnym prawem), jedno mylące zdanie, jeden niesłuszny status. Szukając podobnych przypadków, znaleziono 19 pytań, w których po zmianie prawa żadna opcja nie jest już poprawna (`obsolete`); wcześniejsza kontrola za słabo sprawdzała aktualność klucza na dziś.
- **Audyt to próba, nie dowód.** Wynik 0 błędów na 150 pytań oznacza, że odsetek błędów w całej bazie jest z 95-procentową pewnością niższy niż ok. 2%, a nie że błędów nie ma. Audytorem było AI, nie prawnik.
- **Błąd w skrypcie scalającym:** w q_000734 klucz KNF był przypisany do niewłaściwej opcji; poprawiono skrypt i dane.
- **`needs_review`:** 89 pytań pozostaje do ostrożnego traktowania; część to wyjaśnienia, które nie przeszły kontroli w dwóch rundach i zostały poprawione później (zgodnie z zasadą zachowują ten status). Lista: `docs/REVIEW.md`.
- **Pytania bez klucza KNF (sesje od 2025 r.)** mają odpowiedzi ustalone z przepisów i źródeł, a nie oficjalne.
- **Prawo się zmienia.** Aplikacja działa offline i nie aktualizuje treści sama.
- **Test końcowy** wykrył, że niedokończony egzamin zapisywał pytania bez odpowiedzi jako błędne; poprawiono przed wydaniem i dodano test.

