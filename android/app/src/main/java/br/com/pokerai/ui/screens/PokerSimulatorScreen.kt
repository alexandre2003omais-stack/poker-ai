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
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.pokerai.domain.poker.BotAction
import br.com.pokerai.domain.poker.PokerPracticeEngine
import br.com.pokerai.domain.poker.SimulatedHand

@Composable
fun PokerSimulatorScreen(modifier: Modifier = Modifier) {
    var hand by remember { mutableStateOf<SimulatedHand?>(null) }
    var handsPlayed by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("MESA DE TESTE AUTOMÁTICA", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(
            "Os bots jogam uma mão completa dentro do POKER AI. Nenhum aplicativo externo é controlado e nenhuma aposta real é feita.",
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
        hand?.let { result ->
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
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        } ?: Text("Toque em “Jogar uma mão” para ver os bots tomando decisões e disputando o pote.")
        Text(
            "Este simulador usa uma estratégia didática simplificada. Ele serve para testar o motor e estudar decisões; não representa uma estratégia profissional nem joga por você em sites.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
