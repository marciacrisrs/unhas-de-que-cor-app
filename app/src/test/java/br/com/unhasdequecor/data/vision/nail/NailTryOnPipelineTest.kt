package br.com.unhasdequecor.data.vision.nail

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import br.com.unhasdequecor.data.vision.HandLandmarkProcessor
import br.com.unhasdequecor.data.vision.HandLandmarks
import br.com.unhasdequecor.data.vision.OrientedHandLandmarks
import br.com.unhasdequecor.data.vision.nail.ImageCoordinates.NormPoint
import br.com.unhasdequecor.data.vision.nail.ImageCoordinates.PixelPoint
import br.com.unhasdequecor.data.vision.nail.ImageCoordinates.PixelRect
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class NailTryOnPipelineTest {

    private val landmarkProcessor = mockk<HandLandmarkProcessor>()
    private val roiEstimator = mockk<NailRoiEstimator>()
    private val segmenter = mockk<NailSegmenter>()
    private val colorApplier = mockk<NailColorApplier>()
    private val tracker = NailTracker()

    private val pipeline = NailTryOnPipeline(
        landmarkProcessor = landmarkProcessor,
        roiEstimator = roiEstimator,
        segmenter = segmenter,
        colorApplier = colorApplier,
        tracker = tracker,
    )

    @Test
    fun `process returns null when landmarks are missing`() {
        val image = mockk<Bitmap>(relaxed = true)
        every { landmarkProcessor.detectLandmarksWithOrientationFallback(image) } returns null
        every { landmarkProcessor.detectorFailure } returns null

        val result = pipeline.process(image, Color.Red)

        assertThat(result).isNull()
        verify(exactly = 0) { colorApplier.apply(any(), any(), any()) }
    }

    @Test
    fun `detector failure is reported apart from a photo without a hand`() {
        val image = mockk<Bitmap>(relaxed = true)
        every { landmarkProcessor.detectLandmarksWithOrientationFallback(image) } returns null
        every { landmarkProcessor.detectorFailure } returns IllegalStateException("init")

        assertThat(pipeline.detect(image)).isNull()
        assertThat(pipeline.detectorUnavailable()).isTrue()
    }

    @Test
    fun `process paints nails when segmentation succeeds`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val painted = mockk<Bitmap>(relaxed = true)
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)

        val roi = NailRoi(
            finger = Finger.MIDDLE,
            bounds = PixelRect(left = 90, top = 40, right = 110, bottom = 80),
            polygon = listOf(
                PixelPoint(90f, 40f),
                PixelPoint(110f, 40f),
                PixelPoint(110f, 80f),
                PixelPoint(90f, 80f),
            ),
            axisFromDip = PixelPoint(100f, 70f),
            axisToTip = PixelPoint(100f, 45f),
            lengthPx = 40f,
            widthPx = 20f,
            rotationDegrees = 0f,
            geometricConfidence = 0.9f,
        )
        every { roiEstimator.estimateAll(landmarks) } returns listOf(roi)

        val mask = NailMask(
            width = 20,
            height = 40,
            alpha = ByteArray(20 * 40) { 255.toByte() },
            originX = 90,
            originY = 40,
        )
        every { segmenter.segment(image, roi) } returns mask
        every { colorApplier.apply(image, any(), Color.Red) } returns painted

        val result = pipeline.process(image, Color.Red, stabilize = false)

        assertThat(result).isNotNull()
        assertThat(result!!.bitmap).isSameInstanceAs(painted)
        assertThat(result.nails).hasSize(1)
        assertThat(result.nails.first().finger).isEqualTo(Finger.MIDDLE)
    }

    @Test
    fun `photo recovers nails from the whole frame when finger windows find none`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 200
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.3f) },
            imageWidth = 200,
            imageHeight = 200,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        every { roiEstimator.estimateAll(landmarks) } returns emptyList()
        val probability = FloatArray(100 * 100)
        for (y in 20..34) for (x in 44..56) probability[y * 100 + x] = 0.95f
        val frameSegmenter = mockk<NailFrameSegmenter> {
            every { segmentFrame(image) } returns NailProbabilityField(probability, 100, 100, 100, 100, 200, 200)
        }
        val withFrame = NailTryOnPipeline(
            landmarkProcessor = landmarkProcessor,
            roiEstimator = roiEstimator,
            segmenter = segmenter,
            colorApplier = colorApplier,
            tracker = tracker,
            frameSegmenter = frameSegmenter,
        )

        val snapshot = checkNotNull(withFrame.detect(image, stabilize = false))

        assertThat(snapshot.nails).hasSize(1)
        assertThat(snapshot.diagnostics.single { it.finger == snapshot.nails.single().finger }.stage)
            .isNotEqualTo(NailDiagnosticStage.ROI_REJECTED)
    }

    @Test
    fun `live frames never pay for the whole frame pass`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 200
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.3f) },
            imageWidth = 200,
            imageHeight = 200,
        )
        every { landmarkProcessor.detectLandmarksInVideo(image) } returns landmarks
        every { roiEstimator.estimateAll(landmarks) } returns emptyList()
        val frameSegmenter = mockk<NailFrameSegmenter>()
        val withFrame = NailTryOnPipeline(
            landmarkProcessor = landmarkProcessor,
            roiEstimator = roiEstimator,
            segmenter = segmenter,
            colorApplier = colorApplier,
            tracker = tracker,
            frameSegmenter = frameSegmenter,
        )

        withFrame.detect(image, stabilize = true)

        verify(exactly = 0) { frameSegmenter.segmentFrame(any()) }
    }

    /** Dedo médio com placa de 20 × 40 e máscara do modelo de 40 × 40 (2 × a placa), como na mão perto e borrada. */
    private fun oversizedMiddleNail(image: Bitmap): NailRoi {
        val roi = NailRoi(
            finger = Finger.MIDDLE,
            bounds = PixelRect(left = 90, top = 40, right = 110, bottom = 80),
            polygon = listOf(
                PixelPoint(90f, 40f),
                PixelPoint(110f, 40f),
                PixelPoint(110f, 80f),
                PixelPoint(90f, 80f),
            ),
            axisFromDip = PixelPoint(100f, 70f),
            axisToTip = PixelPoint(100f, 45f),
            lengthPx = 40f,
            widthPx = 20f,
            rotationDegrees = 0f,
            geometricConfidence = 0.9f,
        )
        val hull = listOf(PixelPoint(80f, 40f), PixelPoint(120f, 40f), PixelPoint(120f, 80f), PixelPoint(80f, 80f))
        val blob = NailMask(
            width = 40,
            height = 40,
            alpha = ByteArray(40 * 40) { 255.toByte() },
            originX = 80,
            originY = 40,
            boundaryPolygon = hull,
        )
        every { segmenter.segment(image, roi) } returns blob
        return roi
    }

    private fun handImage(): Bitmap = mockk(relaxed = true) {
        every { width } returns 200
        every { height } returns 300
        every { isRecycled } returns false
    }

    private val openHand = HandLandmarks(points = List(21) { NormPoint(0.5f, 0.5f) }, imageWidth = 200, imageHeight = 300)

    @Test
    fun `live drops a blurred mask twice the size of the nail plate`() {
        val image = handImage()
        every { landmarkProcessor.detectLandmarksInVideo(image) } returns openHand
        every { roiEstimator.estimateAll(openHand) } returns listOf(oversizedMiddleNail(image))

        val snapshot = checkNotNull(pipeline.detect(image, stabilize = true))

        assertThat(snapshot.nails).isEmpty()
    }

    @Test
    fun `photo keeps a mask twice the size of the nail plate`() {
        val image = handImage()
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = openHand)
        every { roiEstimator.estimateAll(openHand) } returns listOf(oversizedMiddleNail(image))

        val snapshot = checkNotNull(pipeline.detect(image, stabilize = false))

        assertThat(snapshot.nails.map { it.finger }).containsExactly(Finger.MIDDLE)
    }

    private fun middleNailWithHole(image: Bitmap): NailRoi {
        val roi = sampleRoi(geometricConfidence = 0.9f)
        val hull = listOf(PixelPoint(90f, 40f), PixelPoint(110f, 40f), PixelPoint(110f, 80f), PixelPoint(90f, 80f))
        val holed = NailMask(
            width = 20,
            height = 40,
            alpha = ByteArray(20 * 40) { index ->
                val x = index % 20
                val y = index / 20
                if (x in 7..12 && y in 17..22) 0 else 255.toByte()
            },
            originX = 90,
            originY = 40,
            boundaryPolygon = hull,
        )
        every { segmenter.segment(image, roi) } returns holed
        return roi
    }

    @Test
    fun `photo paints the hole the model left in the middle of a nail`() {
        val image = handImage()
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = openHand)
        every { roiEstimator.estimateAll(openHand) } returns listOf(middleNailWithHole(image))

        val snapshot = checkNotNull(pipeline.detect(image, stabilize = false))

        assertThat(snapshot.nails.single().mask.coverageAt(10, 20)).isEqualTo(255)
    }

    @Test
    fun `detect then recolor avoids second landmark pass`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val paintedRed = mockk<Bitmap>(relaxed = true)
        val paintedBlue = mockk<Bitmap>(relaxed = true)
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)

        val roi = NailRoi(
            finger = Finger.MIDDLE,
            bounds = PixelRect(left = 90, top = 40, right = 110, bottom = 80),
            polygon = listOf(
                PixelPoint(90f, 40f),
                PixelPoint(110f, 40f),
                PixelPoint(110f, 80f),
                PixelPoint(90f, 80f),
            ),
            axisFromDip = PixelPoint(100f, 70f),
            axisToTip = PixelPoint(100f, 45f),
            lengthPx = 40f,
            widthPx = 20f,
            rotationDegrees = 0f,
            geometricConfidence = 0.9f,
        )
        every { roiEstimator.estimateAll(landmarks) } returns listOf(roi)
        val mask = NailMask(
            width = 20,
            height = 40,
            alpha = ByteArray(20 * 40) { 255.toByte() },
            originX = 90,
            originY = 40,
        )
        every { segmenter.segment(image, roi) } returns mask
        every { colorApplier.apply(image, any(), Color.Red) } returns paintedRed
        every { colorApplier.apply(image, any(), Color.Blue) } returns paintedBlue

        val snapshot = pipeline.detect(image, stabilize = false)
        assertThat(snapshot).isNotNull()
        val red = pipeline.recolor(checkNotNull(snapshot), Color.Red)
        val blue = pipeline.recolor(snapshot, Color.Blue)

        assertThat(red.bitmap).isSameInstanceAs(paintedRed)
        assertThat(blue.bitmap).isSameInstanceAs(paintedBlue)
        verify(exactly = 1) { landmarkProcessor.detectLandmarksWithOrientationFallback(image) }
        verify(exactly = 1) { segmenter.segment(image, roi) }
    }

    @Test
    fun `recolor with empty nails returns working when ellipse cannot run`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        // Landmarks nas bordas → mapper rejeita → ellipse null → devolve working.
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.01f, 0.01f) },
            imageWidth = 200,
            imageHeight = 300,
        )

        val result = pipeline.recolor(
            NailDetectionSnapshot(
                workingBitmap = image,
                nails = emptyList(),
                landmarks = landmarks,
                ownsWorkingBitmap = false,
                reliability = TryOnReliability.STRONG,
            ),
            Color.Red,
        )

        assertThat(result.bitmap).isSameInstanceAs(image)
        verify(exactly = 0) { colorApplier.apply(any(), any(), any()) }
    }

    @Test
    fun `detect returns null when presence is below reliability floor`() {
        val source = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val rotated = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.10f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(source)
        } returns OrientedHandLandmarks(bitmap = rotated, landmarks = landmarks)
        every { roiEstimator.estimateAll(landmarks) } returns emptyList()

        val snapshot = pipeline.detect(source, stabilize = false)

        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.reliability).isEqualTo(TryOnReliability.REJECTED)
        assertThat(snapshot.failureReason).isEqualTo(DetectionFailureReason.HandTooFar)
        assertThat(snapshot.rejectionBarrier).isEqualTo(RejectionBarrier.HAND_PRESENCE)
        assertThat(snapshot.ownsWorkingBitmap).isTrue()
        // Snapshot retido para UI — recycle fica a cargo do caller / Dispose.
        verify(exactly = 0) { rotated.recycle() }
        verify(exactly = 0) { roiEstimator.estimateAll(any()) }
        verify(exactly = 0) { segmenter.segment(any(), any()) }
        verify(exactly = 0) { colorApplier.apply(any(), any(), any()) }
    }

    @Test
    fun process_whenRejected_returnsNullAndRecyclesOwnedWorkingBitmap() {
        val source = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val rotated = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.05f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(source)
        } returns OrientedHandLandmarks(bitmap = rotated, landmarks = landmarks)

        assertThat(pipeline.process(source, Color.Red)).isNull()
        verify(exactly = 1) { rotated.recycle() }
        verify(exactly = 0) { colorApplier.apply(any(), any(), any()) }
    }

    @Test
    fun process_whenRejected_sameWorkingAsSource_doesNotRecycleUserPhoto() {
        val source = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.05f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(source)
        } returns OrientedHandLandmarks(bitmap = source, landmarks = landmarks)

        assertThat(pipeline.process(source, Color.Red)).isNull()
        verify(exactly = 0) { source.recycle() }
    }

    @Test
    fun recolor_whenRejected_returnsWorkingWithoutPainting() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = openHandPoints(),
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.05f,
        )
        val result = pipeline.recolor(
            NailDetectionSnapshot(
                workingBitmap = image,
                nails = emptyList(),
                landmarks = landmarks,
                ownsWorkingBitmap = false,
                reliability = TryOnReliability.REJECTED,
                failureReason = DetectionFailureReason.Generic,
                rejectionBarrier = RejectionBarrier.HAND_PRESENCE,
            ),
            Color.Red,
        )
        assertThat(result.bitmap).isSameInstanceAs(image)
        verify(exactly = 0) { colorApplier.apply(any(), any(), any()) }
    }

    @Test
    fun recolor_emptyNails_openHand_doesNotEllipsePaint() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = openHandPoints(),
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.80f,
        )
        val result = pipeline.recolor(
            NailDetectionSnapshot(
                workingBitmap = image,
                nails = emptyList(),
                landmarks = landmarks,
                ownsWorkingBitmap = false,
                reliability = TryOnReliability.STRONG,
            ),
            Color.Red,
        )
        assertThat(result.bitmap).isSameInstanceAs(image)
        verify(exactly = 0) { colorApplier.apply(any(), any(), any()) }
    }

    @Test
    fun recolor_maskApplyFails_doesNotEllipsePaint() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val nail = DetectedNail(
            finger = Finger.MIDDLE,
            roi = sampleRoi(geometricConfidence = 0.9f),
            mask = NailMask(
                width = 20,
                height = 40,
                alpha = ByteArray(20 * 40) { 255.toByte() },
                originX = 90,
                originY = 40,
            ),
            confidence = 0.9f,
        )
        every { colorApplier.apply(any(), any(), any()) } returns null
        val result = pipeline.recolor(
            NailDetectionSnapshot(
                workingBitmap = image,
                nails = listOf(nail),
                landmarks = HandLandmarks(
                    points = openHandPoints(),
                    imageWidth = 200,
                    imageHeight = 300,
                    presenceScore = 0.80f,
                ),
                ownsWorkingBitmap = false,
                reliability = TryOnReliability.STRONG,
            ),
            Color.Red,
        )
        assertThat(result.bitmap).isSameInstanceAs(image)
    }

    @Test
    fun detect_dropsRoiBelowFloor_setsBarrierRoiAndNoNailVisible() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = openHandPoints(),
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.80f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        val weakRoi = sampleRoi(
            geometricConfidence = DetectionConfidenceFloor.ROI_GEOMETRIC_MIN - 0.01f,
        )
        every { roiEstimator.estimateAll(landmarks) } returns listOf(weakRoi)

        val snapshot = pipeline.detect(image, stabilize = false)

        assertThat(snapshot!!.nails).isEmpty()
        assertThat(snapshot.rejectionBarrier).isEqualTo(RejectionBarrier.ROI)
        assertThat(snapshot.failureReason).isEqualTo(DetectionFailureReason.NoNailVisible)
        verify(exactly = 0) { segmenter.segment(any(), any()) }
    }

    @Test
    fun `detect rejected with same working bitmap never recycles user photo`() {
        val source = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.05f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(source)
        } returns OrientedHandLandmarks(bitmap = source, landmarks = landmarks)

        val snapshot = pipeline.detect(source, stabilize = false)
        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.reliability).isEqualTo(TryOnReliability.REJECTED)
        assertThat(snapshot.ownsWorkingBitmap).isFalse()
        verify(exactly = 0) { source.recycle() }
        verify(exactly = 0) { roiEstimator.estimateAll(any()) }
    }

    @Test
    fun `detect marks weak reliability when presence is mid-range`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.40f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        every { roiEstimator.estimateAll(landmarks) } returns emptyList()

        val snapshot = pipeline.detect(image, stabilize = false)

        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.reliability).isEqualTo(TryOnReliability.WEAK)
        assertThat(snapshot.nails).isEmpty()
    }

    @Test
    fun `detect marks strong reliability when presence is high and tips are open`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = openHandPoints(),
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.80f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        every { roiEstimator.estimateAll(landmarks) } returns emptyList()

        val snapshot = pipeline.detect(image, stabilize = false)

        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.reliability).isEqualTo(TryOnReliability.STRONG)
    }

    @Test
    fun `detect demotes strong presence with collapsed tips to weak`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.90f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        every { roiEstimator.estimateAll(landmarks) } returns emptyList()

        val snapshot = pipeline.detect(image, stabilize = false)

        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.reliability).isEqualTo(TryOnReliability.WEAK)
    }

    @Test
    fun `detect demotes strong to weak when fewer than two paintable nails`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = openHandPoints(),
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.80f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        val roi = sampleRoi(geometricConfidence = 0.30f)
        every { roiEstimator.estimateAll(landmarks) } returns listOf(roi)
        val alpha = ByteArray(20 * 40) { i -> if (i < 80) 255.toByte() else 0 }
        every { segmenter.segment(image, roi) } returns NailMask(
            width = 20,
            height = 40,
            alpha = alpha,
            originX = 90,
            originY = 40,
        )

        val snapshot = pipeline.detect(image, stabilize = false)

        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.nails).hasSize(1)
        assertThat(snapshot.reliability).isEqualTo(TryOnReliability.WEAK)
    }

    @Test
    fun `detect drops roi below geometric confidence floor`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.80f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        val roi = sampleRoi(
            geometricConfidence = DetectionConfidenceFloor.ROI_GEOMETRIC_MIN - 0.01f,
        )
        every { roiEstimator.estimateAll(landmarks) } returns listOf(roi)

        val snapshot = pipeline.detect(image, stabilize = false)

        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.nails).isEmpty()
        verify(exactly = 0) { segmenter.segment(any(), any()) }
    }

    @Test
    fun `detect drops nail below combined confidence floor`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.80f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        val roi = sampleRoi(geometricConfidence = DetectionConfidenceFloor.ROI_GEOMETRIC_MIN)
        every { roiEstimator.estimateAll(landmarks) } returns listOf(roi)
        // Máscara vazia → segScore muito baixo → confiança combinada < NAIL_COMBINED_MIN.
        every { segmenter.segment(image, roi) } returns NailMask(
            width = 20,
            height = 40,
            alpha = ByteArray(20 * 40) { 0 },
            originX = 90,
            originY = 40,
        )

        val snapshot = pipeline.detect(image, stabilize = false)

        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.nails).isEmpty()
    }

    @Test
    fun `detect keeps paintable nail below full quality floor`() {
        val image = mockk<Bitmap>(relaxed = true) {
            every { width } returns 200
            every { height } returns 300
            every { isRecycled } returns false
        }
        val landmarks = HandLandmarks(
            points = List(21) { NormPoint(0.5f, 0.5f) },
            imageWidth = 200,
            imageHeight = 300,
            presenceScore = 0.80f,
        )
        every {
            landmarkProcessor.detectLandmarksWithOrientationFallback(image)
        } returns OrientedHandLandmarks(bitmap = image, landmarks = landmarks)
        val roi = sampleRoi(geometricConfidence = 0.30f)
        every { roiEstimator.estimateAll(landmarks) } returns listOf(roi)
        // filled≈0.10 → SCORE_LOW; geo 0.30 → conf ~0.37 (paintable, não FULL).
        val alpha = ByteArray(20 * 40) { i -> if (i < 80) 255.toByte() else 0 }
        every { segmenter.segment(image, roi) } returns NailMask(
            width = 20,
            height = 40,
            alpha = alpha,
            originX = 90,
            originY = 40,
        )

        val snapshot = pipeline.detect(image, stabilize = false)

        assertThat(snapshot).isNotNull()
        assertThat(snapshot!!.nails).hasSize(1)
        val conf = snapshot.nails.first().confidence
        assertThat(conf).isAtLeast(DetectionConfidenceFloor.NAIL_COMBINED_MIN)
        assertThat(conf).isLessThan(DetectionConfidenceFloor.NAIL_FULL_MIN)
        assertThat(DetectionConfidenceFloor.meetsFullNailFloor(snapshot.nails)).isFalse()
    }

    private fun openHandPoints(): List<NormPoint> {
        val pts = MutableList(21) { NormPoint(0.5f, 0.5f) }
        pts[4] = NormPoint(0.22f, 0.40f)
        pts[8] = NormPoint(0.38f, 0.26f)
        pts[12] = NormPoint(0.50f, 0.22f)
        pts[16] = NormPoint(0.62f, 0.26f)
        pts[20] = NormPoint(0.74f, 0.32f)
        return pts
    }

    private fun sampleRoi(geometricConfidence: Float): NailRoi = NailRoi(
        finger = Finger.MIDDLE,
        bounds = PixelRect(left = 90, top = 40, right = 110, bottom = 80),
        polygon = listOf(
            PixelPoint(90f, 40f),
            PixelPoint(110f, 40f),
            PixelPoint(110f, 80f),
            PixelPoint(90f, 80f),
        ),
        axisFromDip = PixelPoint(100f, 70f),
        axisToTip = PixelPoint(100f, 45f),
        lengthPx = 40f,
        widthPx = 20f,
        rotationDegrees = 0f,
        geometricConfidence = geometricConfidence,
    )
}
