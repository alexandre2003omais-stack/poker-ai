package br.com.pokerai.data.repository

import br.com.pokerai.data.local.AnalysisDao
import br.com.pokerai.data.local.AnalysisEntity
import br.com.pokerai.data.local.toDomain
import br.com.pokerai.domain.model.AnalysisRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AnalysisRepository(private val dao: AnalysisDao) {

    /** Histórico completo, do mais recente para o mais antigo. */
    val records: Flow<List<AnalysisRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    /**
     * Salva uma análise e devolve o id gerado.
     * Lança IllegalArgumentException se o título estiver vazio.
     */
    suspend fun add(
        title: String,
        summary: String,
        createdAtMillis: Long = System.currentTimeMillis(),
    ): Long {
        require(title.isNotBlank()) { "O título da análise não pode estar vazio." }
        return dao.insert(
            AnalysisEntity(
                createdAtMillis = createdAtMillis,
                title = title.trim(),
                summary = summary.trim(),
            )
        )
    }

    suspend fun get(id: Long): AnalysisRecord? = dao.getById(id)?.toDomain()

    suspend fun remove(id: Long) = dao.deleteById(id)

    suspend fun clear() = dao.deleteAll()
}
