# Raport etapu 4 — scalanie i działy

- Pytań przed scaleniem (60 plików × 100): **6000**
- Pytań po scaleniu (unikalnych): **2123**
- Scalenia na poziomie literówek KNF (spacje, interpunkcja, drobne literówki): 14
- Pary podobne, ale pozostawione osobno (inna liczba, słowo, „nie” itp.): 72
- Pytania bez mieszania odpowiedzi (`shuffleOptions: false`): 168
- Pytania bez klucza KNF (występują tylko w sesjach 2025+): 908
- Liczba wystąpień na pytanie: {'1': 3, '2': 1656, '4': 243, '5': 1, '6': 107, '8': 59, '10': 35, '12': 12, '14': 6, '16': 1}

Uwaga: zestawy I i II tej samej sesji zawierają w praktyce te same pytania w innej kolejności, dlatego większość pytań ma 2 wystąpienia.

## Liczba pytań na dział

| Dział | Nazwa | Pytań | w tym bez klucza KNF | Wystąpień |
|---|---|---|---|---|
| I.1 | podstawowe wiadomości z historii ubezpieczeń gospodarczych | 32 | 2 | 150 |
| I.2 | cechy rozwoju współczesnych ubezpieczeń gospodarczych | 1 | 0 | 8 |
| I.3 | gospodarcze i społeczne znaczenie ubezpieczeń | 0 | 0 | 0 |
| I.4 | funkcje i zasady ubezpieczeń | 3 | 1 | 10 |
| I.5 | wybrane zagadnienia z prawa cywilnego i gospodarczego | 125 | 53 | 324 |
| I.6 | źródła i zasady prawa ubezpieczeniowego | 153 | 70 | 438 |
| I.7 | podstawy prawne działalności brokerskiej | 110 | 51 | 296 |
| I.8 | podstawy prawne działalności agencyjnej w zakresie ubezpieczeń | 23 | 13 | 48 |
| I.9 | umowa ubezpieczenia i stosunek ubezpieczenia | 227 | 114 | 546 |
| I.10 | polski i jednolity europejski rynek ubezpieczeniowy i reasekuracyjny | 317 | 126 | 798 |
| I.11 | rola i znaczenie reasekuracji i koasekuracji w podziale ryzyka | 11 | 4 | 36 |
| I.12 | kryteria wyboru i oceny zakładu ubezpieczeń i zakładu reasekuracji | 49 | 12 | 180 |
| I.13 | etyka zawodowa brokera | 1 | 1 | 2 |
| I.14 | opodatkowanie działalności brokerskiej podatkiem od towarów i usług | 0 | 0 | 0 |
| I.15 | czytanie i analiza bilansu oraz ogólnego rachunku zysków i strat | 0 | 0 | 0 |
| II.1 | podstawowe pojęcia związane z obsługą ubezpieczeń gospodarczych - definicje stosowane w ogólnych warunkach ubezpieczeń | 142 | 74 | 434 |
| II.2 | procedury zarządzania ryzykiem | 57 | 28 | 172 |
| II.3 | umowa brokerska i odpowiedzialność brokera | 1 | 0 | 2 |
| II.4 | inne umowy związane z działalnością brokerską - umowa o współpracy z zakładem ubezpieczeń, umowa o wysokości prowizji i inne | 0 | 0 | 0 |
| II.5 | ubezpieczenia nietypowe | 3 | 1 | 6 |
| II.6 | znajomość podstawowych produktów ubezpieczeniowych funkcjonujących na polskim rynku | 868 | 358 | 2550 |
| II.7 | podstawowe dokumenty związane z działalnością brokerską - oferta brokerska, slip brokerski, nota prowizoryczna, dokument ubezpieczenia oraz rozliczenie się ze składek i z prowizji | 0 | 0 | 0 |

## Rozbieżności w kluczach (porównanie po treści odpowiedzi)

Pytań z kluczem w ≥2 wystąpieniach: 1212 (w tym z ≥2 różnych sesji: 410).
**Brak rozbieżności**: we wszystkich wystąpieniach tego samego pytania klucz KNF wskazuje tę samą treść odpowiedzi (w 95 pytaniach różni się tylko litera, bo zmieniła się kolejność odpowiedzi).

## Scalenia na poziomie literówek

- „Właściwe rozporządzenie Ministra Rozwoju i Finansów w sprawie ubezpieczenia prze…” ⇔ „Właściwe rozporządzenie Ministra Rozwoju i Finansów w sprawie ubezpieczenia prze…”
- „Zakład ubezpieczeń może tworzyć w ciężar kosztów fundusz prewencyjny w wysokości…” ⇔ „Zakład ubezpieczeń mogą tworzyć w ciężar kosztów fundusz prewencyjny w wysokości…”
- „Zgodnie z Kodeksem Morskim awarię wspólną stanowią:…” ⇔ „Zgodnie z Kodeksem Morskim awarię wspólną stanowi:…”
- „Wskaźnik rentowności działalności technicznej wg KNF to:…” ⇔ „Wskaźnik rentowności działalności technicznej wg KNF to:…”
- „Powstanie tekstu warunków polisy Lloydowskiej dla ubezpieczeń morskich (tzw. S.G…” ⇔ „Powstanie tekstu warunków polisy Lloydowskiej dla ubezpieczeń morskich (tzw. S.G…”
- „W ubezpieczeniu mienia od kradzieży można opcjonalnie pokryć straty wynikające:…” ⇔ „W ubezpieczeniu mienia od kradzieży można opcjonalnie pokryć starty wynikające:…”
- „Istnieją dwa podstawowe rodzaje faktoringu. Jednym z nich jest:…” ⇔ „Istnieją dwa podstawowe rodzaje faktoringu. Jednym z nich jest:…”
- „Doszło do szkody pożarowej w 10-letniej maszynie drukarskiej. Wartość odtworzeni…” ⇔ „Doszło do szkody pożarowej w 10-letniej maszynie drukarskiej. Wartość odtworzeni…”
- „W przypadku międzynarodowego przewozu lotniczego stosowanie przepisów Konwencji …” ⇔ „W przypadku międzynarodowego przewozu lotniczego stosowanie przepisów Konwencji …”
- „Ubezpieczenie należności eksportowych w formie polisy obrotowej oznacza, że:…” ⇔ „Ubezpieczenie należności eksportowych w fomie polisy obrotowej oznacza że:…”
- „Na koniec 2021 roku, wg. danych KNF, łączna liczzba zakładów ubezpieczeń na życi…” ⇔ „Na koniec 2021 roku, wg. danych KNF, łączna liczba zakładów ubezpieczeń na życie…”
- „Wyłączenie limitu odpowiedzialności w konwencji CMR zachodzi przy:…” ⇔ „Wyłączenie limitu odpowiedzialności w konwencj CMR zachodzi przy:…”
- „Ubezpieczenia obowiązkowe zwyczajowo są wprowadzane ze względu na ochronę intere…” ⇔ „Ubezpieczenia obowiązkowe zwyczajowo są wprowadzane ze względu na ochronę intere…”
- „Doszło do całkowitego zniszczenia maszyny drukarskiej objętej ubezpieczeniem mas…” ⇔ „Doszło do całkowitego zniszczenia maszyny drukarskiej objętej ubezpieczeniem mas…”
