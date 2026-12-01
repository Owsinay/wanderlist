# Wydanie (podpisany APK)

Plik keystore i hasła nigdy nie trafiają do repozytorium (`*.jks`, `*.keystore` i `keystore.properties` są w `.gitignore`).

## 1. Wygeneruj keystore (jednorazowo)

W katalogu głównym projektu:

```bash
keytool -genkeypair -v -keystore wanderlist-release.jks -alias wanderlist \
  -keyalg RSA -keysize 2048 -validity 10000
```

Polecenie zapyta o hasło i dane właściciela. Zapamiętaj hasła i zrób kopię pliku `.jks` poza repozytorium: bez niego nie wydasz aktualizacji tej samej aplikacji.

Gdy `keytool` nie jest w `PATH`, użyj tego z Android Studio: `/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool` (macOS).

## 2. Skonfiguruj podpisywanie

Skopiuj `keystore.properties.example` jako `keystore.properties` i uzupełnij:

```properties
storeFile=wanderlist-release.jks
storePassword=...
keyAlias=wanderlist
keyPassword=...
```

## 3. Zbuduj APK

Klucze `MAPS_API_KEY` i `ORS_API_KEY` muszą być w `local.properties`, bo trafiają do APK w czasie budowania.

```bash
./gradlew assembleRelease
```

Wynik: `app/build/outputs/apk/release/app-release.apk`. Bez `keystore.properties` powstaje `app-release-unsigned.apk`, którego nie da się zainstalować.

Sprawdzenie podpisu:

```bash
$ANDROID_HOME/build-tools/<wersja>/apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
```

## 4. Publikacja na GitHubie

Na stronie repozytorium: **Releases → Draft a new release**, utwórz tag (np. `v0.1.0`), dołącz `app-release.apk` i opublikuj.

## Ważne

Wersja release ma włączone R8 (minifikacja). Przed oddaniem zainstaluj APK na urządzeniu i przejdź główne ścieżki (miejsca, mapa, trasa, ustawienia), bo błędy minifikacji ujawniają się dopiero w działającej aplikacji.
