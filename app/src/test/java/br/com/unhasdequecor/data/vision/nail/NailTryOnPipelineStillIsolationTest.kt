package br.com.unhasdequecor.data.vision.nail

import android.graphics.Bitmap
import br.com.unhasdequecor.data.vision.HandLandmarkProcessor
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NailTryOnPipelineStillIsolationTest {

    @Test
    fun `still detection clears live tracker state before missing-landmark early return`() {
        val landmarkProcessor = mockk<HandLandmarkProcessor>()
        val roiEstimator = mockk<NailRoiEstimator>()
        val segmenter = mockk<NailSegmenter>()
        val colorApplier = mockk<NailColorApplier>()
        val tracker = NailTracker()
        val pipeline = NailTryOnPipeline(
            landmarkProcessor = landmarkProcessor,
            roiEstimator = roiEstimator,
            segmenter = segmenter,
            colorApplier = colorApplier,
            tracker = tracker,
        )

        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        every { landmarkProcessor.detectLandmarksWithOrientationFallback(image) } returns null
        every { landmarkProcessor.detectorFailure } returns null

        val valid = nail(confidence = 0.9f, x = 100f)
        // Below the paintable floor, so Live must recover using temporal state.
        val lowConfidenceLive = nail(confidence = 0.2f, x = 111f)
        // Above the paintable floor, so the first frame after STILL can be
        // accepted directly and prove that no old temporal state remains.
        val firstAfterStill = nail(confidence = 0.4f, x = 111f)

        tracker.stabilize(listOf(valid))
        val liveResult = tracker.stabilize(listOf(lowConfidenceLive))
        assertTrue(liveResult.isNotEmpty())
        assertTrue(tracker.lastPredictionReport.predictionApplied)
        assertEquals(NailPredictionReason.APPLIED, tracker.lastPredictionReport.predictionReason)

        val result = pipeline.detect(image, stabilize = false)

        assertEquals(null, result)

        // After STILL reset, the next Live frame starts from scratch. A
        // paintable frame is accepted as-is instead of using the previous
        // Live velocity/state.
        val afterStill = tracker.stabilize(listOf(firstAfterStill))
        assertEquals(1, afterStill.size)
        assertEquals(111f, afterStill.single().roi.axisToTip.x, 0.001f)
        assertFalse(tracker.lastPredictionReport.predictionApplied)
        assertEquals(NailPredictionReason.STABLE, tracker.lastPredictionReport.predictionReason)
        assertNotNull(afterStill.single())
        verify(exactly = 1) { landmarkProcessor.detectLandmarksWithOrientationFallback(image) }
    }

    private fun nail(confidence: Float, x: Float): DetectedNail {
        val roi = NailRoi(
            finger = Finger.INDEX,
            bounds = ImageCoordinates.PixelRect(x.toInt(), 100, x.toInt() + 20, 140),
            polygon = listOf(
                ImageCoordinates.PixelPoint(x, 100f),
                ImageCoordinates.PixelPoint(x + 20f, 100f),
                ImageCoordinates.PixelPoint(x + 20f, 140f),
            ),
            axisFromDip = ImageCoordinates.PixelPoint(x, 140f),
            axisToTip = ImageCoordinates.PixelPoint(x, 100f),
            lengthPx = 40f,
            widthPx = 20f,
            rotationDegrees = 0f,
            geometricConfidence = 0.95f,
        )
        val mask = NailMask(
            width = 20,
            height = 40,
            alpha = ByteArray(20 * 40) { (-1).toByte() },
            originX = x.toInt(),
            originY = 100,
        )
        return DetectedNail(
            finger = Finger.INDEX,
            roi = roi,
            mask = mask,
            confidence = confidence,
        )
    }
}
