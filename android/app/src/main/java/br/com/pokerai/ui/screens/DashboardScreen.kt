package br.com.pokerai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.pokerai.capture.PokerCaptureReadout
import br.com.pokerai.R
import br.com.pokerai.ui.theme.PokerGold

enum class ConnectionState {
    NOT_CONFIGURED,
}

@Composable
fun DashboardScreen(
    connectionState: ConnectionState,
    modifier: Modifier = Modifier,
    captureActive: Boolean = false,
    onStartCapture: () -> Unit = {},
    onStopCapture: () -> Unit = {},
    liveReadout: PokerCaptureReadout = PokerCaptureReadout(),
    onOpenAnalysis: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        ConnectionCard(connectionState)
        CaptureCard(captureActive || liveReadout.active, onStartCapture, onStopCapture)
        LiveReadoutCard(liveReadout, onOpenAnalysis)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MODO DE ESTUDO", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    "A captura autorizada lê textos da mesa e faz uma primeira busca de ranks nas posições das cartas da mesa Brasa. Os naipes e a associação automática dos valores aos jogadores ainda precisam de validação.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Use somente em mesas e plataformas que permitam esse tipo de assistência. Nenhuma jogada é automatizada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ConnectionCard(state: ConnectionState) {
    val (label, indicatorColor) = when (state) {
        ConnectionState.NOT_CONFIGURED -> stringResource(R.string.connection_none) to PokerGold
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.connection_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.size(8.dp))
            Row(
                modifier = Modifier.testTag("connection_indicator"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(indicatorColor))
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun CaptureCard(
    captureActive: Boolean,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("CAPTURA DE TELA", style = MaterialTheme.typography.titleMedium)
            Text(
                if (captureActive) "Captura ativa — o Android está compartilhando a tela mediante sua autorização."
                else "A captura só começa depois que você confirmar a janela de permissão do Android.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (captureActive) {
                OutlinedButton(
                    onClick = onStopCapture,
                    modifier = Modifier.fillMaxWidth().testTag("capture_stop_button"),
                ) { Text(stringResource(R.string.capture_stop)) }
            } else {
                Button(
                    onClick = onStartCapture,
                    modifier = Modifier.fillMaxWidth().testTag("capture_button"),
                ) { Text(stringResource(R.string.capture_start)) }
            }
        }
    }
}


@Composable
private fun LiveReadoutCard(readout: PokerCaptureReadout, onOpenAnalysis: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("LEITURA AO VIVO DA MESA", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                if (readout.active) "Captura autorizada ativa" else "Captura inativa",
                style = MaterialTheme.typography.labelMedium,
            )
            Text(readout.textSummary, style = MaterialTheme.typography.bodyMedium)
            readout.lastError?.let {
                Text("Aviso: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            readout.summary?.let { summary ->
                if (summary.topTexts.isNotEmpty()) {
                    Text("TOPO / POTE", style = MaterialTheme.typography.labelLarge)
                    Text(summary.topTexts.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                }
                if (summary.cardRanks.isNotEmpty()) {
                    Text("CARTAS — PRIMEIRA LEITURA VISUAL", style = MaterialTheme.typography.labelLarge)
                    Text(
                        summary.cardRanks.joinToString("  ·  ") { "${it.slot}: ${it.rank}" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "O app começou a localizar ranks nas áreas calibradas da mesa. O naipe ainda não é confirmado; confira antes de usar na análise.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (summary.centerTexts.isNotEmpty()) {
                    Text("CENTRO DA MESA", style = MaterialTheme.typography.labelLarge)
                    Text(summary.centerTexts.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                }
                if (summary.heroAreaTexts.isNotEmpty()) {
                    Text("SUA REGIÃO / AÇÕES", style = MaterialTheme.typography.labelLarge)
                    Text(summary.heroAreaTexts.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                }
                if (summary.sideSeatTextCandidates.isNotEmpty()) {
                    Text("TEXTOS NOS ASSENTOS LATERAIS", style = MaterialTheme.typography.labelLarge)
                    Text(summary.sideSeatTextCandidates.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                }
                if (summary.observations.isNotEmpty()) {
                    Text("MAPA OCR — POSIÇÃO APROXIMADA", style = MaterialTheme.typography.labelLarge)
                    summary.observations.take(12).forEach { item ->
                        Text(
                            "${item.region} · X ${item.centerXPercent}% / Y ${item.centerYPercent}%\n${item.text}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            } ?: run {
                Text(
                    if (readout.active) "Ainda não apareceu uma leitura utilizável. Deixe a mesa visível e aguarde; se continuar vazio, a captura está ativa, mas o OCR não conseguiu interpretar a tela."
                    else "Inicie a captura com a mesa aberta. A captura ativa, sozinha, ainda não significa que as cartas foram reconhecidas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onOpenAnalysis, modifier = Modifier.fillMaxWidth()) {
                Text("Abrir coach de pôquer")
            }
            Text(
                "A leitura de ranks é experimental e não confirma naipes. Confira manualmente cartas, pote e valor a pagar antes de analisar. Nenhuma ação é automatizada.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
