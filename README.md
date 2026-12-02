# Wanderlist

Aplikacja na Androida do prowadzenia listy miejsc do odwiedzenia. Pozwala oznaczać miejsca jako odwiedzone (z datą, oceną, notatką i zdjęciem), oglądać je na mapie, planować trasy wycieczek oraz sprawdzać statystyki.

Projekt zaliczeniowy (MERITO, programowanie Android).

## Funkcje

- **Miejsca**: lista z wyszukiwaniem, filtrami (status, kategoria) i sortowaniem po odległości; dodawanie i edycja z walidacją, wyszukiwarka adresów, usuwanie z cofnięciem.
- **Mapa**: pinezki w dwóch kolorach (do odwiedzenia / odwiedzone), grupowanie pinezek, moja lokalizacja, dodawanie miejsca długim przytrzymaniem.
- **Szczegóły miejsca**: pogoda, oznaczenie jako odwiedzone (data, ocena 1–5, notatka, zdjęcie), nawigacja przez Google Maps.
- **Wycieczki i planer trasy**: wybór miejsc, zmiana kolejności przeciąganiem, trasa na mapie z dystansem i czasem, tryb samochód / pieszo / rower, ostatnia trasa dostępna offline.
- **Statystyki**: liczba odwiedzonych miejsc, procent realizacji listy, kategorie, ostatnie odwiedziny.
- **Ustawienia**: motyw (systemowy / jasny / ciemny), jednostki km / mi, domyślny tryb trasy, blokada biometryczna aplikacji.

## Zrzuty ekranu

| Mapa | Lista miejsc | Szczegóły miejsca | Edycja miejsca | Walidacja |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01-mapa.png" width="180" alt="Mapa z pinezkami i klastrem"> | <img src="docs/screenshots/02-lista-miejsc.png" width="180" alt="Lista miejsc posortowana po odległości"> | <img src="docs/screenshots/03-szczegoly-miejsca.png" width="180" alt="Szczegóły miejsca z pogodą i odwiedzinami"> | <img src="docs/screenshots/04-edycja-miejsca.png" width="180" alt="Formularz edycji miejsca"> | <img src="docs/screenshots/05-walidacja.png" width="180" alt="Błąd walidacji pustej nazwy"> |

| Wycieczki | Planer trasy | Statystyki | Ustawienia | Ciemny motyw |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/06-trasy.png" width="180" alt="Lista wycieczek"> | <img src="docs/screenshots/07-planer-trasy.png" width="180" alt="Planer z trasą, dystansem i czasem"> | <img src="docs/screenshots/08-statystyki.png" width="180" alt="Statystyki odwiedzin"> | <img src="docs/screenshots/09-ustawienia.png" width="180" alt="Ustawienia aplikacji"> | <img src="docs/screenshots/10-ciemny-motyw.png" width="180" alt="Lista miejsc w ciemnym motywie"> |

## Stos technologiczny

Kotlin, Jetpack Compose, Material 3, Hilt, Coroutines + Flow, Room, DataStore, Retrofit + OkHttp + Kotlinx Serialization, Maps Compose, BiometricPrompt. Zewnętrzne API: [OpenRouteService](https://openrouteservice.org/) (trasy, geokodowanie) i [Open-Meteo](https://open-meteo.com/) (pogoda, bez klucza). minSdk 26, compile/target SDK 36.

## Uruchomienie

### Wymagania

- Android Studio (najnowsza stabilna wersja) z Android SDK 36,
- JDK 17 lub nowszy (zawiera go Android Studio),
- emulator lub telefon z Androidem 8.0 (API 26) i nowszym.

### Klucze API

Aplikacja potrzebuje dwóch kluczy. Bez nich się uruchomi, ale mapa i trasy nie będą działać (zamiast mapy pojawi się komunikat o braku klucza).

1. Skopiuj `local.properties.example` jako `local.properties` w katalogu głównym (Android Studio zwykle tworzy ten plik sam i ustawia `sdk.dir`).
2. Uzupełnij klucze:

   ```properties
   MAPS_API_KEY=twoj_klucz_google_maps
   ORS_API_KEY=twoj_klucz_openrouteservice
   ```

| Klucz | Gdzie go zdobyć |
| --- | --- |
| `MAPS_API_KEY` | [Google Cloud Console](https://console.cloud.google.com/google/maps-apis): włącz „Maps SDK for Android” i utwórz klucz |
| `ORS_API_KEY` | [openrouteservice.org/dev/#/signup](https://openrouteservice.org/dev/#/signup): darmowe konto i token |

`local.properties` jest w `.gitignore`, klucze nie trafiają do repozytorium. Pogoda (Open-Meteo) nie wymaga klucza.

### Budowanie i start

```bash
./gradlew assembleDebug        # APK w app/build/outputs/apk/debug/
./gradlew installDebug         # instalacja na podłączonym urządzeniu / emulatorze
```

Albo otwórz projekt w Android Studio i uruchom konfigurację `app`.

## Testy

```bash
./gradlew testDebugUnitTest    # testy jednostkowe i UI (Robolectric), bez emulatora
./gradlew lint
```

Testy obejmują ViewModele, use case'y, repozytoria (Room in-memory, MockWebServer dla API), ustawienia (DataStore) i ekrany Compose. Szczegóły i wynik ostatniego uruchomienia: [docs/tests.md](docs/tests.md). Każdy PR przechodzi GitHub Actions (`assembleDebug` + `testDebugUnitTest`).

## Architektura

Clean Architecture + MVVM w jednym module: `ui → domain ← data`. Repozytoria zwracają `Result` lub `Flow`, a błędy są mapowane na `AppError` i pokazywane w Snackbarze po polsku.

```
com.wanderlist
├── data    (local: Room, DataStore, cache API; remote: Retrofit; repository)
├── domain  (model, interfejsy repozytoriów, use case'y)
├── ui      (ekrany Compose i ViewModele, nawigacja, motyw)
└── di      (moduły Hilt)
```

## Dokumentacja

| Dokument | Zawartość |
| --- | --- |
| [docs/requirements.md](docs/requirements.md) | cel, zakres, wymagania funkcjonalne i niefunkcjonalne |
| [docs/use-cases.md](docs/use-cases.md) | diagram przypadków użycia |
| [docs/architecture.md](docs/architecture.md) | warstwy, przepływ danych, obsługa błędów |
| [docs/database.md](docs/database.md) | diagram ERD, zasady usuwania, cache, ustawienia |
| [docs/api.md](docs/api.md) | użyte endpointy ORS i Open-Meteo, limity, przykłady |
| [docs/technologies.md](docs/technologies.md) | biblioteki i technologie z wersjami oraz zastosowaniem |
| [docs/tests.md](docs/tests.md) | lista testów i wynik uruchomienia |
| [docs/release.md](docs/release.md) | budowanie i podpisywanie APK, GitHub Release |

## Autorzy

Szymon Owsiany, Karolina Październik-Miliszewska.
