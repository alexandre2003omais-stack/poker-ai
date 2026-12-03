package br.com.pokerai

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import br.com.pokerai.capture.PokerCaptureState
import br.com.pokerai.capture.ScreenCaptureService
import br.com.pokerai.data.local.PokerDatabase
import br.com.pokerai.data.repository.AnalysisRepository
import br.com.pokerai.ui.navigation.PokerNavigation
import br.com.pokerai.ui.theme.PokerAITheme

class MainActivity : ComponentActivity() {
    private var captureActive by mutableStateOf(false)

    private val capturePermission = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_DATA, result.data)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
            captureActive = true
        }
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        capturePermission.launch(manager.createScreenCaptureIntent())
    }

    private fun stopScreenCapture() {
        startService(Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STOP
        })
        captureActive = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = PokerDatabase.getInstance(applicationContext)
        val repository = AnalysisRepository(database.analysisDao())
        setContent {
            PokerAITheme {
                val records by repository.records.collectAsState(initial = emptyList())
                val liveReadout by PokerCaptureState.readout.collectAsState()
                PokerNavigation(
                    records = records,
                    captureActive = captureActive,
                    liveReadout = liveReadout,
                    onStartCapture = ::requestScreenCapture,
                    onStopCapture = ::stopScreenCapture,
                )
            }
        }
    }
}
