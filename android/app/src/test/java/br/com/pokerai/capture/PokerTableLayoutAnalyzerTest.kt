package br.com.pokerai.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PokerTableLayoutAnalyzerTest {
    @Test
    fun groupsTopPotBottomActionsAndSideSeatCandidates() {
        val snapshot = PokerTableTextSnapshot(
            widthPx = 1_000,
            heightPx = 2_000,
            blocks = listOf(
                PokerTableTextBlock("POT BRL 125,50", 350, 40, 650, 100),
                PokerTableTextBlock("Mesa central", 350, 800, 650, 900),
                PokerTableTextBlock("Jogador lateral BRL 80", 10, 850, 190, 920),
                PokerTableTextBlock("Seu nome BRL 200", 350, 1_550, 650, 1_620),
                PokerTableTextBlock("FOLD", 50, 1_800, 180, 1_880),
                PokerTableTextBlock("CALL", 400, 1_800, 600, 1_880),
            ),
        )

        val result = PokerTableLayoutAnalyzer.analyze(snapshot)

        assertEquals("125,50", result.potBrl)
        assertTrue(result.centerTexts.contains("Mesa central"))
        assertTrue(result.heroAreaTexts.contains("Seu nome BRL 200"))
        assertTrue(result.actionLabels.contains("Fold / Desistir"))
        assertTrue(result.actionLabels.contains("Call / Pagar"))
        assertEquals(1, result.sideSeatTextCandidates.size)
        assertEquals("Topo / pote", result.observations.first().region)
        assertEquals(17, result.observations.first().centerXPercent)
        assertTrue(result.observations.any { it.region == "Assento lateral candidato" })
        assertTrue(result.observations.any { it.region == "Sua região / ações" })
    }
}
