package br.com.unhasdequecor.domain.recommendation

import br.com.unhasdequecor.domain.model.NailColor
import br.com.unhasdequecor.domain.model.RealPolish
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Acha o esmalte real mais parecido com uma cor do app.
 *
 * Compara os tons no espaço CIELAB (distância ΔE 1976). Acima de [maxDeltaE] as cores já são
 * diferentes a olho nu, e o app prefere não sugerir nada a sugerir um esmalte errado. Esmaltes com
 * tom estimado pela foto do frasco ([RealPolish.estimated]) só entram até [maxDeltaEEstimated], mais
 * apertado, porque o tom de referência já carrega erro.
 */
class RealPolishMatcher(
    private val polishes: List<RealPolish>,
    private val maxDeltaE: Double = DEFAULT_MAX_DELTA_E,
    private val maxDeltaEEstimated: Double = DEFAULT_MAX_DELTA_E_ESTIMATED,
) {
    fun closestTo(color: NailColor): RealPolish? = closestTo(color.hex)

    fun closestTo(argb: Long): RealPolish? {
        val target = toLab(argb)
        return polishes
            .map { it to deltaE(target, toLab(it.hex)) }
            .filter { (polish, distance) -> distance <= limitFor(polish) }
            .minByOrNull { (_, distance) -> distance }
            ?.first
    }

    private fun limitFor(polish: RealPolish): Double = if (polish.estimated) maxDeltaEEstimated else maxDeltaE

    companion object {
        const val DEFAULT_MAX_DELTA_E = 13.0
        const val DEFAULT_MAX_DELTA_E_ESTIMATED = 8.0

        private const val CHANNEL_MAX = 255.0
        private const val SRGB_LINEAR_LIMIT = 0.04045
        private const val SRGB_OFFSET = 0.055
        private const val SRGB_SCALE = 1.055
        private const val SRGB_GAMMA = 2.4
        private const val SRGB_LINEAR_DIVISOR = 12.92
        private const val WHITE_X = 0.95047
        private const val WHITE_Z = 1.08883
        private const val LAB_EPSILON = 0.008856
        private const val LAB_KAPPA_SLOPE = 7.787
        private const val LAB_KAPPA_OFFSET = 16.0 / 116.0
        private const val L_SCALE = 116.0
        private const val L_OFFSET = 16.0
        private const val A_SCALE = 500.0
        private const val B_SCALE = 200.0
        private const val RED_SHIFT = 16
        private const val GREEN_SHIFT = 8
        private const val BYTE_MASK = 0xFFL

        internal fun toLab(argb: Long): DoubleArray {
            val r = linear(((argb shr RED_SHIFT) and BYTE_MASK) / CHANNEL_MAX)
            val g = linear(((argb shr GREEN_SHIFT) and BYTE_MASK) / CHANNEL_MAX)
            val b = linear((argb and BYTE_MASK) / CHANNEL_MAX)
            val x = (r * 0.4124 + g * 0.3576 + b * 0.1805) / WHITE_X
            val y = r * 0.2126 + g * 0.7152 + b * 0.0722
            val z = (r * 0.0193 + g * 0.1192 + b * 0.9505) / WHITE_Z
            val fx = labCurve(x)
            val fy = labCurve(y)
            val fz = labCurve(z)
            return doubleArrayOf(L_SCALE * fy - L_OFFSET, A_SCALE * (fx - fy), B_SCALE * (fy - fz))
        }

        internal fun deltaE(first: DoubleArray, second: DoubleArray): Double {
            val dl = first[0] - second[0]
            val da = first[1] - second[1]
            val db = first[2] - second[2]
            return sqrt(dl * dl + da * da + db * db)
        }

        private fun linear(channel: Double): Double =
            if (channel > SRGB_LINEAR_LIMIT) {
                ((channel + SRGB_OFFSET) / SRGB_SCALE).pow(SRGB_GAMMA)
            } else {
                channel / SRGB_LINEAR_DIVISOR
            }

        private fun labCurve(value: Double): Double =
            if (value > LAB_EPSILON) cbrt(value) else LAB_KAPPA_SLOPE * value + LAB_KAPPA_OFFSET
    }
}
