package br.com.pokerai.capture

/**
 * Screen-space candidates for a common portrait poker-table layout.
 *
 * These are crop hints only. They are NOT detected cards and must never be
 * passed to the decision advisor as identified ranks or suits. Real card
 * recognition requires calibration against the poker site's own card artwork.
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
     * Returns likely board (five) and hero (two) card crop locations.
     * Coordinates are normalized to the full captured frame.
     *
     * Layouts vary by platform, orientation and table theme. Callers must treat
     * these regions as low-confidence candidates until calibrated.
     */
    fun portraitCandidates(widthPx: Int, heightPx: Int): List<NormalizedCardRegion> {
        require(widthPx > 0 && heightPx > 0)
        require(heightPx >= widthPx) {
            "Portrait candidate layout is not suitable for a landscape capture"
        }

        val regions = mutableListOf<NormalizedCardRegion>()
        val boardWidth = 0.105f
        val boardGap = 0.012f
        val boardTotal = boardWidth * 5 + boardGap * 4
        val boardStart = (1f - boardTotal) / 2f
        repeat(5) { index ->
            val left = boardStart + index * (boardWidth + boardGap)
            regions += NormalizedCardRegion(
                slot = "board_${index + 1}",
                left = left,
                top = 0.405f,
                right = left + boardWidth,
                bottom = 0.555f,
            )
        }

        val heroWidth = 0.13f
        val heroGap = 0.025f
        val heroTotal = heroWidth * 2 + heroGap
        val heroStart = (1f - heroTotal) / 2f
        repeat(2) { index ->
            val left = heroStart + index * (heroWidth + heroGap)
            regions += NormalizedCardRegion(
                slot = "hero_${index + 1}",
                left = left,
                top = 0.755f,
                right = left + heroWidth,
                bottom = 0.925f,
            )
        }
        return regions
    }
}
