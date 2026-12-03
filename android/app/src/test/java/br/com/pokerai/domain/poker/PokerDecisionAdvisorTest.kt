package br.com.pokerai.domain.poker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PokerDecisionAdvisorTest {
    @Test
    fun computesPotOddsFromCurrentPotAndCallAmount() {
        val advice = PokerDecisionAdvisor.analyze(
            hero = listOf(PokerCard(14, 's'), PokerCard(14, 'h')),
            board = listOf(PokerCard(2, 'd'), PokerCard(7, 'c'), PokerCard(9, 'h')),
            opponents = 1,
            currentPot = 150.0,
            amountToCall = 50.0,
            trials = 500,
            seed = 123,
        )

        assertEquals(25.0, advice.potOddsPercent!!, 0.0001)
        assertTrue(advice.equityPercent in 0.0..100.0)
        assertTrue(advice.recommendation.isNotBlank())
        assertTrue(advice.riskSummary.isNotBlank())
        assertTrue(advice.nextStreetPlan.isNotBlank())
    }

    @Test
    fun noCallMeansNoPotOddsThreshold() {
        val advice = PokerDecisionAdvisor.analyze(
            hero = listOf(PokerCard(14, 's'), PokerCard(13, 's')),
            board = emptyList(),
            opponents = 2,
            currentPot = 40.0,
            amountToCall = 0.0,
            trials = 500,
            seed = 9,
        )

        assertNull(advice.potOddsPercent)
        assertTrue(advice.explanation.contains("Não há valor pendente"))
        assertTrue(advice.riskSummary.isNotBlank())
        assertTrue(advice.nextStreetPlan.contains("Flop"))
    }

    @Test
    fun rejectsIncompleteCommunityBoard() {
        val error = runCatching {
            PokerDecisionAdvisor.analyze(
                hero = listOf(PokerCard(14, 's'), PokerCard(13, 's')),
                board = listOf(PokerCard(2, 'd'), PokerCard(7, 'c')),
                opponents = 1,
                currentPot = 20.0,
                amountToCall = 5.0,
                trials = 100,
                seed = 1,
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("0, 3, 4 ou 5"))
    }

    @Test
    fun rejectsNonFinitePotValues() {
        val error = runCatching {
            PokerDecisionAdvisor.analyze(
                hero = listOf(PokerCard(14, 's'), PokerCard(13, 's')),
                board = emptyList(),
                opponents = 1,
                currentPot = Double.NaN,
                amountToCall = 5.0,
                trials = 100,
                seed = 1,
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }

}
