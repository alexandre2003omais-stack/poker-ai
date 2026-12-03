package br.com.pokerai.capture

import android.media.Image
import android.os.SystemClock
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

/**
 * On-device OCR for user-authorized study captures.
 * Emits text and normalized screen coordinates; it does not guess card identities.
 */
class PokerTableTextRecognizer(
    private val onText: (String) -> Unit,
    private val onError: (Exception) -> Unit = {},
    private val onSnapshot: (PokerTableTextSnapshot) -> Unit = {},
) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val processing = AtomicBoolean(false)
    @Volatile private var lastProcessAt = 0L

    fun process(image: Image) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastProcessAt < 700L || !processing.compareAndSet(false, true)) {
            image.close()
            return
        }
        lastProcessAt = now
        val input = try {
            InputImage.fromMediaImage(image, 0)
        } catch (error: Exception) {
            image.close()
            processing.set(false)
            onError(error)
            return
        }

        recognizer.process(input)
            .addOnSuccessListener { result ->
                val text = result.textBlocks.joinToString(" | ") { it.text.trim() }.trim()
                if (text.isNotBlank()) onText(text.take(450))

                val blocks = result.textBlocks.flatMap { textBlock ->
                    textBlock.lines.mapNotNull { line ->
                        val bounds = line.boundingBox ?: return@mapNotNull null
                        PokerTableTextBlock(
                            text = line.text.trim(),
                            left = bounds.left,
                            top = bounds.top,
                            right = bounds.right,
                            bottom = bounds.bottom,
                        )
                    }
                }
                onSnapshot(PokerTableTextSnapshot(image.width, image.height, blocks))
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
