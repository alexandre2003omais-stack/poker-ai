package br.com.pokerai.capture

/**
 * First-pass semantic parser for visible poker-table labels.
 * It deliberately reports only text-backed findings; it does not guess card identities
 * or assign money values to particular seats without spatial OCR information.
 */
data class PokerTableReadout(
    val potBrl: String?,
    val brlAmounts: List<String>,
    val visibleActions: Set<String>,
    val autoCallOptionVisible: Boolean,
    val handCategory: String?,
    val rawText: String,
) {
    fun summary(): String {
        val parts = mutableListOf<String>()
        parts += "Pote: " + (potBrl?.let { "R$ $it" } ?: "não identificado")
        if (brlAmounts.isNotEmpty()) parts += "Valores BRL vistos: " + brlAmounts.take(4).joinToString(", ")
        if (visibleActions.isNotEmpty()) parts += "Ações: " + visibleActions.joinToString(", ")
        if (autoCallOptionVisible) parts += "Opção de pagar automaticamente visível"
        if (handCategory != null) parts += "Sua mão: $handCategory"
        return parts.joinToString(" • ")
    }
}

object PokerTableTextParser {
    private val amountPattern = Regex("""(?:R\$\s*)?([0-9]{1,3}(?:\.[0-9]{3})*(?:,[0-9]{1,2})?|[0-9]+(?:,[0-9]{1,2})?)""")
    private val potPattern = Regex("""(?:POT|POTE)\s*(?:BRL)?\s*[:\-]?\s*(?:R\$\s*)?([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)
    private val brlPattern = Regex("""BRL\s*[:\-]?\s*(?:R\$\s*)?([0-9][0-9.,]*)|R\$\s*([0-9][0-9.,]*)""", RegexOption.IGNORE_CASE)

    fun parse(text: String): PokerTableReadout {
        val normalized = text
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
        val upper = normalized.uppercase()

        val pot = potPattern.find(normalized)?.groupValues?.getOrNull(1)
        val amounts = brlPattern.findAll(normalized).mapNotNull { match ->
            match.groupValues.drop(1).firstOrNull { it.isNotBlank() }
        }.distinct().toList()

        val actions = linkedSetOf<String>()
        if (containsAny(upper, "FOLD", "DESISTIR", "PASSAR")) actions += "Fold / Desistir"
        if (containsAny(upper, "CHECK", "MESA")) actions += "Check / Mesa"
        if (containsAny(upper, "CALL", "PAGAR")) actions += "Call / Pagar"
        if (containsAny(upper, "RAISE", "AUMENTAR")) actions += "Aumentar"
        if (containsAny(upper, "ALL IN", "ALL-IN", "ALLIN")) actions += "All-in"

        val autoCall = containsAny(
            upper,
            "PAGAR QUALQUER VALOR",
            "CALL ANY",
            "AUTO CALL",
            "AUTO-CALL",
            "CALL AUTOMATICO",
            "PAGAR AUTOMATICAMENTE",
        )

        val handCategory = listOf(
            "STRAIGHT FLUSH", "ROYAL FLUSH", "FULL HOUSE", "CARTA ALTA",
            "DOIS PARES", "UM PAR", "TRINCA", "SEQUENCIA", "SEQUÊNCIA",
            "FLUSH", "QUADRA",
        ).firstOrNull { upper.contains(it) }

        return PokerTableReadout(
            potBrl = pot,
            brlAmounts = amounts,
            visibleActions = actions,
            autoCallOptionVisible = autoCall,
            handCategory = handCategory,
            rawText = normalized.take(450),
        )
    }

    private fun containsAny(text: String, vararg terms: String): Boolean =
        terms.any { text.contains(it) }
}
