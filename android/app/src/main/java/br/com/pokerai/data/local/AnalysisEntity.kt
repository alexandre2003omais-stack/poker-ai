package br.com.pokerai.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import br.com.pokerai.domain.model.AnalysisRecord

@Entity(tableName = "analyses")
data class AnalysisEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long,
    val title: String,
    val summary: String,
)

fun AnalysisEntity.toDomain(): AnalysisRecord = AnalysisRecord(
    id = id,
    createdAtMillis = createdAtMillis,
    title = title,
    summary = summary,
)

fun AnalysisRecord.toEntity(): AnalysisEntity = AnalysisEntity(
    id = id,
    createdAtMillis = createdAtMillis,
    title = title,
    summary = summary,
)
