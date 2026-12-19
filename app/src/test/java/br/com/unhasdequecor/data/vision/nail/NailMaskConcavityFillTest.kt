package br.com.unhasdequecor.data.vision.nail

import br.com.unhasdequecor.data.vision.nail.ImageCoordinates.PixelPoint
import br.com.unhasdequecor.data.vision.nail.ImageCoordinates.PixelRect
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NailMaskConcavityFillTest {

    private val size = 20
    private val square = listOf(PixelPoint(4f, 4f), PixelPoint(16f, 4f), PixelPoint(16f, 16f), PixelPoint(4f, 16f))

    private fun roi(plateSide: Float, finger: Finger = Finger.PINKY) = NailRoi(
        finger = finger,
        bounds = PixelRect(4, 4, 16, 16),
        polygon = square,
        axisFromDip = PixelPoint(10f, 16f),
        axisToTip = PixelPoint(10f, 4f),
        lengthPx = plateSide,
        widthPx = plateSide,
        rotationDegrees = 0f,
        geometricConfidence = 0.9f,
    )

    private fun mask(solid: (x: Int, y: Int) -> Boolean, polygon: List<PixelPoint>? = square): NailMask {
        val alpha = ByteArray(size * size)
        for (y in 0 until size) for (x in 0 until size) if (solid(x, y)) alpha[y * size + x] = 255.toByte()
        return NailMask(width = size, height = size, alpha = alpha, boundaryPolygon = polygon)
    }

    private fun inSquare(x: Int, y: Int) = x in 4..15 && y in 4..15

    @Test
    fun `fills a hole in the middle of the nail`() {
        val holed = mask({ x, y -> inSquare(x, y) && !(x in 8..11 && y in 8..11) })

        val filled = NailMaskConcavityFill.fill(holed, roi(plateSide = 12f))

        assertThat(filled.coverageAt(9, 9)).isEqualTo(255)
        assertThat(filled.filledRatio()).isEqualTo(144f / 400f)
    }

    @Test
    fun `fills a bite open to one side of the nail`() {
        val bitten = mask({ x, y -> inSquare(x, y) && !(x in 12..15 && y in 8..11) })

        val filled = NailMaskConcavityFill.fill(bitten, roi(plateSide = 12f))

        assertThat(filled.coverageAt(14, 9)).isEqualTo(255)
    }

    @Test
    fun `never paints outside the mask contour`() {
        val holed = mask({ x, y -> inSquare(x, y) && !(x in 8..11 && y in 8..11) })

        val filled = NailMaskConcavityFill.fill(holed, roi(plateSide = 12f))

        assertThat(filled.coverageAt(2, 9)).isEqualTo(0)
        assertThat(filled.coverageAt(17, 17)).isEqualTo(0)
    }

    @Test
    fun `leaves a contour much larger than the nail plate alone`() {
        val holed = mask({ x, y -> inSquare(x, y) && !(x in 8..11 && y in 8..11) })

        assertThat(NailMaskConcavityFill.fill(holed, roi(plateSide = 6f))).isSameInstanceAs(holed)
    }

    @Test
    fun `leaves two separate pieces alone`() {
        val pieces = mask({ x, y -> x in 4..15 && (y in 4..5 || y in 14..15) })

        assertThat(NailMaskConcavityFill.fill(pieces, roi(plateSide = 12f))).isSameInstanceAs(pieces)
    }

    @Test
    fun `leaves the thumb alone`() {
        val holed = mask({ x, y -> inSquare(x, y) && !(x in 8..11 && y in 8..11) })

        assertThat(NailMaskConcavityFill.fill(holed, roi(plateSide = 12f, finger = Finger.THUMB)))
            .isSameInstanceAs(holed)
    }

    @Test
    fun `leaves a mask without contour alone`() {
        val holed = mask({ x, y -> inSquare(x, y) && !(x in 8..11 && y in 8..11) }, polygon = null)

        assertThat(NailMaskConcavityFill.fill(holed, roi(plateSide = 12f))).isSameInstanceAs(holed)
    }
}
