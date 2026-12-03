package br.com.pokerai.domain.poker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FictitiousPokerTableEngineTest {
    @Test
    fun newHandDealsUniqueCardsAndStartsPreflop() {
        val state = FictitiousPokerTableEngine.newHand(seed = 42)
        val allCards = state.heroCards + state.opponentCards + state.fullBoard
        assertEquals(2, state.heroCards.size)
        assertEquals(2, state.opponentCards.size)
        assertEquals(5, state.fullBoard.size)
        assertEquals(9, allCards.distinct().size)
        assertEquals(PracticeStreet.PREFLOP, state.street)
    }

    @Test
    fun manualCallAdvancesToFlopAndAddsFictitiousChips() {
        val initial = FictitiousPokerTableEngine.newHand(seed = 7)
        val next = FictitiousPokerTableEngine.act(initial, PracticeMove.CHECK_CALL)
        assertEquals(PracticeStreet.FLOP, next.street)
        assertEquals(3, next.visibleBoard.size)
        assertEquals(initial.pot + 40, next.pot)
        assertTrue(next.history.last().contains("Flop"))
    }

    @Test
    fun automaticPlayCanCompleteTheWholeHand() {
        var state = FictitiousPokerTableEngine.newHand(seed = 19)
        repeat(4) {
            if (state.street != PracticeStreet.FINISHED) {
                val move = FictitiousPokerTableEngine.recommendedMove(state)
                state = FictitiousPokerTableEngine.act(state, move, automatic = true)
            }
        }
        assertEquals(PracticeStreet.FINISHED, state.street)
        assertEquals(5, state.visibleBoard.size)
        assertNotEquals(null, state.winner)
    }
}
