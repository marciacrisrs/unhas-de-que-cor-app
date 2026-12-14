package br.com.unhasdequecor.data.vision

import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Roda o MediaPipe de verdade numa mão de exemplo do app.
 *
 * O CI também roda este teste contra o build de release (R8), porque foi lá
 * que a detecção quebrou sem nenhum teste perceber.
 */
@RunWith(AndroidJUnit4::class)
class HandDetectorSmokeTest {
    @Test
    fun detectaMaoNaAmostraEmbutida() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = context.assets.open(SAMPLE).use { BitmapFactory.decodeStream(it) }
        val detector = MediaPipeHandNailDetector(context)

        val result = detector.detectLandmarksWithOrientationFallback(bitmap)

        detector.detectorFailure?.let { throw AssertionError("MediaPipe falhou", it) }
        assertNotNull("Nenhuma mão detectada em $SAMPLE", result)
    }

    private companion object {
        const val SAMPLE = "hand_samples/hand_sample_clara_vermelho.webp"
    }
}
