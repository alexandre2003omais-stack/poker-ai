package br.com.pokerai.domain.model

/**
 * Registro de uma análise salva no histórico.
 * Na Fase 1 serve apenas ao histórico; os campos de análise
 * (cartas, equidade, pot odds) entram nas fases 4 e 5.
 */
data class AnalysisRecord(
    val id: Long,
    val createdAtMillis: Long,
    val title: String,
    val summary: String,
)
