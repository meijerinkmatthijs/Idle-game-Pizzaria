package org.example.project

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.russhwolf.settings.Settings
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

// The game updates 10 times per second. Saving happens less often.
private const val GAME_TICK_MS = 100L
private const val SAVE_INTERVAL_MS = 2_000L

// Do not show the "Welcome back!" dialog for a very short absence.
private const val MIN_OFFLINE_DIALOG_SECONDS = 60.0

/** The five pages at the top of the screen. */
enum class Page(val title: String) {
    KITCHEN("Kitchen"),
    SERVE("Serve"),
    RESEARCH("Research"),
    BRANCH("Branch"),
    STATS("Stats"),
}

/**
 * The main screen of the app.
 *
 * This function does four jobs:
 * 1. Load the saved game.
 * 2. Keep the current game state in memory.
 * 3. Run the game clock and the save timer.
 * 4. Show the selected page and any dialog.
 *
 * The screen functions themselves only draw the UI. All game rules live in
 * Game.kt.
 */
@Composable
fun App() {
    // Settings is a small key/value store. It uses SharedPreferences on Android
    // and NSUserDefaults on iOS, so the same code saves the game on both.
    val settings = remember { Settings() }

    // remember runs loadGame only once, even when the UI redraws. Loading also
    // applies any earnings from time the app was closed.
    val loaded = remember { loadGame(settings) }

    // These values are Compose state. When they change, Compose redraws the
    // parts of the screen that read them.
    var game by remember { mutableStateOf(loaded.game) }
    var page by remember { mutableStateOf(Page.KITCHEN) }
    var askBranch by remember { mutableStateOf(false) }
    var offlineSummary by remember { mutableStateOf(loaded.offlineSummary()) }

    // Save loop. It saves at most every two seconds, and only rewrites the
    // whole state when something changed. While the game is idle, it updates
    // just the "last seen" time so offline earnings are measured correctly.
    LaunchedEffect(Unit) {
        var lastSaved: GameState? = null
        while (true) {
            val current = game
            if (current != lastSaved) {
                saveGame(settings, current)
                lastSaved = current
            } else {
                refreshSavedAt(settings)
            }
            delay(SAVE_INTERVAL_MS)
        }
    }

    // Game loop. delay() pauses the coroutine without blocking the UI thread.
    // A real clock is used so production stays correct even if one tick is
    // slower than expected.
    LaunchedEffect(Unit) {
        var last = TimeSource.Monotonic.markNow()
        while (true) {
            delay(GAME_TICK_MS)
            val now = TimeSource.Monotonic.markNow()
            game = game.tick((now - last).inWholeMilliseconds / 1000.0)
            last = now
        }
    }

    // MaterialTheme supplies the app's colors and text styles.
    MaterialTheme {
        // The welcome-back dialog appears once after a longer absence.
        offlineSummary?.let { summary ->
            OfflineDialog(summary = summary, onDismiss = { offlineSummary = null })
        }

        // Branch confirmation. The reset only happens after the player agrees.
        if (askBranch) {
            BranchDialog(
                nextLevel = game.branchLevel + 1,
                onConfirm = {
                    game = game.openBranch()
                    saveGame(settings, game) // save the reset right away
                    askBranch = false
                },
                onDismiss = { askBranch = false },
            )
        }

        // Surface paints the page background. safeDrawingPadding keeps content
        // away from notches, status bars and home indicators.
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.safeDrawingPadding()) {
                // A row of tabs at the top. selectedTabIndex tells it which tab
                // is active.
                PrimaryScrollableTabRow(selectedTabIndex = page.ordinal) {
                    Page.entries.forEach { item ->
                        Tab(
                            selected = page == item,
                            onClick = { page = item },
                            text = { Text(item.title) },
                        )
                    }
                }

                // The rest of the screen is the selected page. weight(1f)
                // makes it fill all space below the tabs.
                Box(modifier = Modifier.weight(1f)) {
                    when (page) {
                        Page.KITCHEN -> KitchenScreen(game) { game = it }
                        Page.SERVE -> ServeScreen(game) { game = it }
                        Page.RESEARCH -> ResearchScreen(game) { game = it }
                        Page.BRANCH -> BranchScreen(game, onOpenBranch = { askBranch = true })
                        Page.STATS -> StatsScreen(game)
                    }
                }
            }
        }
    }
}

/**
 * Decide whether the welcome-back dialog is worth showing.
 *
 * It only appears when the player was away long enough and something was
 * actually earned. Otherwise the dialog would just be annoying.
 */
private fun LoadResult.offlineSummary(): LoadResult? =
    takeIf {
        it.offlineSeconds >= MIN_OFFLINE_DIALOG_SECONDS &&
            (it.offlineMoney > 0.0 || it.offlineDishes > 0.0)
    }

/** Dialog that lists what the player earned while the app was closed. */
@Composable
private fun OfflineDialog(summary: LoadResult, onDismiss: () -> Unit) {
    // buildList creates the reward text only if that reward is above zero.
    val rewards = buildList {
        if (summary.offlineMoney > 0.0) add(formatMoney(summary.offlineMoney))
        if (summary.offlineDishes > 0.0) add(formatDishes(summary.offlineDishes))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Welcome back!") },
        text = {
            Text(
                "You were away for ${formatDuration(summary.offlineSeconds)} " +
                    "and gained ${rewards.joinToString(" + ")}.",
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Collect") }
        },
    )
}

/** Confirmation dialog for the branch reset, because it cannot be undone. */
@Composable
private fun BranchDialog(nextLevel: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open a new branch?") },
        text = {
            Text(
                "You lose money, dishes, stations, research and this run's earnings. " +
                    "You keep lifetime stats and the branch multiplier. Branch level " +
                    "$nextLevel doubles all production, so the next run climbs faster.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Open branch") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
