package br.com.pokerai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import br.com.pokerai.data.local.PokerDatabase
import br.com.pokerai.data.repository.AnalysisRepository
import br.com.pokerai.ui.navigation.PokerNavigation
import br.com.pokerai.ui.theme.PokerAITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = PokerDatabase.getInstance(applicationContext)
        val repository = AnalysisRepository(database.analysisDao())
        setContent {
            PokerAITheme {
                val records by repository.records.collectAsState(initial = emptyList())
                PokerNavigation(records = records)
            }
        }
    }
}