package org.example.project

import androidx.compose.runtime.Immutable
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.pow

// ─────────────────────────────────────────────────────────────────────────────
// GAME RULES
//
// This file is the "model" of the game. It contains the numbers and rules only,
// with no screen code. The screens read a GameState and call functions such as
// tap(), buyStation() or fundResearch().
//
// The game loop is:
//   cook dishes -> serve them -> earn money
//   -> buy stations or deposit money into research
//   -> unlock stronger stations and boosts -> open a new branch -> repeat
// ─────────────────────────────────────────────────────────────────────────────

/**
 * A kitchen station that cooks dishes automatically.
 *
 * Only the pizza oven is available at the start. Every other station must be
 * unlocked with research before it can be bought.
 *
 * Buying more of the same station makes the whole station type stronger: every
 * 50 owned doubles its output (see [GameState.output]).
 *
 * @param baseCost price of the first one. Each next one costs more.
 * @param dishesPerSecond how many dishes one station cooks per second.
 */
enum class Station(
    val title: String,
    val icon: String,
    val baseCost: Double,
    val dishesPerSecond: Double,
) {
    PIZZA_OVEN("Pizza oven", "🍕", 75.0, 1.0),
    DONER_SPIT("Döner spit", "🥙", 750.0, 6.0),
    BURGER_GRILL("Burger grill", "🍔", 7_500.0, 30.0),
    PASTA_STATION("Pasta station", "🍝", 75_000.0, 150.0),
    SUSHI_BAR("Sushi bar", "🍣", 750_000.0, 800.0),
    STEAK_GRILL("Steak grill", "🥩", 7_500_000.0, 4_500.0),
    DESSERT_BAR("Dessert bar", "🍰", 75_000_000.0, 25_000.0),
}

// Waiters are a five-level upgrade. Each level automatically serves an equal
// share of newly cooked dishes, and level 5 serves everything.
const val WAITERS_MAX_LEVEL = 5
const val WAITERS_PERCENT_PER_LEVEL = 100 / WAITERS_MAX_LEVEL

/**
 * A research project that the player pays for with money.
 *
 * The player deposits cash into a project a little at a time. The project only
 * completes when its full cost is paid. Completing it unlocks a new station or
 * gives a boost.
 *
 * Research is lost when a new branch is opened, so every run is a fresh climb.
 *
 * @param baseCost money needed for level 1.
 * @param costGrowth how much the price multiplies for each next level.
 * @param maxLevel how many times this project can be completed.
 * @param unlocksStation if set, completing this project unlocks that station.
 */
enum class Research(
    val title: String,
    val description: String,
    val baseCost: Double,
    val costGrowth: Double,
    val maxLevel: Int,
    val unlocksStation: Station? = null,
) {
    DONER_SPIT(
        "Unlock Döner spit",
        "Adds the Döner spit to the kitchen",
        1_500.0,
        1.0,
        1,
        Station.DONER_SPIT,
    ),
    BURGER_GRILL(
        "Unlock burger grill",
        "Adds the burger grill to the kitchen",
        15_000.0,
        1.0,
        1,
        Station.BURGER_GRILL,
    ),
    PASTA_STATION(
        "Unlock pasta station",
        "Adds the pasta station to the kitchen",
        150_000.0,
        1.0,
        1,
        Station.PASTA_STATION,
    ),
    SUSHI_BAR(
        "Unlock sushi bar",
        "Adds the sushi bar to the kitchen",
        1_500_000.0,
        1.0,
        1,
        Station.SUSHI_BAR,
    ),
    STEAK_GRILL(
        "Unlock steak grill",
        "Adds the steak grill to the kitchen",
        15_000_000.0,
        1.0,
        1,
        Station.STEAK_GRILL,
    ),
    DESSERT_BAR(
        "Unlock dessert bar",
        "Adds the dessert bar to the kitchen",
        150_000_000.0,
        1.0,
        1,
        Station.DESSERT_BAR,
    ),
    FASTER_COOKING(
        "Faster cooking",
        "+10% dish production per level",
        1_500.0,
        2.0,
        10,
    ),
    MENU_PRICE(
        "Premium menu",
        "+10% dish price per level",
        2_500.0,
        2.0,
        10,
    ),
    DINING_ROOM(
        "Bigger dining room",
        "+50% counter capacity per level",
        1_000.0,
        2.0,
        10,
    ),
    CHEF_SPECIAL(
        "Chef's special",
        "+50% tap dishes per level",
        1_000.0,
        2.0,
        10,
    ),
    WAITERS(
        "Waiters",
        "Serves $WAITERS_PERCENT_PER_LEVEL% of cooked dishes per level " +
            "(100% at level $WAITERS_MAX_LEVEL)",
        5_000.0,
        2.5,
        WAITERS_MAX_LEVEL,
    ),
}

