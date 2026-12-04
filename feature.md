# BudzikReinmar (Budzik) — Pełna instrukcja programu

Niniejszy dokument opisuje kompletne działanie wszystkich ekranów, ustawień oraz funkcji dostępnych w aplikacji **Budzik**.

---

## 1. Nawigacja i układ aplikacji

Aplikacja podzielona jest na cztery główne zakładki w dolnym pasku nawigacji (na tabletach i szerszych ekranach — w bocznym pasku `NavigationRail`):
1. **Alarm** — lista alarmów, podgląd najbliższego budzika oraz szybki dostęp do Zegara nocnego, zmiany motywu i Ustawień.
2. **Minutnik** — odliczanie czasu działające również w tle.
3. **Stoper** — precyzyjny pomiar czasu wraz z rejestrowaniem okrążeń.
4. **Pora snu** — monitorowanie płytkiej fazy snu za pomocą akcelerometru oraz dostęp do Zegara nocnego.

Dodatkowe ekrany otwierane z poziomu paska narzędzi:
- **Edytor alarmu** (`+` lub kliknięcie istniejącego alarmu)
- **Ustawienia** (ikona koła zębatego w zakładce *Alarm*)
- **Historia budzeń** (dostępna z ekranu *Ustawienia*)
- **Zegar nocny (Standby / AMOLED)** (ikona księżyca w górnym pasku zakładki *Alarm* lub przycisk w zakładce *Pora snu*)

---

## 2. Zakładka „Alarm”

### Ekran główny
- **Karta zegara i najbliższego alarmu:** pokazuje aktualną godzinę, datę oraz odliczanie do najbliższego włączonego alarmu (wraz z oknem *Pory snu*, jeśli jest aktywne).
- **Lista alarmów:** każdy wpis prezentuje godzinę, etykietę, aktywne dni tygodnia, przypisane odznaki (*Okno X min*, *Drzemka*, aktywna *Misja wybudzająca*), przełącznik włącz/wyłącz oraz przycisk usunięcia.
- **Przyciski w górnym pasku:**
  - **Ikona księżyca** — uruchamia pełnoekranowy tryb **Zegar nocny (Standby / AMOLED)**.
  - **Ikona motywu (słońce/księżyc)** — przełącza motyw ciemny (nocny) oraz jasny (dzienny).
  - **Ikona ustawień** — otwiera ekran *Ustawienia*.

### Tworzenie i edycja alarmu
Po dotknięciu przycisku `+` lub wybranego alarmu można skonfigurować:
1. **Godzina budzenia:** precyzyjny wybór godziny i minut.
2. **Etykieta:** opcjonalna nazwa alarmu (np. *Praca*, *Wyjazd na lotnisko*), wyświetlana na ekranie dzwonienia oraz opcjonalnie odczytywana przez lektora TTS.
3. **Powtarzanie:** wybór pojedynczych dni (`Pn–Nd`) lub szybkich zestawów (*Jednorazowo*, *Dni robocze*, *Weekendy*, *Codziennie*).
4. **Pora snu (inteligentne wybudzanie):**
   - Włącznik/wyłącznik analizy ruchu przed godziną alarmu.
   - Długość okna przed alarmem (`15`, `20`, `30`, `45 min`).
   - Czułość wykrywania ruchu (`Niska`, `Średnia`, `Wysoka`).
5. **Dźwięk i wibracje:**
   - **Dzwonek alarmu:** dotknięcie otwiera systemowy selektor dzwonków (`RingtoneManager` typu `TYPE_ALARM`), a przycisk **Odsłuchaj / Zatrzymaj** pozwala na szybki 5-sekundowy odsłuch wybranego dźwięku (lub wbudowanej melodii *„Łagodny świt”*).
   - **Wibracje podczas budzenia:** przełącznik działający niezależnie od wariantu dźwiękowego.
   - **Narastająca głośność (Fade-in):** wybór czasu płynnego podnoszenia głośności od 10% do 100% (`Wyłączone`, `15 s`, `30 s`, `60 s`).
   - **Czas drzemki:** wybór domyślnej długości drzemki dla alarmu (`5`, `10`, `15 min`).
6. **Misje wybudzające:**
   - *Brak* — standardowe wyłączenie przesunięciem suwaka.
   - *Zadanie matematyczne* — wybór poziomu trudności (Łatwy, Średni, Trudny).
   - *Potrząśnij telefonem* — wybór wymaganej liczby potrząśnięć (`5×`, `10×`, `15×`, `20×`).
