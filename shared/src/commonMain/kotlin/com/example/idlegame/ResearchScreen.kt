package org.example.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Research page.
 *
 * Research is paid for with money. The player deposits cash into one project at
 * a time. When the project reaches its full cost, the level is completed. This
 * unlocks new stations or gives a boost for the current run.
 *
 * Research is reset when the player opens a new branch, so every run starts
 * over. That is why this is a slow, long-term choice.
 */
@Composable
fun ResearchScreen(game: GameState, onGameChange: (GameState) -> Unit) {
    GamePage(title = "Kitchen Research") {
        // Current cash, so the player knows how much they can deposit.
        Text(formatMoney(game.money), style = MaterialTheme.typography.headlineSmall)

        Text(
            "Deposit money into a project to finish it. Research resets when you open a new branch.",
            style = MaterialTheme.typography.bodyMedium,
        )

        // One card for each project: station unlocks first, then boosts.
        for (research in Research.entries) {
            ResearchCard(
                game = game,
                research = research,
                onDeposit = { amount -> onGameChange(game.fundResearch(research, amount)) },
            )
        }
    }
}

/**
 * One research project card.
 *
 * It shows the project name, what it does, its level, a progress bar and how
 * much money is still needed. The two buttons deposit either 10% of the
 * remaining cost or everything the player can afford.
 */
@Composable
private fun ResearchCard(game: GameState, research: Research, onDeposit: (Double) -> Unit) {
    // These values are calculated from the current game state.
    val maxed = game.isResearchMaxed(research)
    val cost = game.researchCost(research)
    val funded = game.researchFunded(research)
    val remaining = game.researchRemaining(research)

    // A small deposit: 10% of what is still missing, but never more than the
    // money the player has.
    val smallDeposit = min(game.money, remaining * 0.10)

    // A big deposit: finish the project if possible, otherwise spend all cash.
    val largeDeposit = min(game.money, remaining)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(research.title, style = MaterialTheme.typography.titleMedium)
            Text(research.description, style = MaterialTheme.typography.bodyMedium)
            Text("Level ${game.researchLevel(research)} / ${research.maxLevel}")

            if (maxed) {
                // A full bar shows that this project has no more levels.
                LinearProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Completed", style = MaterialTheme.typography.bodyMedium)
            } else {
                // The bar fills up as money is deposited into this project.
                LinearProgressIndicator(
                    progress = { game.researchProgressFraction(research) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "${formatMoney(funded)} / ${formatMoney(cost)} deposited",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "${formatMoney(remaining)} still needed",
                    style = MaterialTheme.typography.bodyMedium,
                )

                // Two side-by-side deposit buttons. weight(1f) gives each
                // button half of the available width.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onDeposit(smallDeposit) },
                        enabled = smallDeposit > 0.0,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Add 10%")
                    }
                    Button(
                        onClick = { onDeposit(largeDeposit) },
                        enabled = largeDeposit > 0.0,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Deposit all")
                    }
                }
            }
        }
    }
}
