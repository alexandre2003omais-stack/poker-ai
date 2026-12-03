package br.com.pokerai.capture

data class PokerTableTextBlock(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)

data class PokerTableTextObservation(
    val text: String,
    val centerXPercent: Int,
    val centerYPercent: Int,
    val region: String,
)

data class PokerTableTextSnapshot(
    val widthPx: Int,
    val heightPx: Int,
    val blocks: List<PokerTableTextBlock>,
)

data class PokerTableLayoutSummary(
    val potBrl: String?,
    val topTexts: List<String>,
    val centerTexts: List<String>,
    val heroAreaTexts: List<String>,
    val actionLabels: Set<String>,
    val sideSeatTextCandidates: List<String>,
    val observations: List<PokerTableTextObservation> = emptyList(),
) {
    fun summary(): String {
        val parts = mutableListOf<String>()
        parts += "Pote no topo: " + (potBrl?.let { "R$ $it" } ?: "não identificado")
        if (sideSeatTextCandidates.isNotEmpty()) {
            parts += "Textos nas laterais: ${sideSeatTextCandidates.size}"
        }
        if (heroAreaTexts.isNotEmpty()) parts += "Área inferior: ${heroAreaTexts.take(3).joinToString(" / ")}"
        if (actionLabels.isNotEmpty()) parts += "Ações inferiores: ${actionLabels.joinToString(", ")}"
        if (centerTexts.isNotEmpty()) parts += "Centro: ${centerTexts.take(3).joinToString(" / ")}"
        return parts.joinToString(" • ")
    }
}

/**
 * Groups OCR lines by normalized screen position. Coordinates are observations only:
 * they are not confirmed seats, cards, player identities or chip stacks.
 */
object PokerTableLayoutAnalyzer {
    fun analyze(snapshot: PokerTableTextSnapshot): PokerTableLayoutSummary {
        require(snapshot.widthPx > 0 && snapshot.heightPx > 0)
        val width = snapshot.widthPx.toFloat()
        val height = snapshot.heightPx.toFloat()
        fun cx(block: PokerTableTextBlock) = (block.left + block.right) / 2f / width
        fun cy(block: PokerTableTextBlock) = (block.top + block.bottom) / 2f / height
        val blocks = snapshot.blocks.filter { it.text.isNotBlank() }

        fun region(block: PokerTableTextBlock): String = when {
            cy(block) <= 0.22f -> "Topo / pote"
            cy(block) >= 0.72f && cx(block) in 0.18f..0.82f -> "Sua região / ações"
            cy(block) in 0.22f..0.72f && cx(block) in 0.18f..0.82f -> "Centro da mesa"
            cy(block) in 0.16f..0.82f && (cx(block) <= 0.18f || cx(block) >= 0.82f) -> "Assento lateral candidato"
            else -> "Outra região"
        }

        val top = blocks.filter { cy(it) <= 0.22f }
        val center = blocks.filter { cy(it) in 0.22f..0.72f && cx(it) in 0.18f..0.82f }
        val hero = blocks.filter { cy(it) >= 0.72f && cx(it) in 0.18f..0.82f }
        val sides = blocks.filter {
            cy(it) in 0.16f..0.82f && (cx(it) <= 0.18f || cx(it) >= 0.82f)
        }
        val actions = linkedSetOf<String>()
        (hero + blocks.filter { cy(it) >= 0.65f }).forEach { block ->
            val parsed = PokerTableTextParser.parse(block.text)
            actions += parsed.visibleActions
        }
        val pot = PokerTableTextParser.parse(top.joinToString(" ") { it.text }).potBrl
        val observations = blocks.take(30).map { block ->
            PokerTableTextObservation(
                text = block.text,
                centerXPercent = (cx(block) * 100).toInt().coerceIn(0, 100),
                centerYPercent = (cy(block) * 100).toInt().coerceIn(0, 100),
                region = region(block),
            )
        }

        return PokerTableLayoutSummary(
            potBrl = pot,
            topTexts = top.map { it.text },
            centerTexts = center.map { it.text },
            heroAreaTexts = hero.map { it.text },
            actionLabels = actions,
            sideSeatTextCandidates = sides.map { it.text }.distinct().take(10),
            observations = observations,
        )
    }
}
