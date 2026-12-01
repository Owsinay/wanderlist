# Baza danych

Aplikacja używa dwóch baz Room oraz DataStore.

- `AppDatabase` (schemat w `app/schemas`): dane użytkownika.
- `ApiCacheDatabase`: cache odpowiedzi API (można ją bezpiecznie wyczyścić).
- DataStore Preferences: ustawienia.

## Diagram ERD (`AppDatabase`)

```mermaid
erDiagram
    CATEGORIES ||--o{ PLACES : "categoryId (SET NULL)"
    PLACES ||--o{ VISITS : "placeId (CASCADE)"
    TRIPS ||--o{ TRIP_PLACES : "tripId (CASCADE)"
    PLACES ||--o{ TRIP_PLACES : "placeId (CASCADE)"

    CATEGORIES {
        long id PK
        string name
        string iconKey
        long color
    }
    PLACES {
        long id PK
        string name
        double latitude
        double longitude
        string address
        long categoryId FK
        string status "WANT_TO_VISIT | VISITED"
        string priority "LOW | MEDIUM | HIGH"
        string note
        instant createdAt
    }
    VISITS {
        long id PK
        long placeId FK
        date date
        int rating "1-5"
        string memo
        string photoUri
    }
    TRIPS {
        long id PK
        string name
        date date
        string transportMode "DRIVING | WALKING | CYCLING"
    }
    TRIP_PLACES {
        long tripId PK,FK
        long placeId PK,FK
        int orderIndex
    }
```

## Zasady usuwania

| Usuwany rekord | Skutek |
| --- | --- |
| Kategoria | `categoryId` w miejscach ustawiany na `NULL` |
| Miejsce | usuwane są jego odwiedziny i wpisy w `trip_places` |
| Wycieczka | usuwane są jej wpisy w `trip_places`; miejsca zostają |

`trip_places` to relacja wiele-do-wielu z kolejnością zwiedzania (`orderIndex`). Zmiana kolejności w planerze zapisuje nową listę przez `TripRepository.setTripPlaces`.

## Cache API (`ApiCacheDatabase`)

```mermaid
erDiagram
    CACHED_ROUTES {
        string key PK "tryb + punkty zaokrąglone do 5 miejsc"
        string geometry "lat,lon;lat,lon;..."
        double distanceMeters
        double durationSeconds
        long savedAtMillis
    }
    CACHED_WEATHER {
        string key PK "lat,lon zaokrąglone do 2 miejsc"
        double temperatureCelsius
        double windSpeedKmh
        int weatherCode
        long fetchedAtMillis
    }
```

Tabele nie mają relacji z `AppDatabase`. Klucz trasy zawiera tryb transportu i punkty, więc ta sama trasa trafia w ten sam wpis. Pogoda jest świeża przez 1 godzinę.

## Ustawienia (DataStore)

| Klucz | Wartości |
| --- | --- |
| `theme_mode` | `SYSTEM`, `LIGHT`, `DARK` |
| `distance_unit` | `KILOMETERS`, `MILES` |
| `default_transport_mode` | `DRIVING`, `WALKING`, `CYCLING` |
| `biometric_lock_enabled` | `true` / `false` |

Przechowywane wartości nie są wrażliwe (preferencje wyglądu i jednostek), dlatego nie są szyfrowane. Klucze API nie trafiają do bazy ani do repozytorium: są w `local.properties` i trafiają do `BuildConfig` w czasie budowania.
