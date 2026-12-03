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
import br.com.pokerai.domain.poker.PokerCard
import br.com.pokerai.domain.poker.PokerDecisionAdvisor
import br.com.pokerai.domain.poker.PokerHandEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PokerAnalysisScreen(modifier: Modifier = Modifier) {
    var heroText by remember { mutableStateOf("As Ah") }
    var boardText by remember { mutableStateOf("2d 7c 9h") }
    var opponentsText by remember { mutableStateOf("1") }
    var potText by remember { mutableStateOf("100") }
    var callText by remember { mutableStateOf("25") }
    var handResult by remember { mutableStateOf("") }
    var adviceResult by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var calculating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun readCards(value: String): List<PokerCard> {
        if (value.isBlank()) return emptyList()
        val tokens = value.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return tokens.map { token ->
            require(token.length in 2..3) { "Use cartas como As, Kh, 10d." }
            val rankToken = token.dropLast(1).uppercase()
            val rank = when (rankToken) {
                "A" -> 14
                "K" -> 13
                "Q" -> 12
                "J" -> 11
                "T", "10" -> 10
                else -> rankToken.toIntOrNull() ?: -1
            }
            PokerCard(rank, token.last().lowercaseChar())
        }
    }

    fun parseAmount(value: String, field: String): Double {
        val parsed = value.trim().replace(",", ".").toDoubleOrNull()
        require(parsed != null && parsed >= 0.0) { "Informe um valor válido para $field." }
        return parsed
    }

    val hero = runCatching { readCards(heroText) }.getOrNull()
    val board = runCatching { readCards(boardText) }.getOrNull()
    val inputsValid = hero != null && hero.size == 2 && board != null && board.size <= 5 &&
        (hero + board).distinct().size == (hero + board).size

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("ANÁLISE E CONSELHO", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(
            "Informe as cartas, adversários, pote atual e quanto falta pagar. O cálculo compara sua equity estimada com o preço do call.",
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
            value = heroText,
            onValueChange = { heroText = it; error = ""; handResult = ""; adviceResult = "" },
            label = { Text("Suas cartas (ex.: As Kh)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = boardText,
            onValueChange = { boardText = it; error = ""; handResult = ""; adviceResult = "" },
            label = { Text("Cartas comunitárias (vazio no pré-flop)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = opponentsText,
            onValueChange = { opponentsText = it.filter(Char::isDigit); adviceResult = "" },
            label = { Text("Adversários ainda na mão (1 a 9)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = potText,
                onValueChange = { potText = it; adviceResult = "" },
                label = { Text("Pote atual (BRL/fichas)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedTextField(
                value = callText,
                onValueChange = { callText = it; adviceResult = "" },
                label = { Text("Valor para pagar") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
        }
        Text(
            "Considere que o pote informado já inclui a aposta do adversário que você precisa pagar.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    runCatching {
                        val h = readCards(heroText)
                        val b = readCards(boardText)
                        PokerHandEvaluator.bestOf(h + b).describe()
                    }.onSuccess { handResult = it; error = "" }
                        .onFailure { error = it.message ?: "Confira as cartas." }
                },
                enabled = inputsValid && (hero!!.size + board!!.size >= 5),
                modifier = Modifier.weight(1f),
            ) { Text("Avaliar mão") }
            Button(
                onClick = {
                    val h = hero ?: return@Button
                    val b = board ?: return@Button
                    val opponents = opponentsText.toIntOrNull()
                    if (opponents == null || opponents !in 1..9) {
                        error = "Informe de 1 a 9 adversários."
                    } else {
                        val amounts = runCatching {
                            parseAmount(potText, "pote") to parseAmount(callText, "valor para pagar")
                        }
                        if (amounts.isFailure) {
                            error = amounts.exceptionOrNull()?.message ?: "Confira os valores."
                        } else {
                            val (pot, call) = amounts.getOrThrow()
                            calculating = true
                            error = ""
                            adviceResult = ""
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.Default) {
                                        PokerDecisionAdvisor.analyze(h, b, opponents, pot, call, 10_000)
                                    }
                                }.onSuccess { advice ->
                                    adviceResult = buildString {
                                        appendLine(advice.recommendation)
                                        appendLine(advice.explanation)
                                        appendLine("Equity estimada: %.1f%%".format(advice.equityPercent))
                                        appendLine("Vitória: %.1f%% • Empate: %.1f%%".format(advice.winPercent, advice.tiePercent))
                                        if (advice.potOddsPercent != null) appendLine("Equity mínima do pote: %.1f%%".format(advice.potOddsPercent))
                                        appendLine("Força atual: §{advice.handDescription}")
                                        append(advice.confidenceNote)
                                    }.replace("§", "$")
                                }.onFailure {
                                    error = it.message ?: "Não foi possível analisar esta situação."
                                }
                                calculating = false
                            }
                        }
                    }
                },
                enabled = inputsValid && !calculating,
                modifier = Modifier.weight(1f),
            ) { Text("Analisar decisão") }
        }
        if (calculating) CircularProgressIndicator()
        if (handResult.isNotBlank() || adviceResult.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (handResult.isNotBlank()) Text("Melhor mão: $handResult", style = MaterialTheme.typography.titleMedium)
                    if (adviceResult.isNotBlank()) Text(adviceResult, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        Text(
            "Ferramenta educativa: a simulação não conhece as cartas reais dos adversários nem todos os fatores de uma mesa. Use somente onde assistência seja permitida; estimativas não garantem resultados financeiros.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
