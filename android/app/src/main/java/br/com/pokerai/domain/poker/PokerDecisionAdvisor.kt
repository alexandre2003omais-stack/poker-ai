package br.com.pokerai.domain.poker

data class PokerDecisionAdvice(
    val equityPercent: Double,
    val winPercent: Double,
    val tiePercent: Double,
    val potOddsPercent: Double?,
    val recommendation: String,
    val explanation: String,
    val handDescription: String,
    val confidenceNote: String,
)

object PokerDecisionAdvisor {
    fun analyze(
        hero: List<PokerCard>,
        board: List<PokerCard>,
        opponents: Int,
        currentPot: Double,
        amountToCall: Double,
        trials: Int = 10_000,
        seed: Int? = null,
    ): PokerDecisionAdvice {
        require(currentPot >= 0.0) { "O pote não pode ser negativo." }
        require(amountToCall >= 0.0) { "O valor para pagar não pode ser negativo." }
        require(hero.size == 2) { "Informe suas duas cartas." }
        require(opponents in 1..9) { "Informe de 1 a 9 adversários." }
        require((hero + board).distinct().size == hero.size + board.size) {
            "Há cartas repetidas."
        }

        val equity = PokerEquityCalculator.calculate(hero, board, opponents, trials, seed)
        val handDescription = if (board.size >= 3) {
            PokerHandEvaluator.bestOf(hero + board).describe()
        } else {
            "Pré-flop — força estimada pelas simulações"
        }
        val potOdds = if (amountToCall > 0.0) {
            amountToCall / (currentPot + amountToCall) * 100.0
        } else null

        val recommendation: String
        val explanation: String
        if (amountToCall <= 0.0) {
            recommendation = if (equity.equityPercent >= 58.0) "Mão favorável: considere apostar por valor"
            else "Pode dar mesa e controlar o pote"
            explanation = "Não há valor pendente para pagar. A equity estimada contra $opponents adversário(s) é %.1f%%.".format(equity.equityPercent)
        } else {
            val required = potOdds ?: 0.0
            val margin = equity.equityPercent - required
            when {
                margin >= 8.0 -> {
                    recommendation = "Pagar é matematicamente favorável"
                    explanation = "Sua equity estimada supera a equity mínima do pote em %.1f pontos percentuais.".format(margin)
                }
                margin >= 0.0 -> {
                    recommendation = "Pagar é próximo do limite"
                    explanation = "A vantagem estimada é pequena (%.1f pontos). Considere posição, ação anterior e apostas futuras.".format(margin)
                }
                else -> {
                    recommendation = "Desistir tende a ser melhor"
                    explanation = "A equity estimada fica %.1f pontos abaixo do preço exigido pelo pote.".format(-margin)
                }
            }
        }

        return PokerDecisionAdvice(
            equityPercent = equity.equityPercent,
            winPercent = equity.winPercent,
            tiePercent = equity.tiePercent,
            potOddsPercent = potOdds,
            recommendation = recommendation,
            explanation = explanation,
            handDescription = handDescription,
            confidenceNote = "Estimativa Monte Carlo com $trials simulações. Não conhece as cartas reais dos adversários, ranges, posição, histórico de apostas ou tells; não é garantia nem substitui julgamento.",
        )
    }
}
