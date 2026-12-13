package org.example.project

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Kitchen page.
 *
 * This is the main page of the game. It shows:
 * - how much money the player has,
 * - how many dishes are cooked per second,
 * - the big "Cook a dish" button,
 * - one card for every kitchen station.
 *
 * [game] is the current game state (money, dishes, stations, ...).
 * [onGameChange] is a function the app gives us. When the player taps a button,
 * we create a new [GameState] and send it back through this function.
 */
@Composable
fun KitchenScreen(game: GameState, onGameChange: (GameState) -> Unit) {
    // GamePage adds a scrollable column, padding and the page title.
    GamePage(title = "Pizza & Döner Empire") {
        // The most important number on the page: current money.
        Text(formatMoney(game.money), style = MaterialTheme.typography.displayMedium)

        // The kitchen's total production, for example "12.5 dishes/s".
        Text("${formatDishes(game.dishesPerSecond)}/s")

        // This line only appears after the player has opened a branch.
        if (game.branchLevel > 0) {
            Text(
                "Branch ${game.branchLevel}: x${formatNumber(game.branchMultiplier)} production",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        // Shows how full the counter is. Cooking stops when the counter is full.
        Text(
            "Counter: ${formatDishes(game.dishes)} / ${formatDishes(game.counterCapacity)}",
            style = MaterialTheme.typography.bodyMedium,
        )

        // A manual button. Each tap adds dishes and is useful in the early game.
        Button(
            onClick = { onGameChange(game.tap()) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Cook a dish  +${formatDishes(game.tapDishes)}")
        }

        // One card per station. Later stations stay locked until research
        // unlocks them.
        Text("Kitchen stations", style = MaterialTheme.typography.titleLarge)
        for (station in Station.entries) {
            StationCard(game, station, onBuy = { onGameChange(game.buyStation(station)) })
        }
    }
}

/**
 * One station row.
 *
 * It shows the station icon, name, how many the player owns, how many dishes it
 * cooks, and a button with the price of the next one. Locked stations show
 * which research project unlocks them instead of a buy button.
 */
@Composable
private fun StationCard(game: GameState, station: Station, onBuy: () -> Unit) {
    // These two values decide what the card displays.
    val unlocked = game.isStationUnlocked(station)
    val requirement = game.researchForStation(station)

    // Card draws a rounded box around the station information.
    Card(modifier = Modifier.fillMaxWidth()) {
        // A Row places the icon, the text and the button side by side.
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The food emoji for this station.
            Text(station.icon, fontSize = 28.sp, modifier = Modifier.padding(end = 12.dp))

            // Column puts the station name above its cooking information.
            // weight(1f) tells it to use all remaining width, so the button
            // stays on the right edge.
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text("${station.title}  x${game.count(station)}")

                if (unlocked) {
                    Text("Cooking ${formatDishes(game.stationOutput(station))}/s")
                } else {
                    // If a research project unlocks this station, tell the
                    // player which one it is.
                    Text(
                        "Locked" + (requirement?.let { " - fund ${it.title} in Research" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            // Unlocked stations get a buy button. Locked stations show a lock.
            if (unlocked) {
                Button(onClick = onBuy, enabled = game.money >= game.cost(station)) {
                    Text(formatMoney(game.cost(station)))
                }
            } else {
                Text("🔒")
            }
        }
    }
}
