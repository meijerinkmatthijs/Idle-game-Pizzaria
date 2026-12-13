# Pizza & Döner Empire

A small idle/incremental game for **Android** and **iOS**, built with Kotlin and
Compose Multiplatform. One shared codebase, one shared UI, no account and no
backend.

> **Status:** playable single-player prototype. It is feature-complete enough to
> play through several branches. There is no automated test suite yet.

## What is in the game

The app has five tabs:

| Tab          | What it does                                                                 |
| ------------ | ---------------------------------------------------------------------------- |
| **Kitchen**  | Tap to cook dishes and buy kitchen stations that cook automatically.          |
| **Serve**    | Sell the dishes on the counter for money. This is the only source of income. |
| **Research** | Deposit money into projects that unlock stations or give permanent boosts.   |
| **Branch**   | Reset the current run in exchange for a permanent production multiplier.     |
| **Stats**    | A read-only overview of money, production, research and stations.            |

A normal run looks like this:

**cook dishes → serve them → earn money → buy stations → fund research → unlock
better stations → earn enough for a new branch → repeat with a multiplier.**

### A few rules worth knowing

- Only the **pizza oven** is unlocked at the start. Every other station must be
  researched first.
- Every **50 stations of the same type** doubles that type's output.
- **Waiters** have five levels. Each level auto-serves 20% of newly cooked
  dishes; level 5 serves everything.
- **Research resets when you open a branch**, so every run is a fresh climb.
  Lifetime money, total dishes sold and the branch multiplier are kept.
- **Offline earnings** are capped at 8 hours. The welcome-back dialog appears
  only after more than 60 seconds away and when something was actually earned.

## Tech stack

