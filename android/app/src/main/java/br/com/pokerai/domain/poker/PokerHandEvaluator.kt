package br.com.pokerai.domain.poker

data class PokerCard(val rank: Int, val suit: Char) {
    init {
        require(rank in 2..14) { "Rank must be between 2 and 14" }
        require(suit in "shdc") { "Suit must be s, h, d or c" }
    }

    override fun toString(): String = "${rankLabel(rank)}$suit"

    companion object {
        fun rankLabel(rank: Int): String = when (rank) {
            14 -> "A"
            13 -> "K"
            12 -> "Q"
            11 -> "J"
            else -> rank.toString()
        }

        fun standardDeck(): List<PokerCard> =
            "shdc".flatMap { suit -> (2..14).map { rank -> PokerCard(rank, suit) } }
    }
}

enum class HandCategory(val strength: Int, val label: String) {
    HIGH_CARD(0, "Carta alta"),
    ONE_PAIR(1, "Um par"),
    TWO_PAIR(2, "Dois pares"),
    THREE_OF_A_KIND(3, "Trinca"),
    STRAIGHT(4, "Sequência"),
    FLUSH(5, "Flush"),
    FULL_HOUSE(6, "Full house"),
    FOUR_OF_A_KIND(7, "Quadra"),
    STRAIGHT_FLUSH(8, "Straight flush"),
}

data class HandValue(
    val category: HandCategory,
    val kickers: List<Int>,
) : Comparable<HandValue> {
    override fun compareTo(other: HandValue): Int {
        val categoryCompare = category.strength.compareTo(other.category.strength)
        if (categoryCompare != 0) return categoryCompare
        for (i in 0 until maxOf(kickers.size, other.kickers.size)) {
            val a = kickers.getOrElse(i) { 0 }
            val b = other.kickers.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    fun describe(): String = "${category.label} — ${kickers.joinToString("-") { PokerCard.rankLabel(it) }}"
}

object PokerHandEvaluator {
    fun evaluate(cards: List<PokerCard>): HandValue {
        require(cards.size == 5) { "Exactly five cards are required" }
        require(cards.distinct().size == 5) { "Duplicate cards are not allowed" }

        val ranks = cards.map { it.rank }.sortedDescending()
        val groups = ranks.groupingBy { it }.eachCount()
            .entries.sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenByDescending { it.key })
        val flush = cards.map { it.suit }.distinct().size == 1
        val straightHigh = straightHigh(ranks)

        if (flush && straightHigh != null) return HandValue(HandCategory.STRAIGHT_FLUSH, listOf(straightHigh))
        if (groups[0].value == 4) return HandValue(HandCategory.FOUR_OF_A_KIND, listOf(groups[0].key, groups[1].key))
        if (groups[0].value == 3 && groups[1].value == 2) {
            return HandValue(HandCategory.FULL_HOUSE, listOf(groups[0].key, groups[1].key))
        }
        if (flush) return HandValue(HandCategory.FLUSH, ranks)
        if (straightHigh != null) return HandValue(HandCategory.STRAIGHT, listOf(straightHigh))
        if (groups[0].value == 3) {
            return HandValue(HandCategory.THREE_OF_A_KIND, listOf(groups[0].key) + groups.drop(1).map { it.key }.sortedDescending())
        }
        if (groups[0].value == 2 && groups[1].value == 2) {
            val pairs = groups.filter { it.value == 2 }.map { it.key }.sortedDescending()
            return HandValue(HandCategory.TWO_PAIR, pairs + groups.first { it.value == 1 }.key)
        }
        if (groups[0].value == 2) {
            return HandValue(HandCategory.ONE_PAIR, listOf(groups[0].key) + groups.filter { it.value == 1 }.map { it.key }.sortedDescending())
        }
        return HandValue(HandCategory.HIGH_CARD, ranks)
    }

    fun bestOf(cards: List<PokerCard>): HandValue {
        require(cards.size in 5..7) { "Hold'em evaluation requires five to seven cards" }
        require(cards.distinct().size == cards.size) { "Duplicate cards are not allowed" }
        return combinations(cards, 5).map(::evaluate).maxOrNull()!!
    }

    private fun straightHigh(sortedRanks: List<Int>): Int? {
        val unique = sortedRanks.distinct().sortedDescending()
        if (unique.size != 5) return null
        if (unique[0] - unique[4] == 4) return unique[0]
        return if (unique == listOf(14, 5, 4, 3, 2)) 5 else null
    }

    private fun combinations(cards: List<PokerCard>, size: Int): List<List<PokerCard>> {
        val result = mutableListOf<List<PokerCard>>()
        fun choose(start: Int, selected: MutableList<PokerCard>) {
            if (selected.size == size) {
                result += selected.toList()
                return
            }
            for (i in start..cards.size - (size - selected.size)) {
                selected += cards[i]
                choose(i + 1, selected)
                selected.removeAt(selected.lastIndex)
            }
        }
        choose(0, mutableListOf())
        return result
    }
}
