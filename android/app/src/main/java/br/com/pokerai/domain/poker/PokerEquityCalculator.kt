package br.com.pokerai.domain.poker

import kotlin.random.Random

data class EquityResult(
    val trials: Int,
    val winPercent: Double,
    val tiePercent: Double,
    val equityPercent: Double,
)

/**
 * Monte Carlo equity for Texas Hold'em. This is an educational estimate,
 * not a promise of outcome or a real-time betting recommendation.
 */
object PokerEquityCalculator {
    fun calculate(
        hero: List<PokerCard>,
        board: List<PokerCard>,
        opponents: Int = 1,
        trials: Int = 20_000,
        seed: Int? = null,
    ): EquityResult {
        require(hero.size == 2) { "Exactly two hole cards are required" }
        require(board.size <= 5) { "The board cannot contain more than five cards" }
        require(opponents in 1..9) { "Opponent count must be between 1 and 9" }
        require(trials > 0) { "Trials must be positive" }
        val known = hero + board
        require(known.distinct().size == known.size) { "Duplicate known cards are not allowed" }

        val random = seed?.let(::Random) ?: Random.Default
        val remaining = PokerCard.standardDeck().filterNot { it in known }
        var wins = 0
        var ties = 0
        var equity = 0.0

        repeat(trials) {
            val draw = remaining.shuffled(random).iterator()
            val completeBoard = board + List(5 - board.size) { draw.next() }
            val heroValue = PokerHandEvaluator.bestOf(hero + completeBoard)
            val opponentValues = List(opponents) {
                PokerHandEvaluator.bestOf(listOf(draw.next(), draw.next()) + completeBoard)
            }
            val bestOpponent = opponentValues.maxOrNull()!!
            when {
                heroValue > bestOpponent -> {
                    wins++
                    equity += 1.0
                }
                heroValue == bestOpponent -> {
                    ties++
                    val tiedPlayers = opponentValues.count { it == heroValue } + 1
                    equity += 1.0 / tiedPlayers
                }
            }
        }

        return EquityResult(
            trials = trials,
            winPercent = wins * 100.0 / trials,
            tiePercent = ties * 100.0 / trials,
            equityPercent = equity * 100.0 / trials,
        )
    }
}