| Area          | Choice                                                                 |
| ------------- | ---------------------------------------------------------------------- |
| Language      | Kotlin 2.4.21                                                          |
| UI            | Compose Multiplatform 1.12.2, Material 3                               |
| Build         | Gradle 9.5.1, Android Gradle Plugin 9.1.1                              |
| Android       | minSdk 24, target/compileSdk 37                                        |
| iOS           | iOS 15+, static `Shared` framework                                     |
| Local storage | [`multiplatform-settings`](https://github.com/russhwolf/multiplatform-settings) |
| Dependencies  | Version catalog in `gradle/libs.versions.toml`                         |

There is no desktop or web target.

## Getting started

### Requirements

- **JDK 17 or newer** (JDK 21 recommended). Android Studio's bundled JDK works.
- **Android SDK** with `ANDROID_HOME` set, or Android Studio to manage it.
- **macOS with Xcode 16 or newer** to build the iOS app. iOS cannot be built on
  Windows or Linux.
- **Internet access on the first build**, so Gradle can download itself and the
  dependencies.

### Android

Open the project in Android Studio and run the `androidApp` configuration, or
build from the terminal:

```bash
./gradlew :androidApp:assembleDebug

# Optional: install on a running emulator or connected device
./gradlew :androidApp:installDebug
```

The debug APK is written to
`androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

If Gradle cannot find the Android SDK, open the project in Android Studio once
(it writes `local.properties`) or set `ANDROID_HOME` yourself. Never commit
`local.properties`; it contains a path that only exists on your machine.

### iOS

```bash
open iosApp/iosApp.xcodeproj
```

Select the `iosApp` scheme and an iPhone simulator, then press Run. A simulator
needs no signing.

To run on a real device:

1. Set your Apple Team ID in `iosApp/Configuration/Config.xcconfig` (or in
   Xcode under **Signing & Capabilities**).
2. Change `PRODUCT_BUNDLE_IDENTIFIER` to an identifier you own.

Xcode calls Gradle through the `:shared:embedAndSignAppleFrameworkForXcode` task.
The shared module also has an Android target, so the Android SDK must be
installed and findable even when building only for iOS.

## Project layout

```text
.
├── shared/src/commonMain/kotlin/com/example/idlegame/
│   ├── Game.kt           # all game rules, numbers and calculations
│   ├── save.kt           # save format, loading and offline earnings
│   ├── App.kt            # app shell, game loop, save loop, tabs, dialogs
│   ├── GamePage.kt       # shared scrollable page layout
│   ├── KitchenScreen.kt  # Kitchen tab
│   ├── ServeScreen.kt    # Serve tab
│   ├── ResearchScreen.kt # Research tab
│   ├── BranchScreen.kt   # Branch tab
│   └── StatsScreen.kt    # Stats tab
├── shared/src/iosMain/kotlin/com/example/idlegame/MainViewController.kt
├── androidApp/           # Android entry point (MainActivity)
├── iosApp/               # iOS entry point and Xcode project
└── gradle/libs.versions.toml
```

`shared/` contains the complete game. `androidApp/` and `iosApp/` are thin
platform wrappers around the shared `App()` composable.

> **Note:** the Kotlin files live in the folder `com/example/idlegame`, but they
> declare `package org.example.project`. In Kotlin the folder name and package
> name do not have to match; imports use the package name.

## How the code fits together

The app separates **game rules** from **screens**, which keeps the rules easy to
reason about and the UI easy to change.

1. **`Game.kt` is the model.** `GameState` is an immutable snapshot of the whole
   restaurant: money, dishes, stations, research and branch level. Functions
   such as `tap()`, `buyStation()`, `fundResearch()` and `tick()` return a *new*
   `GameState` instead of editing the old one. That is how Compose knows when to
   redraw.
2. **Screens only draw and send actions back.** Each screen receives a
   `GameState` and a callback such as `onGameChange`. When a button is pressed,
   the screen calls a rule function and passes the result back to `App`.
3. **`App.kt` connects everything.** It loads the save, keeps the current
   `GameState`, runs a game tick every 100 ms, saves every 2 seconds, and shows
   the selected tab and dialogs.
4. **`save.kt` persists progress.** Each value is written to local key/value
   storage. Loading reconstructs the `GameState` and pays out offline time.
5. **`GamePage.kt` is the shared layout.** Every tab uses it, so titles, padding
   and scrolling stay consistent.

A good reading order is: `Game.kt` (what the game does) → one screen file (how
it looks) → `App.kt` (how it runs) → `save.kt` (how it remembers).

## Save data and offline earnings

- Progress is stored on the device with Android `SharedPreferences` or iOS
  `NSUserDefaults`, via `multiplatform-settings`.
- The save format version is `SAVE_VERSION = 4` in `save.kt`. A save with a
  different version is intentionally discarded and a new game starts.
- When `GameState` gains a new field, update `saveGame()` and `loadGame()` too.
  If the change is not backward-compatible, bump `SAVE_VERSION`.
- Offline time is measured from the last saved timestamp, capped at 8 hours.
  Waiters sell their share of the dishes cooked while away; the rest fills the
  counter up to its capacity, and overflow is lost. At Waiter level 5 the
  counter is sold as well.
- The save file is **not encrypted**. That is intentional for a single-player
  game, but it means a player with access to the device can edit their progress.
- Android backup is enabled (`android:allowBackup="true"`), so the OS may include
  the save in device backups.

## Tuning the game

Most balance numbers are constants at the top of `Game.kt`:

| Constant                  | Default     | Meaning                                      |
| ------------------------- | ----------- | -------------------------------------------- |
| `STARTING_MONEY`          | `50`        | Cash at the start of a run                    |
| `BASE_TAP_DISHES`         | `5`         | Dishes added by one tap                       |
| `BASE_COUNTER_CAPACITY`   | `500`       | Dishes the counter can hold                   |
| `BASE_DISH_PRICE`         | `1`         | Money per served dish                         |
| `STATION_COST_GROWTH`     | `1.15`      | Price multiplier per station owned            |
| `STATION_MILESTONE`       | `50`        | Stations needed to double that station's output |
| `BRANCH_MULTIPLIER`       | `2.0`       | Production multiplier per branch level        |
| `BRANCH_BASE_REQUIREMENT` | `250,000`   | Earnings needed for the first branch          |
| `BRANCH_GROWTH`           | `3.0`       | Requirement multiplier per branch             |
| `OFFLINE_CAP_SECONDS`     | `8h`        | Maximum offline time that pays out            |

Station and research definitions live in the `Station` and `Research` enums in
the same file.

## Making it your own

- Change `applicationId` in `androidApp/build.gradle.kts` and
  `PRODUCT_BUNDLE_IDENTIFIER` in `iosApp/Configuration/Config.xcconfig` before
  publishing, so the app does not clash with this project.
- The display name lives in `androidApp/src/main/res/values/strings.xml` and
  `iosApp/iosApp/Info.plist`.
- The app icon assets are under `androidApp/src/main/res/mipmap-*` and
  `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset`.

## Troubleshooting

| Problem | Fix |
| ------- | --- |
| `SDK location not found` | Open the project once in Android Studio, or set `ANDROID_HOME`. Never commit `local.properties`. |
| iOS build fails while Gradle runs | Make sure the Android SDK is installed and findable; the shared module configures an Android target even for iOS builds. |
| iOS device signing error | Set `TEAM_ID` and a bundle identifier you own. Simulators need no signing. |
| First build is slow or fails offline | The first build downloads Gradle and dependencies; connect to the internet. |
| Old progress disappeared after an update | The save version changed. This is intentional; old formats are not migrated. |

## Privacy and security

- The game has **no login, no analytics and no internet permission**.
- Progress is stored only on the device. No personal data is collected or sent
  anywhere.
- Signing keys, service files and local machine settings are ignored by
  `.gitignore`. Never commit a keystore, `local.properties`, `google-services.json`
  or a team ID.
- The code reads no device identifiers and requests no runtime permissions.

## Testing

There are no automated tests yet. A quick manual check before opening a pull
request:

1. Start with a fresh install and tap **Cook a dish**, then **Serve all**.
2. Buy a pizza oven and confirm production and prices update.
3. Fund a research project and confirm the station unlocks.
4. Open a branch once it is available and confirm the reset and multiplier.
5. Close and reopen the app to verify the save loads (the offline dialog only
   appears after more than 60 seconds away).

## Contributing

- Keep game rules in `Game.kt` and UI code in the screen files; `App.kt` should
  stay a thin coordinator.
- Update `save.kt` whenever `GameState` changes, and bump `SAVE_VERSION` if old
  saves should not load.
- Run `./gradlew :androidApp:assembleDebug` before submitting changes.
- Do not commit secrets or machine-specific files.

## License

Released under the MIT License (see `LICENSE`). You may use, change and share
the project, including commercially, as long as the copyright notice stays with
it. If you prefer another license, replace the `LICENSE` file.
