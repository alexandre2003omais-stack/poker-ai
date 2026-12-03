package br.com.pokerai.capture

import android.media.Image
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

/**
 * On-device OCR for authorized study/replay captures.
 * It extracts visible text only; playing-card artwork needs a separate visual classifier.
 */
class PokerTableTextRecognizer(
    private val onText: (String) -> Unit,
    private val onError: (Exception) -> Unit = {},
) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val processing = AtomicBoolean(false)

    fun process(image: Image) {
        if (!processing.compareAndSet(false, true)) {
            image.close()
            return
        }
        val input = InputImage.fromMediaImage(image, 0)
        recognizer.process(input)
            .addOnSuccessListener { result ->
                val text = result.textBlocks.joinToString(" | ") { it.text.trim() }
                    .filter { it.isNotBlank() }
                if (text.isNotBlank()) onText(text.take(450))
            }
            .addOnFailureListener { error -> onError(error) }
            .addOnCompleteListener {
                image.close()
                processing.set(false)
            }
    }

    fun close() {
        recognizer.close()
    }
}
