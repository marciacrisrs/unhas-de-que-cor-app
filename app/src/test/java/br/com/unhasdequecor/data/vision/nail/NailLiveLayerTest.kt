package br.com.unhasdequecor.data.vision.nail

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs

class NailLiveLayerTest {

    @Test
    fun `layer pixel over the camera pixel matches the photo recolor`() {
        val sources = listOf(0xFFC89A86.toInt(), 0xFF7A4A3C.toInt(), 0xFFF2E0D8.toInt())
        for (src in sources) {
            for (maskAlpha in listOf(40, 128, 200, 255)) {
                val photo = NailColorApplier.transformPixel(src, maskAlpha, 140, 20, 60, 150f)
                val layer = NailColorApplier.layerPixel(src, maskAlpha, 140, 20, 60, 150f)
                val composed = over(layer, src)
                for (shift in listOf(16, 8, 0)) {
                    val diff = abs(((photo shr shift) and 0xFF) - ((composed shr shift) and 0xFF))
                    assertThat(diff).isAtMost(3)
                }
            }
        }
    }

    @Test
    fun `layer pixel is transparent outside the mask`() {
        assertThat(NailColorApplier.layerPixel(0xFFC89A86.toInt(), 0, 140, 20, 60, 150f)).isEqualTo(0)
    }

    @Test
    fun `feathered mask softens the edge only inward`() {
        val size = 12
        val alpha = ByteArray(size * size) { i ->
            val x = i % size
            val y = i / size
            if (x in 3..8 && y in 3..8) 255.toByte() else 0
        }
        val mask = NailMask(width = size, height = size, alpha = alpha)

        val feathered = NailColorApplier.featheredMask(mask, radius = 2)

        for (i in alpha.indices) {
            val before = alpha[i].toInt() and 0xFF
            val after = feathered.alpha[i].toInt() and 0xFF
            assertThat(after).isAtMost(before)
        }
        val edge = feathered.alpha[3 * size + 3].toInt() and 0xFF
        val center = feathered.alpha[6 * size + 6].toInt() and 0xFF
        assertThat(edge).isGreaterThan(0)
        assertThat(edge).isLessThan(255)
        assertThat(center).isEqualTo(255)
    }

    @Test
    fun `radius zero keeps the mask as it is`() {
        val mask = NailMask(width = 2, height = 2, alpha = byteArrayOf(0, 255.toByte(), 255.toByte(), 0))
        assertThat(NailColorApplier.featheredMask(mask, radius = 0)).isSameInstanceAs(mask)
    }

    private fun over(layer: Int, background: Int): Int {
        val a = ((layer ushr 24) and 0xFF) / 255f
        fun ch(shift: Int): Int {
            val top = (layer shr shift) and 0xFF
            val bottom = (background shr shift) and 0xFF
            return (bottom + (top - bottom) * a).toInt()
        }
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
