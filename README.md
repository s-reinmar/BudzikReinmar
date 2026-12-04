# BudzikReinmar (Budzik)

Nowoczesna aplikacja budzika na system Android napisana w **Kotlin** i **Jetpack Compose** (Material Design 3), łącząca niezawodne alarmy cykliczne, inteligentne wybudzanie w płytkiej fazie snu (**Pora snu**), **Misje wybudzające**, polski **Budzik głosowy TTS**, tryb nocny **Standby / AMOLED**, **Minutnik**, **Stoper** oraz **Historię budzeń**.

## Zrzuty ekranu

| Ekran główny (Alarmy) | Misja matematyczna | Pora snu (Akcelerometr) | Zegar nocny (AMOLED) |
| :---: | :---: | :---: | :---: |
| ![Ekran alarmów](src/assets/images/screen_alarms_list_1796386271842.jpg) | ![Misja matematyczna](src/assets/images/screen_math_mission_1796386273413.jpg) | ![Pora snu](src/assets/images/screen_smart_wake_1796386273896.jpg) | ![Zegar nocny AMOLED](src/assets/images/screen_night_clock_1796386274755.jpg) |

## FEATURES

- **Alarmy cykliczne i komfortowe budzenie:**
  - Harmonogramowanie alarmów jednorazowych oraz powtarzanych (`Pn–Nd`, presety *Dni robocze*, *Weekendy*, *Codziennie*) poprzez `AlarmManager.setAlarmClock` z przywracaniem po restarcie telefonu.
  - Wybór dzwonka z systemowego selektora (`RingtoneManager.ACTION_RINGTONE_PICKER` typu `TYPE_ALARM`) wraz z krótkim odsłuchem i wbudowaną melodią *„Łagodny świt”*.
  - Stopniowe narastanie głośności (**Fade-in**: `Wyłączone`, `15 s`, `30 s`, `60 s`) od 10% do 100% oraz wibracje niezależne od wybranego wariantu dźwiękowego.
  - Konfigurowalny czas drzemki (`5`, `10`, `15 min`) oraz limit drzemek (`Bez limitu` lub `Maks. 1–5`).
  - Pełnoekranowe okno budzenia nad ekranem blokady z suwakiem wyłączenia (*Przesuń, aby wyłączyć*).
- **Misje wybudzające (opcjonalne dla każdego alarmu):**
  - *Zadanie matematyczne* (3 poziomy trudności: Łatwy, Średni, Trudny) z automatyczną 10-sekundową pauzą dźwięku podczas wpisywania wyniku.
  - *Potrząśnij telefonem* wykorzystujące akcelerometr (`Sensor.TYPE_ACCELEROMETER`) z paskiem postępu na żywo.
- **Budzik głosowy po polsku (TTS) i tryb mieszany:**
  - Trzy warianty budzenia w Ustawieniach: *Klasyczny (dźwięk)*, *Mówiący godzinę (PL)* oraz *Dźwięk + Głos (PL)* (5 s dzwonka, następnie wyciszenie tła — *audio ducking* — i komunikat powtarzany co 15 s).
  - Personalizacja komunikatu (powitanie *Dzień dobry* / *Dobry wieczór*, odczyt etykiety alarmu), suwak prędkości mowy (`0.75x – 1.25x`) oraz przycisk **Przetestuj głos**.
- **Zegar nocny (Standby / AMOLED):**
  - Pełnoekranowy widok bez pasków systemowych na czystym czarnym tle `#000000`.
  - Delikatne przesuwanie zegara o kilka pikseli co 2 minuty (ochrona OLED przed wypalaniem).
  - Regulacja jasności wyłącznie dla tego widoku gestem przesunięcia góra/dół oraz zamykanie podwójnym stuknięciem.
- **Pora snu (inteligentne wybudzanie):** wykrywanie płytkiego snu akcelerometrem w wybranym oknie (`15–45 min`) z wykresem aktywności sensora na żywo.
- **Minutnik, Stoper i Historia budzeń:** działanie minutnika w tle z banerem i powiadomieniem, stoper z międzyczasami okrążeń oraz dziennik statystyk wybudzeń.

Szczegółowy przewodnik po wszystkich ekranach i funkcjach znajduje się w pliku **[feature.md](feature.md)**.

## Architektura i stos technologiczny

- **Język i UI:** Kotlin, Jetpack Compose, Material Design 3, Navigation Compose, lokalne fonty (`Outfit`, `Plus Jakarta Sans`), tryb ciemny i jasny.
- **Architektura:** MVVM + podział warstw (`domain`, `data`, `system`, `ui`) z lekkim kontenerem zależności (`AppContainer`).
- **Dane i usługi systemowe:** Room (SQLite + KSP), Jetpack DataStore, `AlarmManager`, `ForegroundService`, `BroadcastReceiver`, `SensorManager`, `TextToSpeech` (`pl-PL`), `MediaPlayer`, `AudioTrack`, `VibratorManager`.

## Wymagania i budowanie

- **minSdk:** 24 (Android 7.0)
- **targetSdk / compileSdk:** 36
- **Java:** 11

```bash
# Zbudowanie wersji debug
gradle :app:assembleDebug

# Uruchomienie testów jednostkowych i Robolectric
gradle :app:testDebugUnitTest
```

## Licencja

Projekt jest udostępniany na licencji **GNU GPLv3** (`GPL-3.0-or-later`) – szczegóły w pliku [LICENSE](LICENSE).
