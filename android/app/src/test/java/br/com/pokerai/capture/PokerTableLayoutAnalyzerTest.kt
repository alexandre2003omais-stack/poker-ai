package br.com.pokerai.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PokerTableLayoutAnalyzerTest {
    @Test
    fun recognizesOnlyRanksInsideBrasaHeroAndBoardCardSlots() {
        val snapshot = PokerTableTextSnapshot(
            widthPx = 1_000,
            heightPx = 2_000,
            blocks = listOf(
                PokerTableTextBlock("6", 315, 930, 333, 970),
                PokerTableTextBlock("8", 402, 930, 420, 970),
                PokerTableTextBlock("A", 490, 930, 508, 970),
                PokerTableTextBlock("A", 610, 1_430, 630, 1_470),
                PokerTableTextBlock("J", 725, 1_430, 745, 1_470),
                PokerTableTextBlock("BRL 5,00", 700, 1_100, 790, 1_140),
            ),
        )

        val result = PokerTableLayoutAnalyzer.analyze(snapshot)

        assertEquals(
            listOf("board_1" to "6", "board_2" to "8", "board_3" to "A", "hero_1" to "A", "hero_2" to "J"),
            result.cardRanks.map { it.slot to it.rank },
        )
    }

    @Test
    fun detectsPotLabelInCenterAndKeepsMoneyCoordinates() {
        val snapshot = PokerTableTextSnapshot(
            widthPx = 1_000,
            heightPx = 2_000,
            blocks = listOf(
                PokerTableTextBlock("Pote BRL 5.580,00", 350, 1_000, 650, 1_060),
                PokerTableTextBlock("BRL 1.265,00", 520, 1_350, 680, 1_390),
                PokerTableTextBlock("BRL 500,00", 20, 1_000, 180, 1_060),
            ),
        )

        val result = PokerTableLayoutAnalyzer.analyze(snapshot)

        assertEquals("5.580,00", result.potBrl)
        assertTrue(result.moneyObservations.any { it.isPotCandidate && it.amount == "5.580,00" })
        assertTrue(result.moneyObservations.any { it.amount == "1.265,00" && it.centerXPercent in 50..70 })
        assertTrue(result.moneyObservations.any { it.amount == "500,00" && it.region == "Assento lateral candidato" })
    }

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
        assertEquals("Topo / informações da mesa", result.observations.first().region)
        assertEquals(50, result.observations.first().centerXPercent)
        assertTrue(result.observations.any { it.region == "Assento lateral candidato" })
        assertTrue(result.observations.any { it.region == "Sua região / ações" })
    }
}
