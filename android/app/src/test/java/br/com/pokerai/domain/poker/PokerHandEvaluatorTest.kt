package br.com.pokerai.domain.poker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PokerHandEvaluatorTest {
    private fun c(rank: Int, suit: Char) = PokerCard(rank, suit)

    @Test
    fun detectsRoyalStraightFlush() {
        val value = PokerHandEvaluator.evaluate(
            listOf(c(14, 's'), c(13, 's'), c(12, 's'), c(11, 's'), c(10, 's')),
        )
        assertEquals(HandCategory.STRAIGHT_FLUSH, value.category)
        assertEquals(listOf(14), value.kickers)
    }

    @Test
    fun detectsWheelStraightWithFiveHigh() {
        val value = PokerHandEvaluator.evaluate(
            listOf(c(14, 's'), c(2, 'h'), c(3, 'd'), c(4, 'c'), c(5, 's')),
        )
        assertEquals(HandCategory.STRAIGHT, value.category)
        assertEquals(listOf(5), value.kickers)
    }

    @Test
    fun comparesTwoPairUsingThirdKicker() {
        val stronger = PokerHandEvaluator.evaluate(
            listOf(c(14, 's'), c(14, 'h'), c(8, 'd'), c(8, 'c'), c(13, 's')),
        )
        val weaker = PokerHandEvaluator.evaluate(
            listOf(c(14, 'd'), c(14, 'c'), c(8, 'h'), c(8, 's'), c(12, 's')),
        )
        assertTrue(stronger > weaker)
    }

    @Test
    fun selectsBestFiveFromSevenCards() {
        val value = PokerHandEvaluator.bestOf(
            listOf(c(14, 's'), c(14, 'h'), c(14, 'd'), c(14, 'c'), c(2, 's'), c(3, 'h'), c(4, 'd')),
        )
        assertEquals(HandCategory.FOUR_OF_A_KIND, value.category)
        assertEquals(listOf(14, 4), value.kickers)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateCards() {
        PokerHandEvaluator.bestOf(
            listOf(c(14, 's'), c(14, 's'), c(2, 'd'), c(3, 'c'), c(4, 'h')),
        )
    }

    @Test
    fun equityIsDeterministicForSameSeedAndWithinBounds() {
        val hero = listOf(c(14, 's'), c(14, 'h'))
        val board = listOf(c(2, 'd'), c(7, 'c'), c(9, 'h'))
        val first = PokerEquityCalculator.calculate(hero, board, opponents = 1, trials = 300, seed = 42)
        val second = PokerEquityCalculator.calculate(hero, board, opponents = 1, trials = 300, seed = 42)
        assertEquals(first, second)
        assertTrue(first.equityPercent in 0.0..100.0)
        assertEquals(300, first.trials)
    }
}
