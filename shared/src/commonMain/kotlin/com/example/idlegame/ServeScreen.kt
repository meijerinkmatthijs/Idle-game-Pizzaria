package org.example.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Serve page.
 *
 * Dishes do not become money until the player serves them. This page shows the
 * counter, the menu price, a payout preview and the button that sells all
 * dishes. Later, the Waiters research can sell dishes automatically.
 */
@Composable
fun ServeScreen(game: GameState, onGameChange: (GameState) -> Unit) {
    GamePage(title = "Serve Guests") {
        // A quick summary of what is waiting and what it is worth.
        Text("Dishes ready: ${formatDishes(game.dishes)}")
        Text("Counter space: ${formatDishes(game.counterCapacity)}")
        Text("Menu price: ${formatMoney(game.dishPrice)} per dish")

        // This card shows the payout before the player presses the button.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("If you serve everything now", style = MaterialTheme.typography.titleMedium)

                // serveValue() multiplies the dishes on the counter by the
                // current menu price.
                Text(formatMoney(game.serveValue()), style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Tapping this sells every dish and adds the money to the game state.
        // It is disabled when the counter is empty.
        Button(
            onClick = { onGameChange(game.serveAll()) },
            enabled = game.dishes > 0.0,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Serve all dishes")
        }

        // Explain the current Waiters level. Waiters are a research project
        // with five levels; each level sells 20% of newly cooked dishes.
        when {
            game.waitersLevel == 0 -> Text(
                "No waiters yet. Fund the Waiters project in Research to serve automatically.",
                style = MaterialTheme.typography.bodyMedium,
            )

            game.fullAutoServe -> Text("Waiters are serving everything automatically.")

            else -> Text(
                "Waiters auto-serve ${game.autoServePercent}% of new dishes " +
                    "(level ${game.waitersLevel}/${Research.WAITERS.maxLevel}). " +
                    "The rest waits on the counter.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
