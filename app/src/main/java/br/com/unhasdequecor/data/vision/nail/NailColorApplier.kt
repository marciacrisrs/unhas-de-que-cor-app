package br.com.unhasdequecor.data.vision.nail

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow

/**
 * Renderiza esmalte preservando a iluminação de cada unha individualmente.
 *
 * A segmentação decide onde pintar; este componente decide como a tinta se
 * comporta sobre aquela superfície: mantém variação de luminância, preserva
 * highlights e evita que uma unha clara/escura contamine o cálculo das demais.
 */
@Singleton
class NailColorApplier @Inject constructor() {

    fun apply(
        source: Bitmap,
        nails: List<DetectedNail>,
        polishColor: Color,
    ): Bitmap? {
        if (nails.isEmpty()) return null
        val out = source.copy(Bitmap.Config.ARGB_8888, true) ?: return null
        val target = polishColor.toArgb()
        var painted = false
        for (nail in nails) {
            if (nail.confidence < MIN_CONFIDENCE) continue
            // [out] é a cópia da foto: mesma luz, e com a janela já limitada ao quadro.
            val meanLum = meanMaskedLuminance(out, nail.mask)
            if (meanLum < MIN_MEAN_LUMINANCE) continue
            val mask = featheredMask(nail.mask, PHOTO_FEATHER_RADIUS)
            paintNail(source, out, mask, target, meanLum, layerOnly = false)
            painted = true
        }
        if (!painted) {
            if (!out.isRecycled) out.recycle()
            return null
        }
        return out
    }

    /**
     * Camada só com o esmalte (resto transparente), do tamanho de [source].
     *
     * O ao vivo desenha esta camada por cima da prévia da câmera em vez do quadro inteiro
     * repintado: a câmera continua nítida e fluida, e só a tinta segue o ritmo da detecção.
     * A borda é suavizada um pouco mais que na foto porque a camada é ampliada na tela.
     */
    fun applyLayer(
        source: Bitmap,
        nails: List<DetectedNail>,
        polishColor: Color,
    ): Bitmap? {
        if (nails.isEmpty()) return null
        val target = polishColor.toArgb()
        var out: Bitmap? = null
        for (nail in nails) {
            if (nail.confidence < MIN_CONFIDENCE) continue
            val meanLum = meanMaskedLuminance(source, nail.mask)
            if (meanLum < MIN_MEAN_LUMINANCE) continue
            val layer = out ?: Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
                ?: return null
            out = layer
            val mask = featheredMask(nail.mask, LIVE_FEATHER_RADIUS)
            paintNail(source, layer, mask, target, meanLum, layerOnly = true)
        }
        return out
    }

    private fun meanMaskedLuminance(bitmap: Bitmap, mask: NailMask): Float {
        val window = visibleWindow(bitmap, mask) ?: return 0f
        val buf = readWindow(bitmap, window)
        var sum = 0f
        var weight = 0f
        forEachMaskedPixel(mask, window, buf) { _, color, alpha ->
            val coverage = alpha / FULL_ALPHA
            sum += luminance(red(color), green(color), blue(color)) * coverage
            weight += coverage
        }
        return if (weight >= MIN_WEIGHT) sum / weight else 0f
    }

    private fun paintNail(
        source: Bitmap,
        out: Bitmap,
        mask: NailMask,
        target: Int,
        meanLum: Float,
        layerOnly: Boolean,
    ) {
        val window = visibleWindow(out, mask) ?: return
        val src = readWindow(source, window)
        // Lê o estado atual de [out]: janelas de unhas vizinhas se sobrepõem e não podem
        // apagar a tinta já aplicada. A cor sai sempre do pixel original da câmera/foto.
        val buf = readWindow(out, window)
        val tr = red(target)
        val tg = green(target)
        val tb = blue(target)
        forEachMaskedPixel(mask, window, src) { index, color, alpha ->
            buf[index] = if (layerOnly) {
                layerPixel(color, alpha, tr, tg, tb, meanLum)
            } else {
                transformPixel(
                    srcArgb = color,
                    maskAlpha = alpha,
                    targetR = tr,
                    targetG = tg,
                    targetB = tb,
                    meanLum = meanLum,
                )
            }
        }
        out.setPixels(
            buf,
            0,
            window.width,
            window.left,
            window.top,
            window.width,
            window.height,
        )
    }

