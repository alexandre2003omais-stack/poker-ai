package br.com.pokerai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.pokerai.domain.poker.BotAction
import br.com.pokerai.domain.poker.FictitiousPokerTableEngine
import br.com.pokerai.domain.poker.FictitiousTableState
import br.com.pokerai.domain.poker.PracticeMove
import br.com.pokerai.domain.poker.PracticeStreet
import br.com.pokerai.domain.poker.PokerPracticeEngine
import br.com.pokerai.domain.poker.SimulatedHand
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PokerSimulatorScreen(modifier: Modifier = Modifier) {
    var hand by remember { mutableStateOf<SimulatedHand?>(null) }
    var handsPlayed by remember { mutableIntStateOf(0) }
    var table by remember { mutableStateOf(FictitiousPokerTableEngine.newHand()) }
    var autoPlaying by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun performMove(move: PracticeMove) {
        table = FictitiousPokerTableEngine.act(table, move)
    }

    fun startAutomaticHand() {
        if (table.street == PracticeStreet.FINISHED || autoPlaying) return
        scope.launch {
            autoPlaying = true
            try {
                repeat(4) {
                    val current = table
                    if (current.street != PracticeStreet.FINISHED) {
                        val move = FictitiousPokerTableEngine.recommendedMove(current)
                        table = FictitiousPokerTableEngine.act(current, move, automatic = true)
                        delay(550)
                    }
                }
            } finally {
                autoPlaying = false
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("MESA DE TREINO FICTÍCIA", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                "Aqui o POKER AI pode acionar as próprias opções da mesa de teste: Fold, Check/Call, Aumentar e All-in. Esses comandos ficam dentro deste simulador e usam somente fichas fictícias.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        item {
            FictitiousTableCard(
                state = table,
                autoPlaying = autoPlaying,
                onNewHand = { table = FictitiousPokerTableEngine.newHand() },
                onMove = ::performMove,
                onAutoPlay = ::startAutomaticHand,
            )
        }
        item {
            Text("SIMULADOR DE ADVERSÁRIOS", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                "Os bots jogam uma mão completa entre si, para testar o motor e visualizar decisões.",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { hand = PokerPracticeEngine.playHand(); handsPlayed++ },
                    modifier = Modifier.weight(1f),
                ) { Text("Jogar uma mão") }
                Button(
                    onClick = {
                        repeat(10) { hand = PokerPracticeEngine.playHand(); handsPlayed++ }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Simular 10") }
            }
            Text("Mãos simuladas nesta sessão: $handsPlayed", style = MaterialTheme.typography.labelLarge)
        }
        hand?.let { result ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MESA: ${result.board.joinToString("  ")}", style = MaterialTheme.typography.titleMedium)
                        Text("Pote fictício: ${result.pot} fichas", style = MaterialTheme.typography.bodyMedium)
                        Text(result.summary, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            items(result.players) { player ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(player.name, style = MaterialTheme.typography.titleMedium)
                        Text("Cartas: ${player.holeCards.joinToString("  ")}")
                        Text(
                            "Decisão: " + when (player.action) {
                                BotAction.FOLD -> "Fold"
                                BotAction.CHECK_CALL -> "Check / Call"
                                BotAction.RAISE -> "Raise"
                            },
                        )
                        Text("Mão: ${player.hand?.describe() ?: "Saiu da mão"}")
                        if (player.chipsWon > 0) Text("Ganhou ${player.chipsWon} fichas fictícias")
                    }
                }
            }
        }
        item {
            Text(
                "A estratégia automática é didática e simplificada. Serve para testar os comandos e estudar mãos; não é uma estratégia profissional.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FictitiousTableCard(
    state: FictitiousTableState,
    autoPlaying: Boolean,
    onNewHand: () -> Unit,
    onMove: (PracticeMove) -> Unit,
    onAutoPlay: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("MESA LOCAL • SEM DINHEIRO REAL", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text("Fase: ${state.street.label}", style = MaterialTheme.typography.titleMedium)
            Text("Suas cartas: ${state.heroCards.joinToString("  ")}", style = MaterialTheme.typography.titleLarge)
            Text(
                "Mesa: " + if (state.visibleBoard.isEmpty()) "Ainda sem cartas comunitárias"
                else state.visibleBoard.joinToString("  "),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pote: ${state.pot}", style = MaterialTheme.typography.titleSmall)
                Text("Sua pilha: ${state.heroStack}", style = MaterialTheme.typography.titleSmall)
            }
            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            if (state.street != PracticeStreet.FINISHED) {
                Text("Escolha sua ação:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onMove(PracticeMove.FOLD) }, enabled = !autoPlaying, modifier = Modifier.weight(1f)) {
                        Text("Fold")
                    }
                    OutlinedButton(onClick = { onMove(PracticeMove.CHECK_CALL) }, enabled = !autoPlaying, modifier = Modifier.weight(1f)) {
                        Text("Call")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onMove(PracticeMove.RAISE) }, enabled = !autoPlaying, modifier = Modifier.weight(1f)) {
                        Text("Aumentar")
                    }
                    OutlinedButton(onClick = { onMove(PracticeMove.ALL_IN) }, enabled = !autoPlaying, modifier = Modifier.weight(1f)) {
                        Text("All-in")
                    }
                }
            } else {
                Text("Cartas do adversário: ${state.opponentCards.joinToString("  ")}", style = MaterialTheme.typography.bodyMedium)
                Text("Resultado: ${state.winner ?: "—"}", style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onNewHand, enabled = !autoPlaying, modifier = Modifier.weight(1f)) {
                    Text("Nova mão")
                }
                Button(
                    onClick = onAutoPlay,
                    enabled = state.street != PracticeStreet.FINISHED && !autoPlaying,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (autoPlaying) "Jogando..." else "Jogar automático")
                }
            }
            if (autoPlaying) Text("Modo automático ativo somente nesta mesa fictícia.", style = MaterialTheme.typography.bodySmall)
            Text("Histórico da mão", style = MaterialTheme.typography.labelLarge)
            state.history.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
