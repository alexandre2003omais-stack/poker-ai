package br.com.pokerai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import br.com.pokerai.domain.poker.PokerEquityCalculator
import br.com.pokerai.domain.poker.PokerHandEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PokerAnalysisScreen(modifier: Modifier = Modifier) {
    var heroText by remember { mutableStateOf("As Ah") }
    var boardText by remember { mutableStateOf("2d 7c 9h") }
    var opponentsText by remember { mutableStateOf("1") }
    var handResult by remember { mutableStateOf("") }
    var equityResult by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var calculating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun readCards(value: String): List<PokerCard> {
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

    val hero = runCatching { readCards(heroText) }.getOrNull()
    val board = runCatching { readCards(boardText) }.getOrNull()
    val inputsValid = hero != null && hero.size == 2 && board != null && board.size <= 5 &&
        (hero + board).distinct().size == (hero + board).size

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("ANÁLISE DE PÔQUER", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text("Digite suas cartas e as cartas comunitárias. Naipes: s = espadas, h = copas, d = ouros, c = paus.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = heroText,
            onValueChange = { heroText = it; error = ""; handResult = ""; equityResult = "" },
            label = { Text("Suas cartas (ex.: As Kh)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = boardText,
            onValueChange = { boardText = it; error = ""; handResult = ""; equityResult = "" },
            label = { Text("Mesa / board (ex.: 2d 7c 9h)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = opponentsText,
            onValueChange = { opponentsText = it.filter(Char::isDigit); equityResult = "" },
            label = { Text("Número de adversários (1 a 9)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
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
                        calculating = true
                        error = ""
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.Default) {
                                    PokerEquityCalculator.calculate(h, b, opponents, 12_000)
                                }
                            }.onSuccess {
                                equityResult = "Equity estimada: %.1f%%\nVitória: %.1f%% • Empate: %.1f%%".format(
                                    it.equityPercent, it.winPercent, it.tiePercent,
                                )
                            }.onFailure {
                                error = it.message ?: "Não foi possível calcular."
                            }
                            calculating = false
                        }
                    }
                },
                enabled = inputsValid && !calculating,
                modifier = Modifier.weight(1f),
            ) { Text("Calcular equity") }
        }
        if (calculating) CircularProgressIndicator()
        if (handResult.isNotBlank() || equityResult.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (handResult.isNotBlank()) Text("Melhor mão: $handResult", style = MaterialTheme.typography.titleMedium)
                    if (equityResult.isNotBlank()) Text(equityResult, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        Text(
            "Estimativa educativa por simulação. Não prevê o resultado real nem garante lucro. Use apenas para estudo ou onde a assistência seja permitida.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
