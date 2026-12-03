package br.com.pokerai.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PokerTableTextParserTest {
    @Test
    fun readsPotActionsAutoCallAndHandCategory() {
        val readout = PokerTableTextParser.parse(
            "POT BRL 1.250,50 | FOLD | CHECK | CALL | RAISE | AUTO CALL | FULL HOUSE",
        )

        assertEquals("1.250,50", readout.potBrl)
        assertTrue(readout.visibleActions.contains("Fold / Desistir"))
        assertTrue(readout.visibleActions.contains("Check / Mesa"))
        assertTrue(readout.visibleActions.contains("Call / Pagar"))
        assertTrue(readout.visibleActions.contains("Aumentar"))
        assertTrue(readout.autoCallOptionVisible)
        assertEquals("FULL HOUSE", readout.handCategory)
    }

    @Test
    fun doesNotInventPotWhenItIsNotVisibleInText() {
        val readout = PokerTableTextParser.parse("Jogador 1 | Jogador 2 | aguardando próxima mão")

        assertEquals(null, readout.potBrl)
        assertTrue(readout.visibleActions.isEmpty())
        assertFalse(readout.autoCallOptionVisible)
    }
}
