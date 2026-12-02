# Testy

Testy uruchamiają się lokalnie i na CI bez emulatora: testy UI Compose działają na Robolectric, API testowane jest przez MockWebServer, a Room w trybie in-memory.

```bash
./gradlew testDebugUnitTest
```

## Wynik ostatniego uruchomienia

Data: 2026-12-02, `./gradlew assembleDebug testDebugUnitTest lint`: **215 testów, 0 niepowodzeń**, lint bez błędów.

| Warstwa | Klasy testowe | Testy |
| --- | --- | --- |
| Warstwa danych (repozytoria, API, Room, DataStore) | 9 | 60 |
| Domena (use case'y) | 7 | 35 |
| Warstwa UI (ViewModele i ekrany Compose) | 21 | 120 |
| **Razem** | **37** | **215** |

## Rodzaje testów

- **Jednostkowe**: use case'y (walidacja, statystyki, sortowanie po odległości), mapowanie błędów, formatowanie.
- **ViewModele**: stany Loading / Success / Error, zdarzenia, Turbine i `kotlinx-coroutines-test`.
- **Repozytoria i API**: MockWebServer z przykładowymi odpowiedziami z `docs/api-samples`, w tym brak sieci, kody 4xx/5xx i cache offline; Room in-memory dla DAO; DataStore dla ustawień.
- **UI Compose (Robolectric)**: ekrany w poszczególnych stanach oraz pełne przepływy na prawdziwych ViewModelach (`*FlowTest`): CRUD wycieczki, walidacja planera, przełączanie motywu.

## Lista klas testowych

### Warstwa danych (repozytoria, API, Room, DataStore)

| Klasa | Testy |
| --- | --- |
| `data.common.ErrorMappingTest` | 5 |
| `data.local.AppDatabaseTest` | 3 |
| `data.local.DataStoreSettingsRepositoryTest` | 5 |
| `data.remote.RemoteErrorMappingTest` | 5 |
| `data.repository.OpenMeteoWeatherRepositoryTest` | 8 |
| `data.repository.OrsGeocodingRepositoryTest` | 8 |
| `data.repository.OrsRouteRepositoryTest` | 10 |
| `data.repository.RoomRepositoriesTest` | 6 |
| `data.repository.RoomTripRepositoryTest` | 10 |

### Domena (use case'y)

| Klasa | Testy |
| --- | --- |
| `domain.model.GeoPointTest` | 3 |
| `domain.usecase.ComputeStatisticsUseCaseTest` | 10 |
| `domain.usecase.GetPlacesSortedByDistanceUseCaseTest` | 3 |
| `domain.usecase.SavePlaceUseCaseTest` | 4 |
| `domain.usecase.ValidatePlaceInputUseCaseTest` | 5 |
| `domain.usecase.ValidateTripInputUseCaseTest` | 5 |
| `domain.usecase.VisitUseCasesTest` | 5 |

### Warstwa UI (ViewModele i ekrany Compose)

| Klasa | Testy |
| --- | --- |
| `ui.components.DistanceFormatTest` | 2 |
| `ui.components.AppLocaleTest` | 2 |
| `ui.lock.LockViewModelTest` | 6 |
| `ui.map.MapViewModelTest` | 6 |
| `ui.placedetail.PlaceDetailScreenTest` | 3 |
| `ui.placedetail.PlaceDetailViewModelTest` | 8 |
| `ui.placeedit.PlaceEditScreenTest` | 3 |
| `ui.placeedit.PlaceEditViewModelTest` | 9 |
| `ui.places.PlacesScreenTest` | 5 |
| `ui.places.PlacesViewModelTest` | 9 |
| `ui.planner.DurationFormatTest` | 5 |
| `ui.planner.PlannerFlowTest` | 4 |
| `ui.planner.PlannerScreenTest` | 8 |
| `ui.planner.PlannerViewModelTest` | 13 |
| `ui.settings.SettingsFlowTest` | 2 |
| `ui.settings.SettingsScreenTest` | 4 |
| `ui.settings.SettingsViewModelTest` | 6 |
| `ui.stats.StatsScreenTest` | 5 |
| `ui.stats.StatsViewModelTest` | 3 |
| `ui.trips.TripsFlowTest` | 7 |
| `ui.trips.TripsViewModelTest` | 10 |

## Czego testy nie obejmują

Mapa Google, wyznaczanie trasy na prawdziwym API, `BiometricPrompt` i przeciąganie przystanków wymagają urządzenia lub emulatora i są sprawdzane ręcznie.
