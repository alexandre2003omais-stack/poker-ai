package br.com.pokerai.capture

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PokerCaptureReadout(
    val active: Boolean = false,
    val summary: PokerTableLayoutSummary? = null,
    val textSummary: String = "Aguardando autorização para capturar a tela.",
    val lastError: String? = null,
)

object PokerCaptureState {
    private val mutableReadout = MutableStateFlow(PokerCaptureReadout())
    val readout: StateFlow<PokerCaptureReadout> = mutableReadout.asStateFlow()

    fun setActive(active: Boolean) {
        mutableReadout.value = mutableReadout.value.copy(
            active = active,
            textSummary = if (active) "Captura ativa. Procurando informações da mesa..."
            else "Captura parada.",
            lastError = null,
        )
    }

    fun updateText(summary: String) {
        mutableReadout.value = mutableReadout.value.copy(textSummary = summary, lastError = null)
    }

    fun updateLayout(summary: PokerTableLayoutSummary) {
        mutableReadout.value = mutableReadout.value.copy(
            summary = summary,
            textSummary = summary.summary(),
            lastError = null,
        )
    }

    fun setError(message: String) {
        mutableReadout.value = mutableReadout.value.copy(lastError = message)
    }
}
