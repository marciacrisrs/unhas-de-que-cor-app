package br.com.unhasdequecor.data.vision.nail

import br.com.unhasdequecor.data.vision.HandLandmarks
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WholeFrameNailRecoveryTest {

    // Foto 400x400 numa grade 100x100: 4 px de foto por célula.
    private val imageSize = 400
    private val grid = 100

    private fun field(vararg blobs: IntArray): NailProbabilityField {
        val probability = FloatArray(grid * grid)
        for ((x0, y0, x1, y1) in blobs.map { it.toList() }) {
            for (y in y0..y1) for (x in x0..x1) probability[y * grid + x] = 0.95f
        }
        return NailProbabilityField(probability, grid, grid, grid, grid, imageSize, imageSize)
    }

    /** Mão para cima: cada dedo é uma coluna; ponta em y=0.2, DIP em y=0.3. */
    private fun landmarks(): HandLandmarks {
        val points = MutableList(21) { ImageCoordinates.NormPoint(0.5f, 0.9f) }
        val columns = mapOf(
            Finger.THUMB to 0.1f,
            Finger.INDEX to 0.3f,
            Finger.MIDDLE to 0.5f,
            Finger.RING to 0.7f,
            Finger.PINKY to 0.9f,
        )
        for ((finger, x) in columns) {
            points[finger.mcpIndex] = ImageCoordinates.NormPoint(x, 0.6f)
            points[finger.pipIndex] = ImageCoordinates.NormPoint(x, 0.45f)
            points[finger.dipIndex] = ImageCoordinates.NormPoint(x, 0.3f)
            points[finger.tipIndex] = ImageCoordinates.NormPoint(x, 0.2f)
        }
        return HandLandmarks(points, imageSize, imageSize)
    }

    private fun solidPixels(nail: DetectedNail): List<Pair<Int, Int>> {
        val out = ArrayList<Pair<Int, Int>>()
        for (y in 0 until nail.mask.height) for (x in 0 until nail.mask.width) {
            if (nail.mask.coverageAt(x, y) >= 128) out += (nail.mask.originX + x) to (nail.mask.originY + y)
        }
        return out
    }

    @Test
    fun `nails the finger windows missed are recovered on the nearest free finger`() {
        // Unhas sob as pontas do indicador (x≈120 px) e do anelar (x≈280 px).
        val recovered = WholeFrameNailRecovery.recover(
            field(intArrayOf(26, 18, 34, 28), intArrayOf(66, 18, 74, 28)),
            existing = emptyList(),
            landmarks = landmarks(),
        )

        assertThat(recovered.map { it.finger }).containsExactly(Finger.INDEX, Finger.RING)
        for (nail in recovered) {
            val pixels = solidPixels(nail)
            assertThat(pixels).isNotEmpty()
            val minX = if (nail.finger == Finger.INDEX) 26 * 4 else 66 * 4
            for ((x, y) in pixels) {
                assertThat(x).isIn((minX - 4)..(minX + 9 * 4 + 4))
                assertThat(y).isIn((18 * 4 - 4)..(29 * 4 + 4))
            }
            assertThat(DetectionConfidenceFloor.acceptsNail(nail.confidence)).isTrue()
            assertThat(nail.roi.lengthPx).isGreaterThan(0f)
        }
    }

    @Test
    fun `a nail already painted by its finger window is not added twice`() {
        val existingAlpha = ByteArray(40 * 48) { 255.toByte() }
        val existing = DetectedNail(
            finger = Finger.INDEX,
            roi = NailRoi(
                Finger.INDEX,
                ImageCoordinates.PixelRect(104, 72, 144, 120),
                listOf(ImageCoordinates.PixelPoint(104f, 72f), ImageCoordinates.PixelPoint(144f, 72f), ImageCoordinates.PixelPoint(124f, 120f)),
                ImageCoordinates.PixelPoint(124f, 120f),
                ImageCoordinates.PixelPoint(124f, 72f),
                48f, 40f, -90f, 0.8f,
            ),
            mask = NailMask(40, 48, existingAlpha, originX = 104, originY = 72),
            confidence = 0.8f,
        )

        val recovered = WholeFrameNailRecovery.recover(
            field(intArrayOf(26, 18, 34, 28), intArrayOf(66, 18, 74, 28)),
            existing = listOf(existing),
            landmarks = landmarks(),
        )

        assertThat(recovered.map { it.finger }).containsExactly(Finger.RING)
    }

    @Test
    fun `never goes past five nails`() {
        val five = Finger.ALL.map { finger ->
            DetectedNail(
                finger = finger,
                roi = NailRoi(
                    finger,
                    ImageCoordinates.PixelRect(0, 0, 4, 4),
                    listOf(ImageCoordinates.PixelPoint(0f, 0f), ImageCoordinates.PixelPoint(4f, 0f), ImageCoordinates.PixelPoint(2f, 4f)),
                    ImageCoordinates.PixelPoint(2f, 4f),
                    ImageCoordinates.PixelPoint(2f, 0f),
                    4f, 4f, -90f, 0.8f,
                ),
                mask = NailMask(4, 4, ByteArray(16) { 255.toByte() }),
                confidence = 0.8f,
            )
        }
        val recovered = WholeFrameNailRecovery.recover(
            field(intArrayOf(26, 18, 34, 28), intArrayOf(66, 18, 74, 28)),
            existing = five,
            landmarks = landmarks(),
        )
        assertThat(recovered).isEmpty()
    }

    @Test
    fun `specks and thin streaks are not taken for nails`() {
        val recovered = WholeFrameNailRecovery.recover(
            // um ponto de 1 célula e uma faixa diagonal fina (pouco compacta)
            field(intArrayOf(50, 50, 50, 50), *(0 until 30).map { intArrayOf(10 + it, 60 + it, 11 + it, 60 + it) }.toTypedArray()),
            existing = emptyList(),
            landmarks = landmarks(),
        )
        assertThat(recovered).isEmpty()
    }

    @Test
    fun `the black padding next to a wide photo is never read`() {
        // Foto larga: só as 50 primeiras linhas da grade são foto.
        val probability = FloatArray(grid * grid)
        for (y in 60..70) for (x in 40..50) probability[y * grid + x] = 0.95f
        val wide = NailProbabilityField(probability, grid, grid, grid, 50, 800, 400)
        val recovered = WholeFrameNailRecovery.recover(wide, emptyList(), landmarks())
        assertThat(recovered).isEmpty()
    }
}
