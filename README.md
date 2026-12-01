# BudzikReinmar (Budzik)

Nowoczesna aplikacja budzika na system Android napisana w **Kotlin** i **Jetpack Compose** (Material Design 3), łącząca niezawodne alarmy cykliczne, inteligentne wybudzanie w płytkiej fazie snu (**Pora snu**), **Minutnik**, **Stoper** oraz **Historię budzeń**.

## Funkcjonalności

### Alarm
- Tworzenie, edycja, szybkie włączanie/wyłączanie oraz usuwanie alarmów.
- Obsługa alarmów jednorazowych oraz powtarzających się w wybrane dni tygodnia (`Pn–Nd`, szybkie presety: *Dni robocze*, *Weekendy*, *Codziennie*).
- Wybór dźwięku alarmu z zasobów systemu (`RingtoneManager`) z podglądem na żywo oraz wbudowany, łagodny generator melodii **„Łagodny świt”** (AudioTrack PCM).
- Konfigurowalne wibracje, długość drzemki (5–20 min) oraz łagodne narastanie głośności.
- Niezawodne harmonogramowanie poprzez `AlarmManager.setAlarmClock`, automatyczne przywracanie po restarcie urządzenia (`BootReceiver`) oraz pełnoekranowy ekran wybudzania działający nad ekranem blokady.

### Minutnik
- Czytelny licznik `godziny : minuty : sekundy` z wprowadzaniem na klawiaturze numerycznej (`1–9`, `00`, `0`, kasowanie).
- Szybkie presety: `1 min`, `5 min`, `10 min`, `15 min`.
- Odliczanie w tle podczas przełączania zakładek, możliwość dodania `+1 min`, pauzy, wznowienia, resetu oraz sygnał dźwiękowy z wibracjami po zakończeniu.

### Stoper
- Pomiar czasu z dokładnością do setnych sekundy (`MM:SS.cc`) oparty o zegar monotoniczny (`SystemClock.elapsedRealtime`).
- Obsługa stanu start/pauza/wznów, resetowania oraz rejestrowania okrążeń (**Okrążenie**) z międzyczasami i wyróżnieniem najszybszego oraz najwolniejszego okrążenia.

### Pora snu (inteligentne budzenie)
- Monitorowanie ruchu w trakcie snu za pomocą akcelerometru telefonu (`Sensor.TYPE_ACCELEROMETER`) w konfigurowalnym oknie przed alarmem (`15`, `20`, `30`, `45 min`).
- Klasyfikacja fazy snu (*Głęboki sen*, *Płytki sen*, *Wybudzanie*) z wyborem czułości (`Niska`, `Średnia`, `Wysoka`) i wykresem aktywności sensora na żywo.
- Automatyczne wybudzenie w optymalnym momencie płytkiego snu oraz gwarancja wybudzenia o dokładnej godzinie docelowej.

### Historia
- Lokalny dziennik wybudzeń z podsumowaniem liczby alarmów, wybudzeń w płytkiej fazie snu oraz średniego czasu wcześniejszego wybudzenia.

## Architektura i stos technologiczny

- **Język i UI:** Kotlin, Jetpack Compose, Material Design 3, Navigation Compose, lokalne fonty (`Outfit`, `Plus Jakarta Sans`), tryb ciemny i jasny (DataStore).
- **Wzorzec:** MVVM + Clean Architecture (rozdzielenie warstw `domain`, `data`, `system`, `ui` oraz lekkie wstrzykiwanie zależności przez `AppContainer`).
- **Trwałość danych:** Room (SQLite + KSP) oraz Jetpack DataStore.
- **Usługi systemowe Androida:** `AlarmManager`, `ForegroundService` (`mediaPlayback` i `specialUse`), `BroadcastReceiver`, `SensorManager`, `MediaPlayer`, `AudioTrack`, `VibratorManager`.

## Wymagania i budowanie

- **minSdk:** 24 (Android 7.0)
- **targetSdk / compileSdk:** 36
- **Java:** 11

### Budowanie projektu

```bash
gradle :app:assembleDebug
```

### Uruchomienie testów jednostkowych

```bash
gradle :app:testDebugUnitTest
```

## Uprawnienia Androida

Aplikacja korzysta z minimalnego zestawu uprawnień niezbędnych do niezawodnego działania budzika:
- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` – dokładne planowanie alarmów.
- `POST_NOTIFICATIONS` / `USE_FULL_SCREEN_INTENT` – wyświetlanie ekranu budzika i powiadomień usług.
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_SPECIAL_USE` – odtwarzanie dźwięku budzika oraz monitorowanie akcelerometru w oknie „Pory snu”.
- `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED` – wybudzanie ekranu, wibracje i przywracanie alarmów po restarcie telefonu.

## Licencja

Projekt jest udostępniany na licencji **MIT** – szczegóły w pliku [LICENSE](LICENSE).
