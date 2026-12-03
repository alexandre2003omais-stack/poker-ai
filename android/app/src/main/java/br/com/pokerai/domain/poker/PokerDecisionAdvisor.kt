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
    val riskSummary: String,
    val nextStreetPlan: String,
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
        require(currentPot.isFinite() && currentPot >= 0.0) { "Informe um pote válido e não negativo." }
        require(amountToCall.isFinite() && amountToCall >= 0.0) { "Informe um valor para pagar válido e não negativo." }
        require(hero.size == 2) { "Informe suas duas cartas." }
        require(board.size in listOf(0, 3, 4, 5)) { "A mesa deve ter 0, 3, 4 ou 5 cartas comunitárias." }
        require(opponents in 1..9) { "Informe de 1 a 9 adversários." }
        require(trials in 1..1_000_000) { "Número de simulações inválido." }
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
            recommendation = if (equity.equityPercent >= 58.0) "Cenário-base favorável: considere apostar por valor"
            else "Pode dar mesa e controlar o pote"
            explanation = "Não há valor pendente para pagar. A equity estimada contra $opponents adversário(s) é %.1f%%.".format(equity.equityPercent)
        } else {
            val required = potOdds ?: 0.0
            val margin = equity.equityPercent - required
            when {
                margin >= 8.0 -> {
                    recommendation = "Call favorável no cenário-base"
                    explanation = "Contra mãos aleatórias, sua equity estimada supera o preço do pote em %.1f pontos. Ranges reais mais fortes podem inverter a decisão.".format(margin)
                }
                margin >= 0.0 -> {
                    recommendation = "Call marginal no cenário-base"
                    explanation = "A vantagem estimada é pequena (%.1f pontos). Considere posição, ação anterior e apostas futuras.".format(margin)
                }
                else -> {
                    recommendation = "Fold é a opção mais conservadora"
                    explanation = "Contra mãos aleatórias, a equity estimada fica %.1f pontos abaixo do preço do pote; sem leitura do range, evite tratar isso como certeza.".format(-margin)
                }
            }
        }


        val riskSummary = when {
            amountToCall > 0.0 && (potOdds == null || equity.equityPercent < potOdds) ->
                "Risco alto de pagar caro: a estimativa contra mãos aleatórias não alcança o preço do pote. Uma aposta forte ou um raise atrás pode piorar ainda mais o cenário."
            amountToCall > 0.0 && equity.equityPercent < (potOdds ?: 0.0) + 8.0 ->
                "Risco de decisão marginal: a pequena vantagem pode desaparecer contra um range mais forte. Cuidado com raises, jogadores por agir e apostas grandes em streets futuras."
            board.size >= 3 ->
                "Observe draws de sequência e flush, cartas que completam esses projetos e mudanças de ação. Uma mão feita agora pode perder valor em turns e rivers perigosos."
            else ->
                "Pré-flop, a posição, o tamanho do raise e o perfil de quem entrou na mão mudam bastante a força prática da sua mão."
        }
        val nextStreetPlan = when {
            board.size == 5 ->
                "River: não há mais cartas por vir. Compare o tamanho da aposta com o pote, pense em quais mãos piores pagariam e evite pagar apenas para matar a curiosidade."
            board.size == 4 ->
                "River: antes de pagar ou apostar, reavalie se o turn completou flushes ou sequências. No river, priorize o valor da aposta e o range provável do adversário."
            board.size == 3 ->
                "Turn: observe se a próxima carta completa draws. Se o adversário apostar grande, reavalie a força da sua mão e não se prenda ao dinheiro já investido."
            else ->
                "Flop: após ver três cartas, reavalie sua mão, draws e textura do board. Não continue automaticamente só porque tinha uma mão forte pré-flop."
        }

        return PokerDecisionAdvice(
            equityPercent = equity.equityPercent,
            winPercent = equity.winPercent,
            tiePercent = equity.tiePercent,
            potOddsPercent = potOdds,
            recommendation = recommendation,
            explanation = explanation,
            handDescription = handDescription,
            confidenceNote = "Estimativa Monte Carlo com $trials simulações contra mãos aleatórias. Não modela ranges reais, posição, histórico de apostas ou tells; não é garantia nem substitui julgamento.",
            riskSummary = riskSummary,
            nextStreetPlan = nextStreetPlan,
        )
    }
}
