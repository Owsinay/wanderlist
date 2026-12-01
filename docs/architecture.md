# Architektura

Jeden moduł `app`, pakiet bazowy `com.wanderlist`. Clean Architecture + MVVM: UI zależy od domeny, dane implementują interfejsy domeny, domena nie zna Androida ani bibliotek sieciowych.

## Warstwy

```mermaid
flowchart TB
    subgraph UI["ui (Jetpack Compose + ViewModel)"]
        Screens["Ekrany: map, places, placeedit, placedetail,<br/>trips, planner, stats, settings, lock"]
        VM["ViewModel: StateFlow&lt;UiState&gt;"]
        Screens --> VM
    end
    subgraph Domain["domain"]
        UC["usecase"]
        Model["model: Place, Visit, Trip, Route, Weather, AppError..."]
        Repo["repository (interfejsy = kontrakt)"]
        UC --> Repo
        UC --> Model
    end
    subgraph Data["data"]
        Impl["repository (implementacje)"]
        Local["local: Room, DataStore"]
        Remote["remote: Retrofit + OkHttp"]
        Impl --> Local
        Impl --> Remote
    end
    VM --> UC
    VM --> Repo
    Impl -. implementuje .-> Repo
    Remote --> ORS[(OpenRouteService)]
    Remote --> OM[(Open-Meteo)]
```

Zależności wskazują do środka: `ui → domain ← data`. Wstrzykiwanie (Hilt, pakiet `di`) łączy interfejsy z implementacjami.

## Struktura pakietów

| Pakiet | Zawartość |
| --- | --- |
| `data/local` | Room (`AppDatabase`, `entity`, `dao`), DataStore (`settings`), osobna baza cache API (`cache`) |
| `data/remote` | Retrofit (`api`), DTO, interceptor z kluczem, mapowanie błędów HTTP na `AppError` |
| `data/repository` | Implementacje interfejsów z `domain/repository` |
| `domain/model` | Modele domenowe i `AppError` |
| `domain/repository` | Interfejsy: `PlaceRepository`, `VisitRepository`, `CategoryRepository`, `TripRepository`, `RouteRepository`, `GeocodingRepository`, `WeatherRepository`, `SettingsRepository`, `LocationProvider` |
| `domain/usecase` | Logika: walidacja formularzy, sortowanie po odległości (haversine), statystyki |
| `ui/*` | Ekrany i ViewModele, `components` (wspólne), `navigation`, `theme` |
| `di` | Moduły Hilt |

## Przepływ danych (przykład: planer trasy)

```mermaid
sequenceDiagram
    participant S as PlannerScreen
    participant VM as PlannerViewModel
    participant TR as TripRepository (Room)
    participant RR as RouteRepository
    participant C as Cache tras (Room)
    participant ORS as OpenRouteService
    S->>VM: addStop(placeId)
    VM->>TR: setTripPlaces(tripId, kolejność)
    TR-->>VM: Flow<TripDetails>
    VM->>RR: getRoute(punkty, tryb)
    RR->>ORS: POST directions
    alt sukces
        ORS-->>RR: geometria, dystans, czas
        RR->>C: zapis ostatniej trasy
        RR-->>VM: Result.success(Route)
    else brak sieci
        RR->>C: odczyt ostatniej trasy
        RR-->>VM: Route(isFromCache = true)
    end
    VM-->>S: StateFlow<PlannerUiState>
```

## Obsługa błędów

Repozytoria zwracają `Result<T>` lub `Flow`, a wyjątki są mapowane na `AppError` (`Network`, `Database`, `Validation`, `Permission`, `NotFound`, `Unknown`). ViewModel pokazuje je w Snackbarze z polskim komunikatem (`AppError.messageRes()`).

| Sytuacja | `AppError` |
| --- | --- |
| Brak internetu, timeout, HTTP 429 i 5xx | `Network` |
| HTTP 400/404 przy trasie (brak trasy dla punktów) | `NotFound` |
| HTTP 401/403 (zły klucz) | `Unknown` |
| Błąd Room | `Database` |
| Niepoprawny formularz | `Validation(field)` |

## Stan ekranu

Każdy ekran ma `StateFlow<UiState>` (`Loading` / `Success` / `Error`, a w ekranach z listami także stan pusty). Stan żyje w ViewModelu, więc przeżywa obrót ekranu. Operacje I/O działają w korutynach poza wątkiem głównym.

## Testowalność

Ekrany są podzielone na część z ViewModelem (`XxxScreen`) i część czystą (`XxxContent`), którą można wyrenderować w teście z dowolnym stanem. Mapa Google nie działa w Robolectric, więc ekrany z mapą dostają ją jako parametr-slot (`routeMap`, `locationPicker`). Repozytoria w testach to implementacje w pamięci (`data/fake`, `src/test`).

## Offline

- Trasy: ostatnia trasa dla danych punktów jest zapisywana i pokazywana z oznaczeniem `isFromCache`, gdy brak sieci.
- Pogoda: wpis jest świeży przez 1 godzinę; przy błędzie sieci zwracana jest ostatnia znana wartość.
- Miejsca, odwiedziny i wycieczki są lokalne (Room) i działają bez internetu.