7. **Przetestuj budzenie:** uruchamia bezpieczny podgląd ekranu dzwonienia z wybranym dźwiękiem, wibracjami oraz skonfigurowaną misją.

---

## 3. Ekran dzwonienia (Wybudzanie)

Ekran wybudzania uruchamia się automatycznie nawet nad ekranem blokady (za pośrednictwem *Full-Screen Intent* oraz usługi w tle z blokadą `WakeLock`):
- **Wizualizacja świtu:** delikatna animacja rozjaśniania w trakcie narastania głośności.
- **Drzemka:** przycisk `Drzemka (X min)` (z licznikiem np. `1/3`, jeśli ustawiono limit drzemek). Po osiągnięciu limitu przycisk zostaje zablokowany i pojawia się informacja o wyczerpaniu limitu.
- **Wyłączenie alarmu:**
  - Bez misji: wymaga przesunięcia suwaka **Przesuń, aby wyłączyć** do prawej krawędzi ekranu, co zapobiega przypadkowemu wyłączeniu przez sen.
  - Z misją: zamiast suwaka wyświetlana jest aktywna **Misja wybudzająca** (również z powiadomienia systemowego nie można wtedy ominąć zadania jednym kliknięciem).

---

## 4. Misje wybudzające

### Zadanie matematyczne
1. Wyświetla losowe działanie zgodne z wybranym poziomem:
   - **Łatwy:** proste dodawanie małych liczb (np. `7 + 8`).
   - **Średni:** dwucyfrowe dodawanie lub odejmowanie (np. `14 + 27`).
   - **Trudny:** mnożenie z dodawaniem (np. `8 × 7 + 13`).
2. Na ekranie widoczna jest wbudowana klawiatura numeryczna (`0–9`, `⌫`, `✓`).
3. **Automatyczna pauza dźwięku (10 s):** rozpoczęcie wpisywania odpowiedzi wycisza dźwięk i wibracje na 10 sekund z widocznym odliczaniem na ekranie, aby można było policzyć wynik w ciszy. Jeśli czas minie przed zatwierdzeniem poprawnej odpowiedzi, alarm ponownie wznawia dźwięk.
4. Alarm wyłącza się wyłącznie po zatwierdzeniu poprawnego wyniku.

### Potrząśnij telefonem
1. Wykorzystuje wbudowany akcelerometr (`Sensor.TYPE_ACCELEROMETER`) do wykrywania energicznych potrząśnięć urządzenia (z filtrowaniem spoczynkowej grawitacji i krótką przerwą między ruchami).
2. Ekran pokazuje bieżący licznik (np. `4 / 10 potrząśnięć`) oraz pasek postępu.
3. Po osiągnięciu wymaganej liczby potrząśnięć budzik automatycznie cichnie i zapisuje wybudzenie w historii.
4. Jeśli dane urządzenie nie posiada akcelerometru, ekran wyświetla komunikat i bezpieczny suwak awaryjnego wyłączenia.

---

## 5. Wariant budzika i polski głos (Ustawienia)

W ekranie **Ustawienia** w sekcji *Wariant budzika* można wybrać sposób odtwarzania alarmu:

1. **Klasyczny (dźwięk):** odtwarza wybrany dzwonek systemowy lub wbudowaną melodię *„Łagodny świt”* z uwzględnieniem czasu narastania głośności.
2. **Mówiący godzinę (PL):** używa syntezatora mowy (`TextToSpeech` dla języka `pl-PL`) i cyklicznie odczytuje godzinę po polsku nad delikatnym podkładem. W razie braku polskiego pakietu TTS automatycznie przełącza się na klasyczny dźwięk bez przerywania wibracji.
3. **Dźwięk + Głos (PL):** tryb mieszany — rozpoczyna od 5 sekund łagodnego dzwonka, a następnie automatycznie przycisza muzykę tła (*audio ducking*) i odczytuje komunikat głosowy co 15 sekund aż do wyłączenia budzika.