    /**
     * O tracker Live pode deslocar a origem da máscara para fora do frame.
     * [Bitmap.getPixels] lança se o retângulo sai dos limites.
     */
    private fun visibleWindow(bitmap: Bitmap, mask: NailMask): VisibleMaskWindow? {
        val left = mask.originX.coerceAtLeast(0)
        val top = mask.originY.coerceAtLeast(0)
        val right = (mask.originX + mask.width).coerceAtMost(bitmap.width)
        val bottom = (mask.originY + mask.height).coerceAtMost(bitmap.height)
        val width = right - left
        val height = bottom - top
        if (width <= 0 || height <= 0) return null
        return VisibleMaskWindow(
            left = left,
            top = top,
            width = width,
            height = height,
            maskOffsetX = left - mask.originX,
            maskOffsetY = top - mask.originY,
        )
    }

    private fun readWindow(bitmap: Bitmap, window: VisibleMaskWindow): IntArray {
        val buf = IntArray(window.pixelCount)
        bitmap.getPixels(
            buf,
            0,
            window.width,
            window.left,
            window.top,
            window.width,
            window.height,
        )
        return buf
    }

    private inline fun forEachMaskedPixel(
        mask: NailMask,
        window: VisibleMaskWindow,
        buf: IntArray,
        action: (index: Int, color: Int, alpha: Int) -> Unit,
    ) {
        for (row in 0 until window.height) {
            val maskRow = (window.maskOffsetY + row) * mask.width + window.maskOffsetX
            val bufRow = row * window.width
            for (col in 0 until window.width) {
                val alpha = mask.alpha[maskRow + col].toInt() and 0xFF
                if (alpha < MIN_MASK_ALPHA) continue
                val index = bufRow + col
                action(index, buf[index], alpha)
            }
        }
    }

