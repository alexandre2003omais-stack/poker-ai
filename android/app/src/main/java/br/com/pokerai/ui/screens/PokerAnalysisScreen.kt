package br.com.pokerai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.pokerai.capture.PokerCaptureReadout
import br.com.pokerai.domain.poker.PokerCard
import br.com.pokerai.domain.poker.PokerDecisionAdvice
import br.com.pokerai.domain.poker.PokerDecisionAdvisor
import br.com.pokerai.domain.poker.PokerHandEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PokerAnalysisScreen(
    modifier: Modifier = Modifier,
    captureReadout: PokerCaptureReadout = PokerCaptureReadout(),
) {
    var heroText by remember { mutableStateOf("") }
    var boardText by remember { mutableStateOf("") }
    var opponentsText by remember { mutableStateOf("1") }
    var potText by remember { mutableStateOf("") }
    var callText by remember { mutableStateOf("") }
    var handResult by remember { mutableStateOf("") }
    var advice by remember { mutableStateOf<PokerDecisionAdvice?>(null) }
    var error by remember { mutableStateOf("") }
    var calculating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun readCards(value: String): List<PokerCard> {
        if (value.isBlank()) return emptyList()
        val tokens = value.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return tokens.map { token ->
            require(token.length in 2..3) { "Use cartas como As, Kh ou 10d." }
            val rankToken = token.dropLast(1).uppercase()
            val rank = when (rankToken) {
                "A" -> 14
                "K" -> 13
                "Q" -> 12
                "J" -> 11
                "T", "10" -> 10
                else -> rankToken.toIntOrNull() ?: -1
            }
            require(rank in 2..14) { "Carta inválida: $token." }
            val suit = token.last().lowercaseChar()
            require(suit in listOf('s', 'h', 'd', 'c')) { "Naipe inválido em $token. Use s, h, d ou c." }
            PokerCard(rank, suit)
        }
    }

    fun parseAmount(value: String, field: String): Double {
        val parsed = value.trim().replace(",", ".").toDoubleOrNull()
        require(parsed != null && parsed.isFinite() && parsed >= 0.0) { "Informe um valor válido para $field." }
        return parsed
    }

    val hero = runCatching { readCards(heroText) }.getOrNull()
    val board = runCatching { readCards(boardText) }.getOrNull()
    val inputsValid = hero != null && hero.size == 2 && board != null && board.size in listOf(0, 3, 4, 5) &&
        (hero + board).distinct().size == (hero + board).size

    fun addConfirmedRank(slot: String, detectedRank: String, suit: Char) {
        val rank = if (detectedRank.equals("T", ignoreCase = true)) "10" else detectedRank.uppercase()
        val token = "$rank$suit"
        if (slot.startsWith("hero_")) {
            val current = heroText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (current.none { it.equals(token, ignoreCase = true) }) heroText = (current + token).joinToString(" ")
        } else {
            val current = boardText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (current.none { it.equals(token, ignoreCase = true) }) boardText = (current + token).joinToString(" ")
        }
        error = ""
        handResult = ""
        advice = null
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("COACH DE PÔQUER", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(
            "A ideia é receber uma orientação clara: pagar, desistir ou dar mesa — com os números e o motivo.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("IMPORTANTE SOBRE A CAPTURA", style = MaterialTheme.typography.titleSmall)
                Text(
                    "A captura pode localizar alguns ranks e textos da mesa. Ela ainda não confirma naipes nem identifica com segurança pote, stacks, posições ou quem fez cada aposta. Confirme as cartas e informe os valores manualmente; dados incertos nunca devem alimentar uma recomendação.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }


        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DADOS RECEBIDOS DA CAPTURA", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (captureReadout.active) "Captura ativa — contexto recebido em tempo real."
                    else "Última leitura disponível — a captura está parada.",
                    style = MaterialTheme.typography.bodySmall,
                )
                val ranks = captureReadout.summary?.cardRanks.orEmpty()
                if (ranks.isNotEmpty()) {
                    Text("Ranks encontrados (ainda sem naipes):", style = MaterialTheme.typography.labelMedium)
                    Text(
                        ranks.joinToString("  •  ") { "${it.slot}: ${it.rank}" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "Confirme visualmente o naipe antes de adicionar. A leitura fornece apenas o rank; ela não escolhe o naipe por você.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    ranks.forEach { observation ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(observation.slot.replace("_", " ").uppercase(), style = MaterialTheme.typography.labelMedium)
                                Text(observation.rank, style = MaterialTheme.typography.titleMedium)
                            }
                            listOf('s' to "♠", 'h' to "♥", 'd' to "♦", 'c' to "♣").forEach { (suit, symbol) ->
                                Button(
                                    onClick = { addConfirmedRank(observation.slot, observation.rank, suit) },
                                ) { Text(symbol) }
                            }
                        }
                    }
                    Text(
                        "Os ranks confirmados são adicionados aos campos de cartas. Confira a ordem das comunitárias e corrija qualquer leitura errada antes de analisar.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Text("Nenhum rank de carta foi confirmado pela leitura atual. Não vamos inventar cartas.", style = MaterialTheme.typography.bodySmall)
                }
                captureReadout.summary?.let { summary ->
                    summary.potBrl?.let { detectedPot ->
                        Text("Texto possivelmente identificado como pote: $detectedPot (sem unidade confirmada) — confira na mesa antes de usar.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (summary.moneyObservations.isNotEmpty()) {
                        Text("Valores encontrados na tela (posição aproximada):", style = MaterialTheme.typography.labelMedium)
                        summary.moneyObservations.take(12).forEach { money ->
                            val label = if (money.isPotCandidate) "POTE — conferir" else "Valor — origem não confirmada"
                            Text(
                                "$label: BRL ${money.amount} • ${money.region} (${money.centerXPercent}%, ${money.centerYPercent}%)",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Text(
                            "Os valores são transcrições do OCR. O app ainda não associa automaticamente cada valor a um jogador ou aposta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (summary.actionLabels.isNotEmpty()) {
                        Text("Ações visíveis: ${summary.actionLabels.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (summary.topTexts.isNotEmpty()) {
                        Text("Textos no topo: ${summary.topTexts.distinct().take(6).joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (summary.centerTexts.isNotEmpty()) {
                        Text("Textos no centro: ${summary.centerTexts.distinct().take(6).joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (summary.heroAreaTexts.isNotEmpty()) {
                        Text("Sua região / ações: ${summary.heroAreaTexts.distinct().take(6).joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (summary.sideSeatTextCandidates.isNotEmpty()) {
                        Text("Textos próximos aos assentos (sem atribuição confirmada): ${summary.sideSeatTextCandidates.distinct().take(8).joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (summary.observations.isNotEmpty()) {
                        Text("Leitura por posição na tela:", style = MaterialTheme.typography.labelMedium)
                        summary.observations.take(12).forEach { item ->
                            Text("${item.region} — ${item.text} (${item.centerXPercent}%, ${item.centerYPercent}%)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                captureReadout.lastError?.let { Text("Falha na leitura: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        }

        Text("1. Suas cartas e a mesa", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = heroText,
            onValueChange = { heroText = it; error = ""; handResult = ""; advice = null },
            label = { Text("Suas 2 cartas (ex.: As Kh)") },
            supportingText = { Text("s = espadas • h = copas • d = ouros • c = paus") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = boardText,
            onValueChange = { boardText = it; error = ""; handResult = ""; advice = null },
            label = { Text("Mesa / comunitárias (ex.: 2d 7c 9h)") },
            supportingText = { Text("Pré-flop: deixe vazio. Flop: 3 cartas. Turn: 4. River: 5.") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        Text("2. Situação da mão", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = opponentsText,
            onValueChange = { opponentsText = it.filter(Char::isDigit); advice = null },
            label = { Text("Quantos adversários continuam na mão?") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = potText,
                onValueChange = { potText = it; advice = null },
                label = { Text("Tamanho do pote") },
                supportingText = { Text("Antes do seu call") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedTextField(
                value = callText,
                onValueChange = { callText = it; advice = null },
                label = { Text("Quanto precisa pagar?") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
        }
        Text(
            "Use sempre a mesma unidade: fichas ou reais. Exemplo: pote 100 e call 25.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    runCatching {
                        val h = readCards(heroText)
                        val b = readCards(boardText)
                        require(h.size == 2) { "Informe exatamente suas duas cartas." }
                        require(b.size in listOf(0, 3, 4, 5)) { "A mesa deve ter 0 cartas (pré-flop), 3 (flop), 4 (turn) ou 5 (river)." }
                        require((h + b).distinct().size == h.size + b.size) { "Há cartas repetidas." }
                        require(h.size + b.size >= 5) { "Para avaliar a mão, informe pelo menos o flop." }
                        PokerHandEvaluator.bestOf(h + b).describe()
                    }.onSuccess { handResult = it; error = "" }
                        .onFailure { error = it.message ?: "Confira as cartas." }
                },
                enabled = inputsValid && (hero!!.size + board!!.size >= 5),
                modifier = Modifier.weight(1f),
            ) { Text("Ver minha mão") }
            Button(
                onClick = {
                    val h = hero ?: return@Button
                    val b = board ?: return@Button
                    val opponents = opponentsText.toIntOrNull()
                    val parsed = runCatching {
                        require(h.size == 2) { "Informe suas duas cartas." }
                        require(b.size in listOf(0, 3, 4, 5)) { "A mesa deve ter 0, 3, 4 ou 5 cartas comunitárias." }
                        require(opponents != null && opponents in 1..9) { "Informe de 1 a 9 adversários." }
                        require((h + b).distinct().size == h.size + b.size) { "Há cartas repetidas." }
                        parseAmount(potText, "pote") to parseAmount(callText, "valor para pagar")
                    }
                    if (parsed.isFailure) {
                        error = parsed.exceptionOrNull()?.message ?: "Confira os dados."
                    } else {
                        val (pot, call) = parsed.getOrThrow()
                        calculating = true
                        error = ""
                        advice = null
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.Default) {
                                    PokerDecisionAdvisor.analyze(h, b, opponents!!, pot, call, 10_000)
                                }
                            }.onSuccess { advice = it }
                                .onFailure { error = it.message ?: "Não foi possível analisar esta situação." }
                            calculating = false
                        }
                    }
                },
                enabled = inputsValid && !calculating && potText.isNotBlank() && callText.isNotBlank(),
                modifier = Modifier.weight(1f),
            ) { Text("O que devo fazer?") }
        }

        if (calculating) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator()
                Text("Analisando milhares de cenários...")
            }
        }

        if (handResult.isNotBlank()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Sua mão agora", style = MaterialTheme.typography.titleSmall)
                    Text(handResult, style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        advice?.let { result ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ORIENTAÇÃO DO COACH", style = MaterialTheme.typography.labelLarge)
                    Text(result.recommendation, style = MaterialTheme.typography.headlineSmall)
                    Text(result.explanation, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("RISCO DA DECISÃO", style = MaterialTheme.typography.titleMedium)
                    Text(result.riskSummary, style = MaterialTheme.typography.bodyMedium)
                    Text("PLANO PARA A PRÓXIMA STREET", style = MaterialTheme.typography.titleMedium)
                    Text(result.nextStreetPlan, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Os números por trás da decisão", style = MaterialTheme.typography.titleMedium)
                    MetricLine("Sua equity estimada", "%.1f%%".format(result.equityPercent))
                    MetricLine("Chance de vencer", "%.1f%%".format(result.winPercent))
                    MetricLine("Chance de empatar", "%.1f%%".format(result.tiePercent))
                    result.potOddsPercent?.let { MetricLine("Equity mínima para pagar", "%.1f%%".format(it)) }
                    MetricLine("Sua mão neste momento", result.handDescription)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Como pensar como um jogador melhor", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            result.potOddsPercent == null -> "Sem aposta para pagar, pense em quais mãos piores podem continuar pagando uma aposta sua. Se poucas mãos piores pagam, controlar o pote pode ser melhor."
                            result.equityPercent > result.potOddsPercent + 8 -> "O preço do call parece bom pela simulação. Antes de pagar, confira se há aumento possível atrás de você e se a estimativa combina com a ação do adversário."
                            result.equityPercent >= result.potOddsPercent -> "Você está perto do limite matemático. Posição, tamanho das apostas e perfil do adversário podem mudar a decisão; evite se comprometer com uma mão marginal."
                            else -> "A simulação indica que o preço está caro. Não pague só por curiosidade ou porque já colocou fichas no pote. Desistir preserva suas fichas para uma situação melhor."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Amostra: 10.000 simulações. " + result.confidenceNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        Text(
            "Limite atual: o coach estima sua equity contra mãos aleatórias. Ainda não considera ranges reais, posição, histórico de apostas ou leitura dos adversários. Use apenas em mesas onde ferramentas de assistência são permitidas; nenhuma recomendação garante lucro.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MetricLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}
