package br.com.unhasdequecor.data.vision.nail

import br.com.unhasdequecor.data.vision.nail.ImageCoordinates.PixelPoint
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NailComponentSelectorTest {

    @Test
    fun `keeps the component on the prior and drops the neighbour plate`() {
        val field = field(60, 40)
        field.fill(5, 5, 20, 30, SOLID) // this finger's plate, under the prior
        field.fill(35, 5, 55, 30, SOLID) // neighbour plate, larger area
        field.fill(35, 30, 55, 35, SOLID)

        val selected = NailComponentSelector.select(field.build(), roi(left = 5f, right = 20f, tipX = 12f))

        assertThat(selected).isNotNull()
        assertThat(alphaAt(selected!!, 60, 10, 10)).isEqualTo(SOLID)
        assertThat(alphaAt(selected, 60, 45, 10)).isEqualTo(0)
    }

    @Test
    fun `seed on skin no longer falls back to the largest component`() {
        // The old rule picked the component under the DIP→TIP midpoint, else the
        // largest one. Here the midpoint is on skin and the largest blob belongs
        // to the neighbour, far from this fingertip and outside the prior.
        val field = field(80, 60)
        field.fill(55, 0, 80, 60, SOLID)

        val selected = NailComponentSelector.select(field.build(), roi(left = 5f, right = 20f, tipX = 12f))

        assertThat(selected).isNull()
    }

    @Test
    fun `accepts a plate beyond the fingertip when no component touches the prior`() {
        // Thumb seen in profile: the visible plate sits just past the tip
        // landmark, outside the calibrated polygon.
        val field = field(60, 60)
        field.fill(8, 0, 18, 6, SOLID)

        val selected = NailComponentSelector.select(field.build(), roi(left = 5f, right = 20f, tipX = 12f, tipY = 10f))

        assertThat(selected).isNotNull()
        assertThat(alphaAt(selected!!, 60, 12, 3)).isEqualTo(SOLID)
    }

    @Test
    fun `prefers the component closer to the tip when both touch the prior`() {
        val field = field(40, 60)
        field.fill(6, 8, 18, 20, SOLID) // distal, at the tip
        field.fill(6, 40, 18, 52, SOLID) // proximal, over the knuckle

        val selected = NailComponentSelector.select(
            field.build(),
            roi(left = 4f, right = 20f, top = 8f, bottom = 52f, tipX = 12f, tipY = 8f),
        )

        assertThat(alphaAt(selected!!, 40, 12, 12)).isEqualTo(SOLID)
        assertThat(alphaAt(selected, 40, 12, 45)).isEqualTo(0)
    }

    @Test
    fun `relaxes the threshold for weak natural plates`() {
        val field = field(40, 40)
        field.fill(6, 6, 18, 30, WEAK)

        val selected = NailComponentSelector.select(field.build(), roi(left = 5f, right = 20f, tipX = 12f))

        assertThat(selected).isNotNull()
        assertThat(alphaAt(selected!!, 40, 10, 10)).isEqualTo(WEAK)
    }

    @Test
    fun `ignores specks smaller than the minimum component`() {
        val field = field(40, 40)
        field.fill(10, 10, 13, 13, SOLID)

        val selected = NailComponentSelector.select(field.build(), roi(left = 5f, right = 20f, tipX = 12f))

        assertThat(selected).isNull()
    }

    @Test
    fun `prior is rasterized in crop coordinates`() {
        val field = NailComponentSelector.Field(ByteArray(10 * 10), 10, 10, originX = 100, originY = 200)
        val prior = NailComponentSelector.rasterizePrior(
            field,
            listOf(PixelPoint(100f, 200f), PixelPoint(105f, 200f), PixelPoint(105f, 205f), PixelPoint(100f, 205f)),
        )

        assertThat(prior.count { it }).isEqualTo(25)
        assertThat(prior[2 * 10 + 2]).isTrue()
        assertThat(prior[7 * 10 + 7]).isFalse()
    }

    private class FieldBuilder(val width: Int, val height: Int) {
        val alpha = ByteArray(width * height)

        fun fill(left: Int, top: Int, right: Int, bottom: Int, value: Int) {
            for (y in top until bottom) for (x in left until right) alpha[y * width + x] = value.toByte()
        }

        fun build() = NailComponentSelector.Field(alpha, width, height, originX = 0, originY = 0)
    }

    private fun field(width: Int, height: Int) = FieldBuilder(width, height)

    private fun alphaAt(alpha: ByteArray, width: Int, x: Int, y: Int): Int = alpha[y * width + x].toInt() and 0xFF

    private fun roi(
        left: Float,
        right: Float,
        top: Float = 10f,
        bottom: Float = 30f,
        tipX: Float,
        tipY: Float = top,
    ) = NailRoi(
        finger = Finger.INDEX,
        bounds = ImageCoordinates.PixelRect(left.toInt(), top.toInt(), right.toInt(), bottom.toInt()),
        polygon = listOf(
            PixelPoint(left, top),
            PixelPoint(right, top),
            PixelPoint(right, bottom),
            PixelPoint(left, bottom),
        ),
        axisFromDip = PixelPoint(tipX, bottom),
        axisToTip = PixelPoint(tipX, tipY),
        lengthPx = bottom - top,
        widthPx = right - left,
        rotationDegrees = 0f,
        geometricConfidence = 0.9f,
    )

    private companion object {
        const val SOLID = 230
        const val WEAK = 80
    }
}
