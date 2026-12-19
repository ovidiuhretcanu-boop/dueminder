# Dueminder

An Android app for the household obligations that don't come every month: car insurance (RCA, CASCO), technical inspection (ITP), road vignette, service, seasonal tyre changes, boiler and gas checks, home insurance, property tax and anything else that repeats every few months or years.

- Group items by **asset**: each car, the house, the apartment.
- Each item repeats **every N days / weeks / months / years**, and for cars optionally **every N km**, whichever comes first.
- **Reminders**: a heads-up N days before, a "due today" alert, then repeated overdue reminders every N days until you mark it done.
- **Mark done** records the date, cost, odometer and notes, and schedules the next occurrence.
- **Sync and backup** to a hidden app folder in your own Google Drive. The app can't see any of your other Drive files.
- Works fully offline; Drive sync is optional.

## Build

Requirements: JDK 17+ and the Android SDK (Android Studio installs both).

```sh
./gradlew testDebugUnitTest   # unit tests
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew bundleRelease       # Play upload bundle (needs a signing config, see docs/SETUP.md)
```

Drive sync only works after the one-time Google Cloud setup in [docs/SETUP.md](docs/SETUP.md). Everything else works without it.

## Docs

- [docs/DESIGN.md](docs/DESIGN.md): data model, due-date rules, reminders and sync.
- [docs/SETUP.md](docs/SETUP.md): Google Cloud, Drive API and Google Play setup on your personal account.
