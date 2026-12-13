# Pizza & Döner Empire

A small idle game for **Android** and **iOS**, built with Kotlin and Compose
Multiplatform. The same code and the same interface are used on both platforms.

> **Status:** playable prototype. There are no automated tests yet.

## The pages

| Tab          | What it does                                                                 |
| ------------ | ---------------------------------------------------------------------------- |
| **Kitchen**  | Tap to cook dishes and buy kitchen stations that then cook automatically.     |
| **Serve**    | Sell the dishes on the counter for money. This is the only source of income. |
| **Research** | Invest money to unlock new stations and bonuses.                             |
| **Branch**   | Reset your current run for a permanent production multiplier.                |
| **Stats**    | An overview of your money, production, research and stations.                |

The game loop is easy to summarise:

**cook → serve → earn money → buy stations → research → open a branch → start
again with a multiplier.**

A few basic rules:

- Only the **pizza oven** is available at the start. Other stations must be
  unlocked through research first.
- Every **50th station of the same type** doubles that type's output.
- **Waiters** have five levels. Each level automatically sells 20% of newly
  cooked dishes; at level 5 everything is sold automatically.
- **Research is lost** when you open a branch. Your lifetime stats and the
  branch multiplier are kept.
- You also earn money while the app is closed, for up to **8 hours**.

## Running the project

### What you need

- **JDK 17 or newer** (JDK 21 recommended).
- **Android SDK** through Android Studio, or `ANDROID_HOME` set.
- **macOS with Xcode 16 or newer** for the iOS version.
- Internet on the first build, so Gradle can download the dependencies.

### Android

Open the project folder in Android Studio and run the `androidApp`
configuration, or use the terminal:

```bash
./gradlew :androidApp:assembleDebug
```

The APK is written to `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

### iOS

```bash
open iosApp/iosApp.xcodeproj
```

Select the `iosApp` scheme and an iPhone simulator, then press Run. For a real
device, fill in your Apple Team ID in `iosApp/Configuration/Config.xcconfig`
and choose your own bundle identifier.

## Project structure

```text
.
├── shared/     # all game code and screens (shared by Android and iOS)
├── androidApp/ # Android entry point
└── iosApp/     # iOS entry point and Xcode project
```

The most important files in
`shared/src/commonMain/kotlin/com/example/idlegame/`:

| File               | Purpose                                                     |
| ------------------ | ----------------------------------------------------------- |
| `Game.kt`          | All game rules, numbers and calculations.                   |
| `App.kt`           | The app itself: game loop, saving, tabs and dialogs.        |
| `save.kt`          | Saving and loading progress, and offline earnings.          |
| `GamePage.kt`      | Shared layout for every page.                               |
| `KitchenScreen.kt` | The Kitchen page.                                           |
| `ServeScreen.kt`   | The Serve page.                                             |
| `ResearchScreen.kt`| The Research page.                                          |
| `BranchScreen.kt`  | The Branch page.                                            |
| `StatsScreen.kt`   | The Stats page.                                             |

## How the code works

The code separates the **game rules** from the **screens**.

1. **`Game.kt` contains the rules.** `GameState` is one snapshot of the whole
   restaurant: money, dishes, stations, research and branch level. Functions
   like `tap()`, `buyStation()` and `fundResearch()` do not change anything
   directly; they return a **new** `GameState`. That is how Compose knows it has
   to redraw the screen.
2. **The screen files only draw the interface.** Each screen receives the
   current `GameState` and a callback such as `onGameChange`. When the player
   presses a button, the screen calls a game function and sends the result back
   to `App.kt`.
3. **`App.kt` connects everything.** It loads the save, keeps the current state,
   advances the game every 100 ms, saves every 2 seconds, and shows the selected
   tab and any dialogs.
4. **`save.kt` stores progress** locally on the device and calculates what you
   earned while the app was closed.
5. **`GamePage.kt` provides the same title, padding and scrolling** on every
   page.

A useful reading order is: `Game.kt` → one screen file → `App.kt` → `save.kt`.

## Privacy

- No login, no analytics and no internet permission.
- Your progress is stored only on your own device.
- The saved progress is not encrypted. That is intentional for a single-player
  game, but someone with access to the device can edit their progress.

## License

This project is released under the MIT License. See `LICENSE` for the full text.
