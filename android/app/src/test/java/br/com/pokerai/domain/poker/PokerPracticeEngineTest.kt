package br.com.pokerai.domain.poker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PokerPracticeEngineTest {
    @Test
    fun simulatedHandHasFiveBoardCardsAndAtLeastOneWinner() {
        val result = PokerPracticeEngine.playHand(seed = 1234, playerCount = 4)
        assertEquals(5, result.board.size)
        assertEquals(4, result.players.size)
        assertTrue(result.winners.isNotEmpty())
        assertTrue(result.players.any { it.action != BotAction.FOLD })
    }

    @Test
    fun sameSeedProducesSamePracticeHand() {
        assertEquals(
            PokerPracticeEngine.playHand(seed = 77),
            PokerPracticeEngine.playHand(seed = 77),
        )
    }
}
