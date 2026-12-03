package br.com.pokerai.domain.poker

import kotlin.random.Random

enum class BotAction { FOLD, CHECK_CALL, RAISE }

data class SimulatedPlayer(
    val name: String,
    val holeCards: List<PokerCard>,
    val action: BotAction,
    val hand: HandValue?,
    val chipsWon: Int,
)

data class SimulatedHand(
    val board: List<PokerCard>,
    val players: List<SimulatedPlayer>,
    val winners: List<String>,
    val pot: Int,
    val summary: String,
)

/**
 * Fully local practice table. It never connects to another app or sends input to a poker platform.
 * Bot decisions use a transparent beginner-level heuristic and showdown uses the real hand evaluator.
 */
object PokerPracticeEngine {
    fun playHand(seed: Int? = null, playerCount: Int = 3): SimulatedHand {
        require(playerCount in 2..6)
        val random = seed?.let(::Random) ?: Random.Default
        val deck = PokerCard.standardDeck().shuffled(random).toMutableList()
        val names = listOf("Bot Alfa", "Bot Beta", "Bot Gama", "Bot Delta", "Bot Épsilon", "Bot Zeta")
        val holes = List(playerCount) { listOf(deck.removeAt(0), deck.removeAt(0)) }
        val board = List(5) { deck.removeAt(0) }
        val actions = holes.map { cards -> decide(cards, random) }.toMutableList()
        if (actions.all { it == BotAction.FOLD }) {
            val strongest = holes.indices.maxBy { strength(holes[it]) }
            actions[strongest] = BotAction.CHECK_CALL
        }
        val active = holes.indices.filter { actions[it] != BotAction.FOLD }
        val values = active.associateWith { PokerHandEvaluator.bestOf(holes[it] + board) }
        val best = values.values.maxOrNull()!!
        val winnerIndexes = values.filterValues { it == best }.keys.toList()
        val pot = playerCount * 20 + actions.count { it == BotAction.RAISE } * 30
        val share = pot / winnerIndexes.size
        val players = holes.indices.map { i ->
            SimulatedPlayer(
                name = names[i],
                holeCards = holes[i],
                action = actions[i],
                hand = values[i],
                chipsWon = if (i in winnerIndexes) share else 0,
            )
        }
        val winnerNames = winnerIndexes.map { names[it] }
        val summary = if (winnerNames.size == 1) {
            "${winnerNames.first()} venceu com ${best.describe()}."
        } else {
            "Pote dividido entre ${winnerNames.joinToString()} com ${best.describe()}."
        }
        return SimulatedHand(board, players, winnerNames, pot, summary)
    }

    private fun decide(cards: List<PokerCard>, random: Random): BotAction {
        val score = strength(cards)
        return when {
            score >= 0.78 && random.nextDouble() < 0.72 -> BotAction.RAISE
            score >= 0.42 || random.nextDouble() < 0.12 -> BotAction.CHECK_CALL
            else -> BotAction.FOLD
        }
    }

    private fun strength(cards: List<PokerCard>): Double {
        val ranks = cards.map { it.rank }.sortedDescending()
        val pair = ranks[0] == ranks[1]
        val suited = cards[0].suit == cards[1].suit
        val gap = ranks[0] - ranks[1]
        var score = (ranks[0] + ranks[1]) / 30.0
        if (pair) score += 0.42
        if (suited) score += 0.08
        if (gap == 1) score += 0.06
        if (ranks[0] == 14) score += 0.10
        if (ranks[0] >= 12 && ranks[1] >= 10) score += 0.08
        return score.coerceIn(0.0, 1.0)
    }
}
