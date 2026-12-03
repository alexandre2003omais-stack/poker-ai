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

data class PokerCardRankObservation(
    val slot: String,
    val rank: String,
    val rawText: String,
    val centerXPercent: Int,
    val centerYPercent: Int,
)

data class PokerMoneyObservation(
    val rawText: String,
    val amount: String,
    val centerXPercent: Int,
    val centerYPercent: Int,
    val region: String,
    val isPotCandidate: Boolean,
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
    val cardRanks: List<PokerCardRankObservation> = emptyList(),
    val moneyObservations: List<PokerMoneyObservation> = emptyList(),
) {
    fun summary(): String {
        val parts = mutableListOf<String>()
        parts += "Pote no topo: " + (potBrl?.let { "R$ $it" } ?: "não identificado")
        if (cardRanks.isNotEmpty()) {
            parts += "Ranks de cartas lidos: " + cardRanks.joinToString(" ") { "${it.slot}=${it.rank}" }
        }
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
 * Groups OCR lines by normalized screen position and makes a conservative first
 * pass at card ranks in the Brasa card slots. Suits are intentionally not guessed.
 */
object PokerTableLayoutAnalyzer {
    private val rankPattern = Regex("""^(10|[2-9]|[AJQKT])$""", RegexOption.IGNORE_CASE)

    fun analyze(snapshot: PokerTableTextSnapshot): PokerTableLayoutSummary {
        require(snapshot.widthPx > 0 && snapshot.heightPx > 0)
        val width = snapshot.widthPx.toFloat()
        val height = snapshot.heightPx.toFloat()
        fun cx(block: PokerTableTextBlock) = (block.left + block.right) / 2f / width
        fun cy(block: PokerTableTextBlock) = (block.top + block.bottom) / 2f / height
        val blocks = snapshot.blocks.filter { it.text.isNotBlank() }

        fun region(block: PokerTableTextBlock): String = when {
            cy(block) <= 0.22f -> "Topo / informações da mesa"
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
            actions += PokerTableTextParser.parse(block.text).visibleActions
        }
        // Brasa places the pot label in the middle of the felt, not in the header.
        // Only a line explicitly containing POT/POTE is promoted to a pot candidate.
        val parsedBlocks = blocks.map { block -> block to PokerTableTextParser.parse(block.text) }
        val pot = parsedBlocks.firstOrNull { (_, parsed) -> parsed.potBrl != null }?.second?.potBrl
            ?: PokerTableTextParser.parse(top.joinToString(" ") { it.text }).potBrl
        val moneyObservations = parsedBlocks.flatMap { (block, parsed) ->
            parsed.brlAmounts.map { amount ->
                PokerMoneyObservation(
                    rawText = block.text,
                    amount = amount,
                    centerXPercent = (cx(block) * 100).toInt().coerceIn(0, 100),
                    centerYPercent = (cy(block) * 100).toInt().coerceIn(0, 100),
                    region = region(block),
                    isPotCandidate = parsed.potBrl != null,
                )
            }
        }.distinctBy { listOf(it.rawText, it.centerXPercent, it.centerYPercent) }.take(24)
        val observations = blocks.take(30).map { block ->
            PokerTableTextObservation(
                text = block.text,
                centerXPercent = (cx(block) * 100).toInt().coerceIn(0, 100),
                centerYPercent = (cy(block) * 100).toInt().coerceIn(0, 100),
                region = region(block),
            )
        }

        val cardRegions = PokerCardRegionPlanner.portraitCandidates(snapshot.widthPx, snapshot.heightPx)
        val cardRanks = cardRegions.mapNotNull { slot ->
            val candidates = blocks.mapNotNull { block ->
                val x = cx(block)
                val y = cy(block)
                if (x !in slot.left..slot.right || y !in slot.top..slot.bottom) return@mapNotNull null
                val normalized = block.text.trim()
                    .uppercase()
                    .replace(Regex("""[^A-Z0-9]"""), "")
                val rank = rankPattern.matchEntire(normalized)?.groupValues?.get(1)
                    ?: return@mapNotNull null
                PokerCardRankObservation(
                    slot = slot.slot,
                    rank = rank,
                    rawText = block.text,
                    centerXPercent = (x * 100).toInt().coerceIn(0, 100),
                    centerYPercent = (y * 100).toInt().coerceIn(0, 100),
                )
            }
            candidates.singleOrNull()
        }

        return PokerTableLayoutSummary(
            potBrl = pot,
            topTexts = top.map { it.text },
            centerTexts = center.map { it.text },
            heroAreaTexts = hero.map { it.text },
            actionLabels = actions,
            sideSeatTextCandidates = sides.map { it.text }.distinct().take(10),
            observations = observations,
            cardRanks = cardRanks,
            moneyObservations = moneyObservations,
        )
    }
}