    companion object {
        const val MIN_CONFIDENCE = DetectionConfidenceFloor.NAIL_COMBINED_MIN
        private const val MIN_MASK_ALPHA = 16
        internal const val PHOTO_FEATHER_RADIUS = 1
        internal const val LIVE_FEATHER_RADIUS = 2
        private const val MIN_WEIGHT = 8f
        private const val MIN_MEAN_LUMINANCE = 4f
        private const val FULL_ALPHA = 255f
        private const val SHADE_MIN = 0.40f
        private const val SHADE_MAX = 1.72f
        private const val SPECULAR_LUMA_START = 184f
        private const val SPECULAR_LUMA_RANGE = 71f
        private const val SPECULAR_REL_START = 1.10f
        private const val SPECULAR_REL_RANGE = 0.58f
        private const val SPECULAR_REL_WEIGHT = 0.78f
        private const val BLEND_GAMMA = 0.82f
        private const val VIVID_AMOUNT = 0.10f
        private const val LUMA_R = 0.299f
        private const val LUMA_G = 0.587f
        private const val LUMA_B = 0.114f

        fun transformPixel(
            srcArgb: Int,
            maskAlpha: Int,
            targetR: Int,
            targetG: Int,
            targetB: Int,
            meanLum: Float,
        ): Int {
            if (maskAlpha < MIN_MASK_ALPHA) return srcArgb
            val polish = polishPixel(srcArgb, targetR, targetG, targetB, meanLum)
            val blend = blendFor(maskAlpha)
            return argb(
                alpha(srcArgb),
                mix(red(srcArgb), red(polish), blend),
                mix(green(srcArgb), green(polish), blend),
                mix(blue(srcArgb), blue(polish), blend),
            )
        }

        /**
         * Pixel da camada do ao vivo: a cor do esmalte com a cobertura da máscara no alfa.
         * Sobre o mesmo pixel da câmera dá o mesmo resultado que [transformPixel].
         */
        fun layerPixel(
            srcArgb: Int,
            maskAlpha: Int,
            targetR: Int,
            targetG: Int,
            targetB: Int,
            meanLum: Float,
        ): Int {
            if (maskAlpha < MIN_MASK_ALPHA) return 0
            val polish = polishPixel(srcArgb, targetR, targetG, targetB, meanLum)
            val a = (blendFor(maskAlpha) * 255f).toInt().coerceIn(0, 255)
            return (a shl 24) or (polish and 0x00FFFFFF)
        }

        private fun blendFor(maskAlpha: Int): Float = (maskAlpha / FULL_ALPHA).pow(BLEND_GAMMA)

        /** Esmalte com a luz da unha (sombra e brilho), sem mistura com a cor original. */
        private fun polishPixel(
            srcArgb: Int,
            targetR: Int,
            targetG: Int,
            targetB: Int,
            meanLum: Float,
        ): Int {
            val lum = luminance(red(srcArgb), green(srcArgb), blue(srcArgb))
            val safeMean = meanLum.coerceAtLeast(1f)
            val shade = (lum / safeMean).coerceIn(SHADE_MIN, SHADE_MAX)
            var nr = (targetR * shade).toInt().coerceIn(0, 255)
            var ng = (targetG * shade).toInt().coerceIn(0, 255)
            var nb = (targetB * shade).toInt().coerceIn(0, 255)
            val specular = maxOf(
                ((lum - SPECULAR_LUMA_START) / SPECULAR_LUMA_RANGE).coerceIn(0f, 1f),
                (((lum / safeMean) - SPECULAR_REL_START) / SPECULAR_REL_RANGE)
                    .coerceIn(0f, 1f) * SPECULAR_REL_WEIGHT,
            )
            if (specular > 0f) {
                nr = mix(nr, 255, specular)
                ng = mix(ng, 255, specular)
                nb = mix(nb, 255, specular)
            }
            nr = mix(nr, targetR, VIVID_AMOUNT)
            ng = mix(ng, targetG, VIVID_AMOUNT)
            nb = mix(nb, targetB, VIVID_AMOUNT)
            return argb(255, nr, ng, nb)
        }

        /**
         * Suaviza só para dentro a borda da máscara (média da vizinhança, nunca acima do
         * alfa original), para a tinta não terminar em degraus de pixel nem invadir a pele.
         */
        internal fun featheredMask(mask: NailMask, radius: Int): NailMask {
            if (radius <= 0 || mask.width <= 0 || mask.height <= 0) return mask
            val w = mask.width
            val h = mask.height
            val src = IntArray(w * h) { mask.alpha[it].toInt() and 0xFF }
            val horizontal = IntArray(w * h)
            val span = 2 * radius + 1
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until w) {
                    var sum = 0
                    for (d in -radius..radius) {
                        val xx = (x + d).coerceIn(0, w - 1)
                        sum += src[row + xx]
                    }
                    horizontal[row + x] = sum / span
                }
            }
            val out = ByteArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    var sum = 0
                    for (d in -radius..radius) {
                        val yy = (y + d).coerceIn(0, h - 1)
                        sum += horizontal[yy * w + x]
                    }
                    val i = y * w + x
                    out[i] = minOf(src[i], sum / span).toByte()
                }
            }
            return mask.copy(alpha = out)
        }

        private fun red(c: Int): Int = (c shr 16) and 0xFF
        private fun green(c: Int): Int = (c shr 8) and 0xFF
        private fun blue(c: Int): Int = c and 0xFF
        private fun alpha(c: Int): Int = (c ushr 24) and 0xFF
        private fun argb(a: Int, r: Int, g: Int, b: Int): Int =
            (a shl 24) or (r shl 16) or (g shl 8) or b

        private fun mix(from: Int, to: Int, t: Float): Int =
            (from + (to - from) * t).toInt().coerceIn(0, 255)

        private fun luminance(r: Int, g: Int, b: Int): Float =
            LUMA_R * r + LUMA_G * g + LUMA_B * b
    }
}

private data class VisibleMaskWindow(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
    val maskOffsetX: Int,
    val maskOffsetY: Int,
) {
    val pixelCount: Int get() = width * height
}
