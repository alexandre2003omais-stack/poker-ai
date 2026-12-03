package br.com.pokerai.capture

/**
 * Calibrated crop hints for the portrait Brasa Poker layout seen in the
 * supplied screenshots. These are screen regions, not proof that a card exists.
 */
data class NormalizedCardRegion(
    val slot: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    init {
        require(left in 0f..1f && top in 0f..1f)
        require(right in 0f..1f && bottom in 0f..1f)
        require(left < right && top < bottom)
    }
}

object PokerCardRegionPlanner {
    /**
     * Five centered community-card slots and two hero-card slots.
     * The three-card flop occupies the middle three board slots.
     */
    fun portraitCandidates(widthPx: Int, heightPx: Int): List<NormalizedCardRegion> {
        require(widthPx > 0 && heightPx > 0)
        require(heightPx >= widthPx) {
            "Brasa portrait calibration is not suitable for a landscape capture"
        }

        val regions = mutableListOf<NormalizedCardRegion>()
        val boardWidth = 0.076f
        val boardGap = 0.012f
        val boardTotal = boardWidth * 5 + boardGap * 4
        val boardStart = (1f - boardTotal) / 2f
        repeat(5) { index ->
            val left = boardStart + index * (boardWidth + boardGap)
            regions += NormalizedCardRegion(
                slot = "board_${index + 1}",
                left = left,
                top = 0.435f,
                right = left + boardWidth,
                bottom = 0.515f,
            )
        }

        // Brasa displays the player's two hole cards near the lower-right edge
        // of the table, above the "SUA MÃO" label.
        regions += NormalizedCardRegion("hero_1", 0.565f, 0.675f, 0.680f, 0.785f)
        regions += NormalizedCardRegion("hero_2", 0.680f, 0.675f, 0.795f, 0.785f)
        return regions
    }
}