// ── Tunable balance numbers ──────────────────────────────────────────────────
// Change these if the game feels too fast or too slow.
const val OFFLINE_CAP_SECONDS: Double = 8 * 3600.0 // 8 hours
const val STARTING_MONEY: Double = 50.0
const val BASE_COUNTER_CAPACITY: Double = 500.0
const val BASE_DISH_PRICE: Double = 1.0
const val BASE_TAP_DISHES: Double = 5.0
const val STATION_COST_GROWTH: Double = 1.15
const val STATION_MILESTONE: Int = 50
const val BRANCH_MULTIPLIER: Double = 2.0
const val BRANCH_BASE_REQUIREMENT: Double = 250_000.0
// Each branch asks for 3x the earnings of the last one. A branch only doubles
// production and research resets, so a higher growth would make later branches
// impossible.
const val BRANCH_GROWTH: Double = 3.0
const val PRODUCTION_BONUS_PER_LEVEL: Double = 1.10
const val PRICE_BONUS_PER_LEVEL: Double = 1.10
const val CAPACITY_BONUS_PER_LEVEL: Double = 1.50
const val TAP_BONUS_PER_LEVEL: Double = 1.50

/**
 * Quick lookup: station -> the research project that unlocks it.
 *
 * Built once at startup, so the game does not have to search through every
 * research project each time it draws a station.
 */
private val STATION_UNLOCK_PROJECT: Map<Station, Research> =
    Research.entries.mapNotNull { project ->
        project.unlocksStation?.let { station -> station to project }
    }.toMap()

/**
 * One complete snapshot of the restaurant.
 *
 * This is a data class, which means all of its properties are read-only. To
 * change the game, we call copy() with the new values. That returns a new
 * GameState, and Compose redraws the screen.
 *
 * The @Immutable annotation promises Compose that a GameState never changes
 * after it is created. That helps Compose skip unnecessary redraws.
 */