### Personalizacja komunikatu i kontrola głosu
- **Odczytuj etykietę alarmu:** dodaje nazwę alarmu do komunikatu (np. *„Jest godzina siódma trzydzieści. Czas wstać: Wyjazd na lotnisko.”*).
- **Powitanie zależne od pory dnia:** dodaje *„Dzień dobry”* (w godzinach 04:00–17:59) lub *„Dobry wieczór”* (w godzinach 18:00–03:59).
- **Prędkość mowy:** suwak w zakresie `0.75x – 1.25x` z krokiem `0.05x` oraz bieżącym podglądem treści komunikatu na ekranie.
- **Przetestuj głos:** natychmiast odczytuje przykładowy komunikat z aktualną godziną i bieżącymi ustawieniami prędkości oraz personalizacji.

### Pozostałe ustawienia domyślne
- Motyw (Ciemny / Jasny),
- Domyślne okno *Pory snu* (`15`, `20`, `30`, `45 min`) oraz czułość (`Niska`, `Średnia`, `Wysoka`),
- Domyślny czas drzemki (`5`, `10`, `15 min`) i limit drzemek (`Bez limitu` lub `Maks. 1–5`),
- Domyślny czas narastania głośności (`Wyłączone`, `15 s`, `30 s`, `60 s`) oraz domyślne wibracje,
- Status i szybkie przyznawanie uprawnień (Powiadomienia, Dokładne alarmy, Budzenie na ekranie blokady, Akcelerometr),
- Wejście do **Historii budzeń**.

---

## 6. Zegar nocny (Standby / AMOLED)

Tryb zaprojektowany specjalnie z myślą o nocnym odłożeniu telefonu na stoliku lub ładowarce:
- **Uruchamianie:** dotknij ikony księżyca w górnym pasku zakładki *Alarm* lub przycisku **Zegar nocny (Standby / AMOLED)** w zakładce *Pora snu*.
- **Pełny ekran `#000000`:** automatycznie ukrywa górny pasek statusu i dolne przyciski nawigacji oraz utrzymuje podtrzymanie ekranu (`FLAG_KEEP_SCREEN_ON`) na czystym czarnym tle oszczędzającym piksele AMOLED.
- **Informacje na ekranie:** przyciemniony zegar cyfrowy, data oraz godzina i etykieta najbliższego aktywnego alarmu.
- **Ochrona przed wypalaniem ekranu OLED:** pozycja zegara i informacji o alarmie płynnie przesuwa się o kilka pikseli co 2 minuty.
- **Sterowanie jasnością gestem:** przesunięcie palcem **w górę lub w dół** płynnie zmienia jasność wyłącznie wewnątrz widoku zegara nocnego (bez modyfikowania globalnej jasności systemu Android).
- **Zamykanie:** szybkie **podwójne stuknięcie** w ekran (lub systemowy gest wstecz) natychmiast zamyka tryb nocny i przywraca systemowe paski oraz poprzednią jasność okna.

---

## 7. Pora snu (inteligentne wybudzanie)

- Połóż telefon na materacu obok poduszki z podłączonym zasilaniem i włącz **Uruchom nocne czuwanie**.
- W wybranym oknie przed zaplanowaną godziną alarmu usługa w tle monitoruje ruch za pomocą akcelerometru i rozpoznaje fazy (*Głęboki sen*, *Płytki sen*, *Wybudzanie*).
- Wykrycie ruchu w fazie płytkiego snu uruchamia budzik w najlepszym momencie przed godziną docelową; w przypadku braku ruchu alarm zawsze zadzwoni dokładnie o ustawionej godzinie.
- Na ekranie widoczny jest podgląd na żywo indeksu ruchu, wykres fali sensora oraz kalibracja progu czułości.

---

## 8. Minutnik, Stoper i Historia

- **Minutnik:** wprowadzanie czasu z klawiatury numerycznej lub szybkie presety (`1`, `5`, `10`, `15 min`). Odliczanie działa w tle z aktualizowanym powiadomieniem, globalnym banerem na pozostałych zakładkach oraz akcjami *Pauza / Wznów*, *+1 min* i *Zatrzymaj*.
- **Stoper:** precyzyjny pomiar `MM:SS.cc` oparty na zegarze monotonicznym, lista zapisanych okrążeń wraz z międzyczasami oraz wyróżnieniem najszybszego i najwolniejszego okrążenia.
- **Historia budzeń:** zestawienie ogólnej liczby wybudzeń, liczby wybudzeń w płytkiej fazie snu, średniego wcześniejszego czasu wybudzenia oraz chronologiczna lista ostatnich alarmów z możliwością wyczyszczenia.
