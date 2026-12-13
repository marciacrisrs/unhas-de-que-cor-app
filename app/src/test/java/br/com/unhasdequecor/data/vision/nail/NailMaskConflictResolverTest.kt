package br.com.unhasdequecor.data.vision.nail

import br.com.unhasdequecor.data.vision.nail.ImageCoordinates.PixelPoint
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NailMaskConflictResolverTest {

    @Test
    fun `separate plates are all kept`() {
        val index = nail(Finger.INDEX, maskLeft = 0, tipX = 10f)
        val middle = nail(Finger.MIDDLE, maskLeft = 40, tipX = 50f)

        val resolution = NailMaskConflictResolver.resolve(listOf(index, middle))

        assertThat(resolution.kept).containsExactly(index, middle).inOrder()
        assertThat(resolution.dropped).isEmpty()
    }

    @Test
    fun `shared plate stays with the finger whose tip is closest`() {
        // Thumb tip is far away (its own plate was out of view) but its mask
        // landed on the index plate.
        val index = nail(Finger.INDEX, maskLeft = 40, tipX = 50f)
        val thumb = nail(Finger.THUMB, maskLeft = 42, tipX = 5f)

        val resolution = NailMaskConflictResolver.resolve(listOf(thumb, index))

        assertThat(resolution.kept).containsExactly(index)
        assertThat(resolution.dropped).containsExactly(thumb)
    }

    @Test
    fun `small contact between neighbours is not a conflict`() {
        val index = nail(Finger.INDEX, maskLeft = 0, tipX = 10f)
        val middle = nail(Finger.MIDDLE, maskLeft = 18, tipX = 28f)

        val resolution = NailMaskConflictResolver.resolve(listOf(index, middle))

        assertThat(resolution.dropped).isEmpty()
    }

    @Test
    fun `feathered edges do not count as shared plate`() {
        val a = nail(Finger.RING, maskLeft = 0, tipX = 10f, value = 100)
        val b = nail(Finger.PINKY, maskLeft = 0, tipX = 12f, value = 100)

        assertThat(NailMaskConflictResolver.sharedArea(a.mask, b.mask)).isNull()
        assertThat(NailMaskConflictResolver.resolve(listOf(a, b)).dropped).isEmpty()
    }

    @Test
    fun `a plate claimed by three fingers stays with one`() {
        val index = nail(Finger.INDEX, maskLeft = 40, tipX = 50f)
        val middle = nail(Finger.MIDDLE, maskLeft = 40, tipX = 52f)
        val thumb = nail(Finger.THUMB, maskLeft = 40, tipX = 0f)

        val resolution = NailMaskConflictResolver.resolve(listOf(thumb, index, middle))

        assertThat(resolution.kept).containsExactly(index)
        assertThat(resolution.dropped).containsExactly(thumb, middle)
    }

    @Test
    fun `shared area is measured in image coordinates`() {
        val a = nail(Finger.INDEX, maskLeft = 0, tipX = 0f)
        val b = nail(Finger.MIDDLE, maskLeft = 10, tipX = 0f)

        val shared = NailMaskConflictResolver.sharedArea(a.mask, b.mask)

        assertThat(shared).isNotNull()
        assertThat(shared!!.pixels).isEqualTo(10 * MASK_HEIGHT)
        assertThat(shared.centroidX).isWithin(0.01f).of(15f)
    }

    private fun nail(finger: Finger, maskLeft: Int, tipX: Float, value: Int = 255): DetectedNail {
        val roi = NailRoi(
            finger = finger,
            bounds = ImageCoordinates.PixelRect(maskLeft, 0, maskLeft + MASK_WIDTH, MASK_HEIGHT),
            polygon = listOf(
                PixelPoint(maskLeft.toFloat(), 0f),
                PixelPoint((maskLeft + MASK_WIDTH).toFloat(), 0f),
                PixelPoint((maskLeft + MASK_WIDTH).toFloat(), MASK_HEIGHT.toFloat()),
            ),
            axisFromDip = PixelPoint(tipX, MASK_HEIGHT.toFloat()),
            axisToTip = PixelPoint(tipX, 0f),
            lengthPx = MASK_HEIGHT.toFloat(),
            widthPx = MASK_WIDTH.toFloat(),
            rotationDegrees = 0f,
            geometricConfidence = 0.9f,
        )
        val mask = NailMask(
            width = MASK_WIDTH,
            height = MASK_HEIGHT,
            alpha = ByteArray(MASK_WIDTH * MASK_HEIGHT) { value.toByte() },
            originX = maskLeft,
            originY = 0,
        )
        return DetectedNail(finger = finger, roi = roi, mask = mask, confidence = 0.9f)
    }

    private companion object {
        const val MASK_WIDTH = 20
        const val MASK_HEIGHT = 30
    }
}
