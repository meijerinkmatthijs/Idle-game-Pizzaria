# Pizza & Döner Empire

A small idle game built with Compose Multiplatform. It runs on **Android** and
**iOS** from one shared UI.

## How the game works

1. **Kitchen** — tap to cook dishes, then buy stations that cook by themselves.
   Only the pizza oven is unlocked at the start; all other stations must be
   researched first. Every station type becomes stronger as you buy more: every
   50 owned doubles that station's output.
2. **Serve** — turn the dishes on the counter into money. This is the only way
   to earn cash. **Waiters** have 5 levels; each level automatically serves 20%
   of newly cooked dishes, and level 5 serves everything.
3. **Research** — deposit money into projects to unlock new stations and buy
   boosts. A project only completes when its full cost is funded. Research is
   deliberately slow and **resets when you open a new branch**, so every run is
   a fresh climb.
4. **Branch** — after earning enough in one run, reset the restaurant and gain a
   permanent **x2 production multiplier** per branch level.
5. **Stats** — a read-only overview of money, production, research and stations.

## Offline earnings

The game pays out time spent away, capped at **8 hours**. Waiters automatically
sell their percentage of the dishes cooked while away; the rest fills the
counter up to its capacity, and anything that does not fit is lost. At level 5
the counter is sold as well, so offline income is fully automatic.

## Privacy and security

- The game has **no login, no analytics and no internet permission**.
- Progress is stored only on the device with Android SharedPreferences /
  iOS `NSUserDefaults` through `multiplatform-settings`. No personal data is
  collected.
- The save file is not encrypted. That is intentional for a single-player game,
  but it means a player with access to the device can edit their own progress.
- Signing keys, service files and local machine settings are ignored in
  `.gitignore`. Never commit a keystore, `local.properties` or a team ID.
- iOS signing uses `TEAM_ID` from `iosApp/Configuration/Config.xcconfig`. Set it
  to your own Apple Team ID before running on a physical device.

## Project layout

- `shared/src/commonMain/kotlin/com/example/idlegame/Game.kt` — all game rules,
  numbers and calculations. No UI code.
- `shared/src/commonMain/kotlin/com/example/idlegame/save.kt` — save/load and
  offline earnings.
- `shared/src/commonMain/kotlin/com/example/idlegame/App.kt` — app shell, game
  loop, save loop, tab switching and dialogs.
- `.../KitchenScreen.kt`, `ServeScreen.kt`, `ResearchScreen.kt`,
  `BranchScreen.kt`, `StatsScreen.kt` — one file per page.
- `shared/src/commonMain/kotlin/com/example/idlegame/GamePage.kt` — shared
  scrollable page layout.
- `androidApp/` — Android entry point.
- `iosApp/` — iOS entry point (Xcode project).

## How the code fits together (for learning)

The app is split into two ideas: **game rules** and **screens**. Keeping them
apart makes the game easy to test and easy to change.

1. **`Game.kt` holds the rules.** `GameState` is one snapshot of the whole
   restaurant: money, dishes, stations, research and branch level. It is a
   `data class`, so it is never edited in place. Functions like `tap()`,
   `buyStation()` and `fundResearch()` return a *new* `GameState` with the
   changes applied. That is how Compose notices something changed and redraws.
2. **The screens only draw and send taps back.** A screen receives a
   `GameState` plus a callback such as `onGameChange`. When the player presses a
   button, the screen calls a rule function and passes the result back to `App`.
3. **`App.kt` connects everything.** It loads the save, keeps the current
   `GameState`, runs a game tick every 100 ms, saves every 2 seconds, and shows
   the selected tab and any dialog.
4. **`save.kt` stores progress.** Each value is written to local key/value
   storage. Loading rebuilds the `GameState` and pays out offline time.
5. **`GamePage.kt` is the shared layout.** Every page uses it, so all tabs have
   the same title, padding and scrolling.

A good way to read the code is: `Game.kt` first (what the game does), then one
screen file (how it looks), then `App.kt` (how it runs), then `save.kt` (how it
remembers).

> Note: the Kotlin files live in the folder `com/example/idlegame`, but they
> declare `package org.example.project`. The folder name and package name do not
> have to match in Kotlin; the package is what the imports use.

## Requirements

The game runs on **Android 7.0 (API 24) and newer** and **iOS 15 and newer**.

- **JDK 21** — Gradle downloads a matching JDK automatically on the first run.
- **Android** — Android Studio, or only the Android SDK with `ANDROID_HOME`
  pointing at it. The project uses compileSdk 37 and minSdk 24.
- **iOS** — macOS with Xcode 16 or newer. iOS targets cannot be built on
  Windows or Linux.
- **Internet** on the first build, so Gradle can download itself and the
  dependencies. Later builds work offline.

## Run it

### Android

Open the project folder in Android Studio and run the `androidApp` run
configuration, or build from the terminal:

```bash
./gradlew :androidApp:assembleDebug
# APK: androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

If Gradle cannot find the Android SDK, open the project once in Android Studio
(it creates `local.properties`) or set `ANDROID_HOME` yourself. Never commit
`local.properties`; it contains a path that only exists on your machine.

### iOS

```bash
open iosApp/iosApp.xcodeproj
```

Pick the `iosApp` scheme and an iPhone simulator, then press Run. A simulator
needs no signing. To run on a real iPhone, set your own Apple Team ID in
`iosApp/Configuration/Config.xcconfig` (or in Xcode under Signing &
Capabilities) and choose a bundle identifier you own.

Xcode calls Gradle to build the shared code, and the shared module also has an
Android target, so the Android SDK must be installed and findable even if you
only build for iOS. Opening the project in Android Studio once (which writes
`local.properties`) or setting `ANDROID_HOME` is enough.

### Use it as a starting point

- Change `applicationId` in `androidApp/build.gradle.kts` and
  `PRODUCT_BUNDLE_IDENTIFIER` in `iosApp/Configuration/Config.xcconfig` before
  publishing to a store, so it does not clash with this project.
- The display name lives in `androidApp/src/main/res/values/strings.xml` and
  `iosApp/iosApp/Info.plist`.
- The balance numbers are all together at the top of `Game.kt`.
- The code only targets Android and iOS; there is no desktop or web target.

## License

This project is released under the MIT License (see `LICENSE`). You can use,
change and share it, including commercially, as long as the copyright notice
stays with it. If you prefer another license, replace the `LICENSE` file.
