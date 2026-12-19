package br.com.unhasdequecor.data.vision.nail

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NailPlateMaskBoundaryGuardTest {

    @Test
    fun clamp_removesFeatheredAlphaOutsidePlatePolygon() {
        val roi = NailRoi(
            finger = Finger.INDEX,
            bounds = ImageCoordinates.PixelRect(0, 0, 10, 10),
            polygon = listOf(
                ImageCoordinates.PixelPoint(2f, 2f),
                ImageCoordinates.PixelPoint(8f, 2f),
                ImageCoordinates.PixelPoint(8f, 8f),
                ImageCoordinates.PixelPoint(2f, 8f),
            ),
            axisFromDip = ImageCoordinates.PixelPoint(5f, 8f),
            axisToTip = ImageCoordinates.PixelPoint(5f, 2f),
            lengthPx = 6f,
            widthPx = 6f,
            rotationDegrees = 0f,
            geometricConfidence = 1f,
        )
        val alpha = ByteArray(100) { 255.toByte() }
        val mask = NailMask(width = 10, height = 10, alpha = alpha)

        val clamped = NailPlateMaskBoundaryGuard.clamp(mask, roi)

        assertThat(clamped.coverageAt(0, 0)).isEqualTo(0)
        assertThat(clamped.coverageAt(1, 5)).isEqualTo(0)
        assertThat(clamped.coverageAt(5, 1)).isEqualTo(0)
        assertThat(clamped.coverageAt(9, 9)).isEqualTo(0)
        assertThat(clamped.coverageAt(5, 5)).isEqualTo(255)
        assertThat(clamped.filledRatio()).isEqualTo(0.36f)
    }

    @Test
    fun clamp_preservesAlreadySafeMaskInstance() {
        val polygon = listOf(
            ImageCoordinates.PixelPoint(1f, 1f),
            ImageCoordinates.PixelPoint(4f, 1f),
            ImageCoordinates.PixelPoint(4f, 4f),
            ImageCoordinates.PixelPoint(1f, 4f),
        )
        val roi = NailRoi(
            finger = Finger.INDEX,
            bounds = ImageCoordinates.PixelRect(0, 0, 5, 5),
            polygon = polygon,
            axisFromDip = ImageCoordinates.PixelPoint(2f, 4f),
            axisToTip = ImageCoordinates.PixelPoint(2f, 1f),
            lengthPx = 3f,
            widthPx = 3f,
            rotationDegrees = 0f,
            geometricConfidence = 1f,
        )
        val alpha = ByteArray(25)
        for (y in 1..2) {
            for (x in 1..2) {
                alpha[y * 5 + x] = 255.toByte()
            }
        }
        val mask = NailMask(width = 5, height = 5, alpha = alpha)

        val clamped = NailPlateMaskBoundaryGuard.clamp(mask, roi)

        assertThat(clamped).isSameInstanceAs(mask)
    }

    // Placa vertical de 10 × 10 com a ponta em y = 20 e o eixo descendo até y = 40.
    private fun thumbRoi(finger: Finger = Finger.THUMB) = NailRoi(
        finger = finger,
        bounds = ImageCoordinates.PixelRect(15, 20, 25, 30),
        polygon = listOf(
            ImageCoordinates.PixelPoint(15f, 20f),
            ImageCoordinates.PixelPoint(25f, 20f),
            ImageCoordinates.PixelPoint(25f, 30f),
            ImageCoordinates.PixelPoint(15f, 30f),
        ),
        axisFromDip = ImageCoordinates.PixelPoint(20f, 40f),
        axisToTip = ImageCoordinates.PixelPoint(20f, 20f),
        lengthPx = 10f,
        widthPx = 10f,
        rotationDegrees = 0f,
        geometricConfidence = 1f,
    )

    /** Mancha sólida de 40 × 40 (16 × a placa), com o próprio contorno como cerca. */
    private fun blob(): NailMask {
        val hull = listOf(
            ImageCoordinates.PixelPoint(0f, 0f),
            ImageCoordinates.PixelPoint(40f, 0f),
            ImageCoordinates.PixelPoint(40f, 40f),
            ImageCoordinates.PixelPoint(0f, 40f),
        )
        return NailMask(width = 40, height = 40, alpha = ByteArray(1600) { 255.toByte() }, boundaryPolygon = hull)
    }

    @Test
    fun clamp_holdsOversizedThumbBlobInsideTheFingerBand() {
        val clamped = NailPlateMaskBoundaryGuard.clamp(blob(), thumbRoi())

        // Dentro da faixa: no eixo, perto da cutícula e além da ponta.
        assertThat(clamped.coverageAt(20, 25)).isEqualTo(255)
        assertThat(clamped.coverageAt(20, 5)).isEqualTo(255)
        // Fora: para os lados (meia largura 5 × 1,3 = 6,5) e bem abaixo da cutícula (12,5 abaixo da ponta).
        assertThat(clamped.coverageAt(30, 25)).isEqualTo(0)
        assertThat(clamped.coverageAt(8, 25)).isEqualTo(0)
        assertThat(clamped.coverageAt(20, 36)).isEqualTo(0)
    }

    @Test
    fun clamp_leavesOtherFingersToTheirOwnHull() {
        val clamped = NailPlateMaskBoundaryGuard.clamp(blob(), thumbRoi(Finger.INDEX))

        assertThat(clamped.coverageAt(30, 25)).isEqualTo(255)
        assertThat(clamped.coverageAt(20, 36)).isEqualTo(255)
    }

    @Test
    fun clamp_leavesThumbMaskOfPlateSizeAlone() {
        val alpha = ByteArray(1600)
        for (y in 18 until 30) for (x in 14 until 26) alpha[y * 40 + x] = 255.toByte()
        val hull = listOf(
            ImageCoordinates.PixelPoint(0f, 0f),
            ImageCoordinates.PixelPoint(40f, 0f),
            ImageCoordinates.PixelPoint(40f, 40f),
            ImageCoordinates.PixelPoint(0f, 40f),
        )
        val mask = NailMask(width = 40, height = 40, alpha = alpha, boundaryPolygon = hull)

        val clamped = NailPlateMaskBoundaryGuard.clamp(mask, thumbRoi())

        assertThat(clamped).isSameInstanceAs(mask)
    }
}