@Immutable
data class GameState(
    // Cash the player can spend right now.
    val money: Double = STARTING_MONEY,
    // Dishes waiting on the counter to be served.
    val dishes: Double = 0.0,
    // How many of each station the player owns. Missing key = zero.
    val stations: Map<Station, Int> = emptyMap(),
    // Completed level for each research project. Missing key = zero.
    val researchLevels: Map<Research, Int> = emptyMap(),
    // Money already deposited toward the next level of each project.
    val researchProgress: Map<Research, Double> = emptyMap(),
    // Money earned during this run. This decides when a branch is allowed.
    val runEarned: Double = 0.0,
    // Totals that keep growing across branches. They are shown on Stats.
    val lifetimeMoney: Double = 0.0,
    val totalDishesSold: Double = 0.0,
    // Kept when you open a new branch.
    val branchLevel: Int = 0,
) {
    /** How many of this station the player owns. */
    fun count(station: Station): Int = stations[station] ?: 0

    /**
     * Price of the next station.
     * The price starts at baseCost and is multiplied for every one owned.
     */
    fun cost(station: Station): Double =
        ceil(station.baseCost * STATION_COST_GROWTH.pow(count(station)))

    /**
     * Base output of one station type, before bonuses.
     * Every [STATION_MILESTONE] stations doubles the output of that type.
     */
    fun output(station: Station): Double =
        count(station) * station.dishesPerSecond *
            2.0.pow(count(station) / STATION_MILESTONE)

    // ── Research helpers ─────────────────────────────────────────────────────

    /** How many levels of this project have been completed. */
    fun researchLevel(research: Research): Int = researchLevels[research] ?: 0

    /** How much money has been deposited toward the next level. */
    fun researchFunded(research: Research): Double = researchProgress[research] ?: 0.0

    /** Full price of the next level of this project. */
    fun researchCost(research: Research): Double =
        research.baseCost * research.costGrowth.pow(researchLevel(research))

    /** How much money is still missing for the next level. */
    fun researchRemaining(research: Research): Double =
        (researchCost(research) - researchFunded(research)).coerceAtLeast(0.0)

    /** True when this project has no more levels to buy. */
    fun isResearchMaxed(research: Research): Boolean =
        researchLevel(research) >= research.maxLevel

    /** Progress from 0 to 1, used to fill the progress bar. */
    fun researchProgressFraction(research: Research): Float =
        if (isResearchMaxed(research)) {
            1f
        } else {
            (researchFunded(research) / researchCost(research)).coerceIn(0.0, 1.0).toFloat()
        }

    /** The project that unlocks this station, or null if it is always available. */
    fun researchForStation(station: Station): Research? = STATION_UNLOCK_PROJECT[station]

    /** True when the station has been unlocked through research. */
    fun isStationUnlocked(station: Station): Boolean {
        val research = researchForStation(station) ?: return true
        return researchLevel(research) > 0
    }

    // ── Bonuses ──────────────────────────────────────────────────────────────

    /** Each branch level doubles all production, forever. */
    val branchMultiplier: Double get() = BRANCH_MULTIPLIER.pow(branchLevel)

    /** "Faster cooking" research adds 10% production per level. */
    val efficiencyMultiplier: Double
        get() = PRODUCTION_BONUS_PER_LEVEL.pow(researchLevel(Research.FASTER_COOKING))

    /** What one station type really produces after research and branch bonuses. */
    fun stationOutput(station: Station): Double =
        if (!isStationUnlocked(station)) {
            0.0
        } else {
            output(station) * efficiencyMultiplier * branchMultiplier
        }

    /** Total production of the whole kitchen. */
    val dishesPerSecond: Double
        get() = Station.entries.sumOf { stationOutput(it) }

    /** How many dishes fit on the counter before cooking stops. */
    val counterCapacity: Double
        get() = BASE_COUNTER_CAPACITY *
            CAPACITY_BONUS_PER_LEVEL.pow(researchLevel(Research.DINING_ROOM))

    /** Money earned per served dish. */
    val dishPrice: Double
        get() = BASE_DISH_PRICE * PRICE_BONUS_PER_LEVEL.pow(researchLevel(Research.MENU_PRICE))

    /** Dishes added by one tap of the "Cook a dish" button. */
    val tapDishes: Double
        get() = BASE_TAP_DISHES *
            TAP_BONUS_PER_LEVEL.pow(researchLevel(Research.CHEF_SPECIAL)) *
            branchMultiplier

    // ── Waiters ──────────────────────────────────────────────────────────────

    /** How many Waiters levels have been bought. */
    val waitersLevel: Int get() = researchLevel(Research.WAITERS)

    /**
     * Part of newly cooked dishes that waiters sell automatically.
     * 0.0 = no waiters, 1.0 = every Waiters level bought.
     */
    val autoServeFraction: Double
        get() = waitersLevel.toDouble() / Research.WAITERS.maxLevel

    /** The same value as 0..100, for text like "40% auto-serve". */
    val autoServePercent: Int
        get() = (autoServeFraction * 100 + 0.5).toInt()

    /** True at the final level, when waiters can also empty the counter. */
    val fullAutoServe: Boolean get() = waitersLevel >= Research.WAITERS.maxLevel

    // ── Player actions ───────────────────────────────────────────────────────

    /** Money that serving this many dishes would pay right now. */
    fun serveValue(dishesAmount: Double = dishes): Double = dishesAmount * dishPrice

    /** Add one tap's worth of dishes, but never go above the counter capacity. */
    fun tap(): GameState {
        val nextDishes = min(dishes + tapDishes, counterCapacity)
        return if (nextDishes == dishes) this else copy(dishes = nextDishes)
    }

    /**
     * Buy one station.
     *
     * If the station is locked or the player does not have enough money, the
     * same state is returned. This prevents negative money.
     */
    fun buyStation(station: Station): GameState {
        if (!isStationUnlocked(station)) return this
        val price = cost(station)
        if (money < price) return this
        return copy(
            money = money - price,
            stations = stations + (station to count(station) + 1),
        )
    }

    /**
     * Put money into a research project.
     *
     * Only the amount still needed for the next level is accepted, so the player
     * cannot waste money by over-funding. When the full cost is reached, the
     * project level goes up and its partial progress is cleared.
     *
     * @param amount how much the player wants to deposit. It is limited by the
     * remaining cost and by the money the player actually has.
     */
    fun fundResearch(research: Research, amount: Double): GameState {
        if (amount <= 0.0 || money <= 0.0) return this
        if (isResearchMaxed(research)) return this

        val remaining = researchRemaining(research)
        val deposit = min(min(amount, money), remaining)
        if (deposit <= 0.0) return this

        val funded = researchFunded(research) + deposit
        val completed = funded >= researchCost(research) - 0.000_001

        return if (completed) {
            copy(
                money = money - deposit,
                researchProgress = researchProgress - research,
                researchLevels = researchLevels + (research to researchLevel(research) + 1),
            )
        } else {
            copy(
                money = money - deposit,
                researchProgress = researchProgress + (research to funded),
            )
        }
    }

    /**
     * Helper that sells dishes and leaves [remainingDishes] on the counter.
     *
     * This is the only place where money and statistics grow. It creates the new
     * state in one copy() call so each tick allocates less.
     */
    private fun sell(dishesSold: Double, remainingDishes: Double): GameState {
        if (dishesSold <= 0.0) {
            return if (remainingDishes == dishes) this else copy(dishes = remainingDishes)
        }
        val earned = serveValue(dishesSold)
        return copy(
            dishes = remainingDishes,
            money = money + earned,
            runEarned = runEarned + earned,
            lifetimeMoney = lifetimeMoney + earned,
            totalDishesSold = totalDishesSold + dishesSold,
        )
    }

    /** Serve everything on the counter (the button on the Serve page). */
    fun serveAll(): GameState = sell(dishes, 0.0)

    /**
     * Move the game forward by [seconds]. The app calls this every 100 ms.
     *
     * Waiters automatically sell their share of new dishes. At the final level
     * they also empty the counter.
     *
     * If nothing changes, the same GameState is returned. Compose then has no
     * new state to redraw.
     */
    fun tick(seconds: Double): GameState {
        if (seconds <= 0.0) return this

        val cooked = dishesPerSecond * seconds

        if (waitersLevel == 0) {
            val nextDishes = min(dishes + cooked, counterCapacity)
            return if (nextDishes == dishes) this else copy(dishes = nextDishes)
        }

        if (fullAutoServe) {
            if (cooked <= 0.0 && dishes <= 0.0) return this
            return sell(dishes + cooked, 0.0)
        }

        val autoServed = cooked * autoServeFraction
        if (autoServed <= 0.0) {
            // Partial waiters cannot move dishes that are already waiting.
            val nextDishes = min(dishes + cooked, counterCapacity)
            return if (nextDishes == dishes) this else copy(dishes = nextDishes)
        }

        val leftover = cooked - autoServed
        return sell(autoServed, min(dishes + leftover, counterCapacity))
    }

    /**
     * Calculate what happened while the app was closed.
     *
     * Waiters sell their share of the dishes that were cooked while away. The
     * rest fills the counter, and anything that does not fit is lost. At level 5
     * the counter is sold too.
     */
    fun earnOffline(seconds: Double): OfflineResult {
        val away = seconds.coerceIn(0.0, OFFLINE_CAP_SECONDS)
        val cooked = dishesPerSecond * away

        if (fullAutoServe) {
            val sold = dishes + cooked
            return OfflineResult(
                game = sell(sold, 0.0),
                seconds = away,
                moneyEarned = serveValue(sold),
                dishesAdded = 0.0,
            )
        }

        val autoServed = if (waitersLevel > 0) cooked * autoServeFraction else 0.0
        val leftover = cooked - autoServed
        val room = (counterCapacity - dishes).coerceAtLeast(0.0)
        val added = min(leftover, room)
        return OfflineResult(
            game = sell(autoServed, dishes + added),
            seconds = away,
            moneyEarned = serveValue(autoServed),
            dishesAdded = added,
        )
    }

    // ── New branch (prestige) ────────────────────────────────────────────────

    /**
     * Money that must be earned in this run before a new branch is allowed.
     * It grows with [BRANCH_GROWTH], so every branch takes longer than the last.
     */
    val branchRequirement: Double get() =
        BRANCH_BASE_REQUIREMENT * BRANCH_GROWTH.pow(branchLevel)

    /** True when the player has earned enough for the next branch. */
    val canOpenBranch: Boolean get() = runEarned >= branchRequirement

    /**
     * Reset the run and gain one branch level.
     *
     * Lost: money, dishes, stations, research, research progress and this run's
     * earnings. Kept: lifetime money, total dishes sold and the branch level.
     */
    fun openBranch(): GameState {
        if (!canOpenBranch) return this
        return GameState(
            money = STARTING_MONEY * (branchLevel + 2),
            branchLevel = branchLevel + 1,
            lifetimeMoney = lifetimeMoney,
            totalDishesSold = totalDishesSold,
        )
    }
}

