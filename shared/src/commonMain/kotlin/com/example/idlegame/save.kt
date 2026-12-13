package org.example.project

import com.russhwolf.settings.Settings
import kotlin.time.Clock

// The save format version. Change this when old saves would no longer load
// correctly. Version 4 stores money-funded research and unlocked stations.
private const val SAVE_VERSION = 4

/** Current time in milliseconds since 1970. Used to measure time away. */
private fun now(): Long = Clock.System.now().toEpochMilliseconds()

/**
 * Refresh only the "last seen" timestamp.
 *
 * The app calls this while the game is idle, so offline earnings are measured
 * from when the app was last open. This writes one key instead of the whole
 * save file.
 */
fun refreshSavedAt(settings: Settings) {
    settings.putLong("savedAt", now())
}

/**
 * The result of loading a save.
 *
 * [game] is the restored game. The other fields describe what was earned while
 * the app was closed. The UI uses them to build the welcome-back dialog.
 */
data class LoadResult(
    val game: GameState,
    val offlineSeconds: Double = 0.0,
    val offlineMoney: Double = 0.0,
    val offlineDishes: Double = 0.0,
)

/**
 * Save the whole game to local storage.
 *
 * Each station and research project gets its own key, for example
 * "station.PIZZA_OVEN" and "research.WAITERS". The researchFunded keys remember
 * how much money was already deposited into each project.
 *
 * If a new property is added to [GameState], save and load it here too.
 */
fun saveGame(settings: Settings, game: GameState) {
    settings.putInt("saveVersion", SAVE_VERSION)
    settings.putDouble("money", game.money)
    settings.putDouble("dishes", game.dishes)

    // Save how many of each station the player owns.
    for (station in Station.entries) {
        settings.putInt("station.${station.name}", game.count(station))
    }

    // Save completed research levels and partial deposits.
    for (research in Research.entries) {
        settings.putInt("research.${research.name}", game.researchLevel(research))
        settings.putDouble("researchFunded.${research.name}", game.researchFunded(research))
    }

    // Save the run and lifetime totals, plus the branch level.
    settings.putDouble("runEarned", game.runEarned)
    settings.putDouble("lifetimeMoney", game.lifetimeMoney)
    settings.putDouble("totalDishesSold", game.totalDishesSold)
    settings.putInt("branchLevel", game.branchLevel)

    // Remember when the save was written, for offline earnings.
    settings.putLong("savedAt", now())
}

/**
 * Load the game and pay out time spent away.
 *
 * If the save version does not match, a brand-new game is returned. This is
 * safer than trying to load data in an old format.
 */
fun loadGame(settings: Settings): LoadResult {
    // Old saves (cars or recipe-point research) are intentionally ignored.
    if (settings.getInt("saveVersion", 0) != SAVE_VERSION) return LoadResult(GameState())

    // Rebuild the game state from the individual keys.
    val game = GameState(
        money = settings.getDouble("money", STARTING_MONEY),
        dishes = settings.getDouble("dishes", 0.0),
        stations = Station.entries.associateWith {
            settings.getInt("station.${it.name}", 0)
        },
        researchLevels = Research.entries.associateWith {
            settings.getInt("research.${it.name}", 0)
        },
        researchProgress = Research.entries.associateWith {
            settings.getDouble("researchFunded.${it.name}", 0.0)
        },
        runEarned = settings.getDouble("runEarned", 0.0),
        lifetimeMoney = settings.getDouble("lifetimeMoney", 0.0),
        totalDishesSold = settings.getDouble("totalDishesSold", 0.0),
        branchLevel = settings.getInt("branchLevel", 0),
    )

    // Without a timestamp there is no way to know how long the app was closed.
    val savedAt = settings.getLongOrNull("savedAt") ?: return LoadResult(game)

    // Convert milliseconds to seconds and apply the 8-hour offline cap.
    val secondsAway = ((now() - savedAt) / 1000.0).coerceIn(0.0, OFFLINE_CAP_SECONDS)
    if (secondsAway <= 0.0) return LoadResult(game)

    // Calculate offline earnings and return both the new game and the summary.
    val offline = game.earnOffline(secondsAway)
    return LoadResult(
        game = offline.game,
        offlineSeconds = offline.seconds,
        offlineMoney = offline.moneyEarned,
        offlineDishes = offline.dishesAdded,
    )
}
