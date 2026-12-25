# Duka Support Singida

Android app ya duka inayowawezesha customers kuingia, kuanza conversation,
kuona bidhaa na stock, na kurekodi mauzo.

## Features

- Customer registration, login, password recovery, and persistent sessions
- Chat history stored in SQLite
- Product, price, and stock management
- Sales records with customer name, date, and total
- Automatic replies based on product inventory
- Swahili and English language options

## Technology

- Kotlin
- Jetpack Compose
- SQLite (`SQLiteOpenHelper`)
- Android Gradle Plugin

## Build

```powershell
.\gradlew.bat :app:assembleDebug
```

APK ya debug hutengenezwa kwenye:

`app/build/outputs/apk/debug/app-debug.apk`

## Documentation

- [Feature overview](docs/FEATURES.md)
- [SQLite database design](docs/DATABASE.md)
- [Contribution guide](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)

## Validation

Before submitting changes, run:

```powershell
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```
