package org.example.project

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Branch page.
 *
 * A "branch" is the game's prestige system. The player can reset their current
 * run and start again with a permanent production multiplier. Each branch level
 * doubles all dish production.
 *
 * This page explains the trade-off and shows how close the player is to the
 * next branch. The real reset happens after the confirmation dialog in App.kt.
 */
@Composable
fun BranchScreen(game: GameState, onOpenBranch: () -> Unit) {
    // 0..100% of the money needed for the next branch.
    val progress = (game.runEarned / game.branchRequirement * 100.0).coerceIn(0.0, 100.0)

    GamePage(title = "New Branch") {
        Text("Branch level: ${game.branchLevel}")

        Text(
            "Production multiplier: x${formatNumber(game.branchMultiplier)}",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            "Every branch level doubles all dish production, forever.",
            style = MaterialTheme.typography.bodyMedium,
        )

        // Explains the goal of the current run.
        Text(
            "Earn ${formatMoney(game.branchRequirement)} this run to open a new branch.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("This run: ${formatMoney(game.runEarned)} (${progress.toInt()}%)")

        // The button only works when canOpenBranch is true. The actual reset
        // is confirmed in a dialog first, because it cannot be undone.
        Button(
            onClick = onOpenBranch,
            enabled = game.canOpenBranch,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Open branch level ${game.branchLevel + 1}")
        }

        // Be very clear about what is lost and what is kept.
        Text(
            "A new branch resets money, dishes, stations, research and this run's earnings. " +
                "It keeps lifetime money, total dishes sold and the branch multiplier.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