/**
 * What happened while the app was closed.
 * The app shows these values in the "Welcome back!" dialog.
 */
data class OfflineResult(
    val game: GameState,
    val seconds: Double,
    val moneyEarned: Double,
    val dishesAdded: Double,
)

// Number suffixes, created once and reused by formatNumber().
private val NUMBER_SUFFIXES = listOf("", "K", "M", "B", "T")

/**
 * Make big numbers easy to read: 1534.0 -> "1.5K", 10.5 -> "10.5".
 * Small numbers keep up to two decimals so bonuses stay visible.
 */
fun formatNumber(amount: Double): String {
    var value = amount
    var index = 0

    // Divide by 1000 until the number is small enough, adding K, M, B or T.
    while (value >= 1000 && index < NUMBER_SUFFIXES.lastIndex) {
        value /= 1000
        index++
    }

    // Numbers below 1000 keep up to two decimals.
    if (index == 0) {
        var whole = value.toLong()
        var hundredths = ((value - whole) * 100 + 0.5).toLong()

        // Rounding 99.9 can become 100 hundredths, so carry it into the whole.
        if (hundredths >= 100) {
            whole += 1
            hundredths = 0
        }

        return when {
            hundredths == 0L -> "$whole"
            hundredths % 10 == 0L -> "$whole.${hundredths / 10}"
            else -> "$whole.${hundredths / 10}${hundredths % 10}"
        }
    }

    // Numbers above 1000 get one decimal, for example "1.5K".
    val tenths = (value * 10).toLong()
    return "${tenths / 10}.${tenths % 10}${NUMBER_SUFFIXES[index]}"
}

/** Add a dollar sign to a formatted number. */
fun formatMoney(amount: Double): String = "$" + formatNumber(amount)

/** Add the word "dishes" after a formatted number. */
fun formatDishes(amount: Double): String = formatNumber(amount) + " dishes"

/** Turn seconds into a short readable time, for example 5400 -> "1h 30m". */
fun formatDuration(seconds: Double): String {
    val totalMinutes = (seconds / 60).toLong().coerceAtLeast(0)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}m"
        else -> "${seconds.toLong().coerceAtLeast(0)}s"
    }
}
