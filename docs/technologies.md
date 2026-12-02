# Technologie i biblioteki

Wersje pochodzą z `gradle/libs.versions.toml` (jedno miejsce z wersjami dla całego projektu).

## Język i platforma

| Technologia | Wersja | Zastosowanie |
| --- | --- | --- |
| Kotlin | 2.2.10 | język aplikacji |
| Android Gradle Plugin | 8.13.1 | budowanie projektu |
| Android SDK | minSdk 26 (Android 8.0), compile/target 36 | docelowa platforma |
| KSP | 2.2.10-2.0.2 | generowanie kodu dla Hilt i Room |

## Interfejs użytkownika

| Biblioteka | Wersja | Zastosowanie w projekcie |
| --- | --- | --- |
| Jetpack Compose (BOM) | 2025.08.00 | deklaratywny interfejs wszystkich ekranów |
| Material 3 + ikony rozszerzone | z BOM | komponenty, motyw jasny/ciemny, dynamiczne kolory |
| Material 3 Window Size Class | z BOM | układ adaptacyjny (lista i szczegóły obok siebie na tablecie) |
| Navigation Compose | 2.9.3 | nawigacja między ekranami, dolny pasek |
| Activity Compose | 1.10.1 | punkt wejścia aplikacji w Compose |
| Lifecycle (runtime/viewmodel Compose) | 2.9.2 | `ViewModel`, `collectAsStateWithLifecycle` |
| Coil | 2.7.0 | wyświetlanie zdjęcia z odwiedzin |

## Architektura i wstrzykiwanie zależności

| Biblioteka | Wersja | Zastosowanie |
| --- | --- | --- |
| Hilt | 2.57.1 | wstrzykiwanie zależności (moduły w pakiecie `di`) |
| Hilt Navigation Compose | 1.2.0 | `hiltViewModel()` w ekranach |
| Kotlin Coroutines | 1.10.2 | asynchroniczność, I/O poza wątkiem głównym |
| Flow / StateFlow | w Coroutines | reaktywne dane z bazy i stan ekranów |

## Dane lokalne

| Biblioteka | Wersja | Zastosowanie |
| --- | --- | --- |
| Room | 2.7.2 | baza SQLite: miejsca, odwiedziny, kategorie, wycieczki; osobna baza cache API |
| DataStore Preferences | 1.1.7 | ustawienia (motyw, jednostki, tryb trasy, blokada) |

## Sieć

| Biblioteka | Wersja | Zastosowanie |
| --- | --- | --- |
| Retrofit | 2.11.0 | klient REST dla ORS i Open-Meteo |
| OkHttp + logging-interceptor | 4.12.0 | klient HTTP, timeouty, dodawanie klucza API, logi w wersji debug |
| Kotlinx Serialization | 1.9.0 | parsowanie JSON do DTO |

## Mapa, lokalizacja, bezpieczeństwo

| Biblioteka | Wersja | Zastosowanie |
| --- | --- | --- |
| Maps Compose (+ utils) | 6.4.1 | mapa Google w Compose, grupowanie pinezek, trasa jako polilinia |
| Play Services Location | 21.3.0 | bieżąca lokalizacja użytkownika |
| AndroidX Biometric | 1.1.0 | blokada aplikacji odciskiem palca / twarzą / PIN-em |

## Zewnętrzne usługi (API)

| Usługa | Zastosowanie | Klucz | Koszt |
| --- | --- | --- | --- |
| Google Maps SDK for Android | wyświetlanie mapy | `MAPS_API_KEY` | wymaga konta rozliczeniowego, zob. cennik Google |
| OpenRouteService (`api.heigit.org`) | wyznaczanie tras, wyszukiwanie adresów | `ORS_API_KEY` | darmowy plan z limitami dziennymi |
| Open-Meteo | prognoza pogody | brak | darmowe do użytku niekomercyjnego |

Klucze trzymane są w `local.properties` (poza repozytorium) i trafiają do `BuildConfig` w czasie budowania. Szczegóły endpointów: [api.md](api.md).

## Testy

| Biblioteka | Wersja | Zastosowanie |
| --- | --- | --- |
| JUnit 4 | 4.13.2 | framework testowy |
| MockK | 1.14.5 | atrapy zależności |
| Turbine | 1.2.1 | testowanie `Flow` |
| kotlinx-coroutines-test | 1.10.2 | testy korutyn |
| MockWebServer (OkHttp) | 4.12.0 | testy warstwy sieciowej bez internetu |
| Room testing | 2.7.2 | testy bazy in-memory |
| Robolectric | 4.15.1 | testy Compose na JVM, bez emulatora |
| Compose UI Test | z BOM | testy ekranów |
| Espresso, AndroidX Test, Hilt testing | 3.6.1 / 1.6.1 / 1.2.1 | testy instrumentalne (uruchamiane na urządzeniu) |

Wyniki: [tests.md](tests.md).

## Narzędzia

| Narzędzie | Zastosowanie |
| --- | --- |
| Android Studio | środowisko programistyczne |
| Git + GitHub | kontrola wersji, Pull Requesty |
| GitHub Actions | CI: `assembleDebug` i `testDebugUnitTest` dla każdego PR |
| R8 | minifikacja i zaciemnianie w wersji release |
| Mermaid | diagramy w dokumentacji |
