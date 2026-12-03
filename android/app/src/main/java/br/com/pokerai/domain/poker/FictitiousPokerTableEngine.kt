package br.com.pokerai.domain.poker

import kotlin.random.Random

enum class PracticeStreet(val label: String) {
    PREFLOP("Pré-flop"), FLOP("Flop"), TURN("Turn"), RIVER("River"), FINISHED("Mão encerrada")
}

enum class PracticeMove(val label: String) {
    FOLD("Fold"), CHECK_CALL("Check / Call"), RAISE("Aumentar"), ALL_IN("All-in")
}

data class FictitiousTableState(
    val heroCards: List<PokerCard>,
    val opponentCards: List<PokerCard>,
    val fullBoard: List<PokerCard>,
    val visibleBoard: List<PokerCard>,
    val street: PracticeStreet,
    val pot: Int,
    val heroStack: Int,
    val opponentStack: Int,
    val history: List<String>,
    val message: String,
    val winner: String? = null,
)

/** Local practice table: no external application is clicked or controlled. */
object FictitiousPokerTableEngine {
    fun newHand(seed: Int? = null): FictitiousTableState {
        val random = seed?.let(::Random) ?: Random.Default
        val deck = PokerCard.standardDeck().shuffled(random)
        return FictitiousTableState(
            heroCards = deck.take(2),
            opponentCards = deck.drop(2).take(2),
            fullBoard = deck.drop(4).take(5),
            visibleBoard = emptyList(),
            street = PracticeStreet.PREFLOP,
            pot = 30,
            heroStack = 1_000,
            opponentStack = 1_000,
            history = listOf("Nova mão distribuída. Blinds fictícios: 10 / 20."),
            message = "Sua vez no pré-flop. Escolha uma ação ou deixe o POKER AI jogar esta mão.",
        )
    }

    fun recommendedMove(state: FictitiousTableState): PracticeMove {
        require(state.street != PracticeStreet.FINISHED) { "A mão já terminou." }
        if (state.street == PracticeStreet.PREFLOP) {
            val ranks = state.heroCards.map { it.rank }.sortedDescending()
            val pair = ranks[0] == ranks[1]
            val suited = state.heroCards[0].suit == state.heroCards[1].suit
            return when {
                pair && ranks[0] >= 9 -> PracticeMove.RAISE
                ranks[0] == 14 && ranks[1] >= 11 -> PracticeMove.RAISE
                pair || ranks[0] >= 13 -> PracticeMove.CHECK_CALL
                suited && ranks[0] >= 11 && ranks[1] >= 8 -> PracticeMove.CHECK_CALL
                else -> PracticeMove.FOLD
            }
        }
        val value = PokerHandEvaluator.bestOf(state.heroCards + state.visibleBoard)
        return when {
            value.category.strength >= HandCategory.TWO_PAIR.strength -> PracticeMove.RAISE
            value.category.strength >= HandCategory.ONE_PAIR.strength -> PracticeMove.CHECK_CALL
            state.heroCards.any { it.rank >= 13 } -> PracticeMove.CHECK_CALL
            else -> PracticeMove.FOLD
        }
    }

    fun act(
        state: FictitiousTableState,
        move: PracticeMove,
        automatic: Boolean = false,
    ): FictitiousTableState {
        require(state.street != PracticeStreet.FINISHED) { "A mão já terminou." }
        val mode = if (automatic) "POKER AI automático" else "Você"
        if (move == PracticeMove.FOLD) {
            return state.copy(
                street = PracticeStreet.FINISHED,
                winner = "Adversário",
                history = state.history + "$mode: Fold.",
                message = "Você desistiu da mão. O adversário levou o pote fictício.",
            )
        }

        val requested = when (move) {
            PracticeMove.CHECK_CALL -> 20
            PracticeMove.RAISE -> 40
            PracticeMove.ALL_IN -> state.heroStack
            PracticeMove.FOLD -> 0
        }
        val heroPaid = requested.coerceAtMost(state.heroStack)
        val opponentPaid = heroPaid.coerceAtMost(state.opponentStack)
        val newPot = state.pot + heroPaid + opponentPaid
        val moveLog = "$mode: ${move.label} ($heroPaid fichas). Adversário acompanhou com $opponentPaid."
        val newHistory = state.history + moveLog
        val newHeroStack = state.heroStack - heroPaid
        val newOpponentStack = state.opponentStack - opponentPaid

        if (move == PracticeMove.ALL_IN || state.street == PracticeStreet.RIVER ||
            newHeroStack == 0 || newOpponentStack == 0
        ) {
            return showdown(state.copy(
                pot = newPot,
                heroStack = newHeroStack,
                opponentStack = newOpponentStack,
                history = newHistory,
                visibleBoard = state.fullBoard,
                street = PracticeStreet.FINISHED,
            ))
        }

        val nextStreet = when (state.street) {
            PracticeStreet.PREFLOP -> PracticeStreet.FLOP
            PracticeStreet.FLOP -> PracticeStreet.TURN
            PracticeStreet.TURN -> PracticeStreet.RIVER
            PracticeStreet.RIVER, PracticeStreet.FINISHED -> PracticeStreet.FINISHED
        }
        val visibleCount = when (nextStreet) {
            PracticeStreet.FLOP -> 3
            PracticeStreet.TURN -> 4
            PracticeStreet.RIVER, PracticeStreet.FINISHED -> 5
            PracticeStreet.PREFLOP -> 0
        }
        return state.copy(
            visibleBoard = state.fullBoard.take(visibleCount),
            street = nextStreet,
            pot = newPot,
            heroStack = newHeroStack,
            opponentStack = newOpponentStack,
            history = newHistory + "Mesa avançou para ${nextStreet.label}.",
            message = "Agora é ${nextStreet.label}. Escolha a próxima ação.",
        )
    }

    private fun showdown(state: FictitiousTableState): FictitiousTableState {
        val heroValue = PokerHandEvaluator.bestOf(state.heroCards + state.fullBoard)
        val opponentValue = PokerHandEvaluator.bestOf(state.opponentCards + state.fullBoard)
        val winner = when {
            heroValue > opponentValue -> "Você"
            heroValue < opponentValue -> "Adversário"
            else -> "Empate"
        }
        val message = when (winner) {
            "Você" -> "Você venceu com ${heroValue.describe()}! Pote fictício: ${state.pot} fichas."
            "Adversário" -> "O adversário venceu com ${opponentValue.describe()}. Pote fictício: ${state.pot} fichas."
            else -> "Empate! ${heroValue.describe()}. O pote fictício foi dividido."
        }
        return state.copy(
            visibleBoard = state.fullBoard,
            street = PracticeStreet.FINISHED,
            winner = winner,
            history = state.history + "Showdown: você ${heroValue.describe()} | adversário ${opponentValue.describe()}.",
            message = message,
        )
    }
}
