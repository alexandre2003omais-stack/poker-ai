package br.com.pokerai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AnalysisEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PokerDatabase : RoomDatabase() {

    abstract fun analysisDao(): AnalysisDao

    companion object {
        const val NAME = "poker_ai.db"

        @Volatile
        private var instance: PokerDatabase? = null

        fun getInstance(context: Context): PokerDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PokerDatabase::class.java,
                    NAME,
                ).build().also { instance = it }
            }
    }
}
