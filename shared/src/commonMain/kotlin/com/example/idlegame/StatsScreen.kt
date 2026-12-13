package org.example.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Stats page.
 *
 * This page only reads the game state. It does not change anything, so it is
 * a safe place to look at money, production, research and station progress.
 */
@Composable
fun StatsScreen(game: GameState) {
    // 8.dp is a slightly tighter gap because this page has many rows.
    GamePage(title = "Statistics", spacing = 8.dp) {
        Text("Money", style = MaterialTheme.typography.titleMedium)
        StatRow("Cash", formatMoney(game.money))
        StatRow("This run", formatMoney(game.runEarned))
        StatRow("Lifetime", formatMoney(game.lifetimeMoney))
        StatRow("Dishes sold", formatNumber(game.totalDishesSold))
        StatRow("Menu price", "${formatMoney(game.dishPrice)} per dish")

        Text("Kitchen", style = MaterialTheme.typography.titleMedium)
        StatRow("Production", "${formatDishes(game.dishesPerSecond)}/s")
        StatRow("Counter", "${formatDishes(game.dishes)} / ${formatDishes(game.counterCapacity)}")
        StatRow("Tap dishes", formatDishes(game.tapDishes))
        StatRow("Cooking bonus", "x${formatNumber(game.efficiencyMultiplier)}")

        // Waiters have five levels. This row shows the current percentage.
        StatRow(
            "Auto-serve",
            when {
                game.waitersLevel == 0 -> "Off"
                game.fullAutoServe -> "100%"
                else -> "${game.autoServePercent}% " +
                    "(level ${game.waitersLevel}/${Research.WAITERS.maxLevel})"
            },
        )

        Text("Branch", style = MaterialTheme.typography.titleMedium)
        StatRow("Branch level", "${game.branchLevel}")
        StatRow("Multiplier", "x${formatNumber(game.branchMultiplier)}")
        StatRow("Next branch at", formatMoney(game.branchRequirement))

        Text("Research", style = MaterialTheme.typography.titleMedium)

        // Only show projects the player has already completed.
        val learned = Research.entries.filter { game.researchLevel(it) > 0 }
        if (learned.isEmpty()) {
            Text("No research yet", style = MaterialTheme.typography.bodyMedium)
        } else {
            for (research in learned) {
                StatRow(research.title, "level ${game.researchLevel(research)}")
            }
        }

        Text("Stations", style = MaterialTheme.typography.titleMedium)

        // Show every station, including the ones that are still locked.
        for (station in Station.entries) {
            StatRow(
                label = "${station.title} x${game.count(station)}",
                value = if (game.isStationUnlocked(station)) {
                    "${formatDishes(game.stationOutput(station))}/s"
                } else {
                    "Locked"
                },
            )
        }
    }
}

/**
 * A single statistics row: a label on the left and a value on the right.
 * SpaceBetween pushes the two texts to opposite edges.
 */
@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
