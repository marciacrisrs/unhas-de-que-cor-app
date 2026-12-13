package br.com.unhasdequecor.data.vision.nail

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Makes sure one nail plate is painted for one finger only.
 *
 * Each finger is segmented independently, so two fingers can still claim the
 * same plate (for example a thumb whose own plate is out of view picking the
 * index plate inside its context crop). When two masks overlap by more than
 * [OVERLAP_FRACTION] of the smaller one, the plate stays with the finger whose
 * fingertip landmark is closest to the shared area; the other finger is
 * dropped and reported, which is an honest miss instead of a double paint.
 */
object NailMaskConflictResolver {

    data class Resolution(val kept: List<DetectedNail>, val dropped: List<DetectedNail>)

    fun resolve(nails: List<DetectedNail>): Resolution {
        if (nails.size < 2) return Resolution(nails, emptyList())
        val dropped = mutableSetOf<Int>()
        for (i in nails.indices) {
            for (j in i + 1 until nails.size) {
                if (i in dropped || j in dropped) continue
                val shared = sharedArea(nails[i].mask, nails[j].mask) ?: continue
                val smaller = min(solidPixels(nails[i].mask), solidPixels(nails[j].mask)).coerceAtLeast(1)
                if (shared.pixels < smaller * OVERLAP_FRACTION) continue
                val distanceI = tipDistance(nails[i], shared)
                val distanceJ = tipDistance(nails[j], shared)
                dropped += if (distanceI <= distanceJ) j else i
            }
        }
        return Resolution(
            kept = nails.filterIndexed { index, _ -> index !in dropped },
            dropped = nails.filterIndexed { index, _ -> index in dropped },
        )
    }

    internal class SharedArea(val pixels: Int, val centroidX: Float, val centroidY: Float)

    /** Pixels solid in both masks, in image coordinates, or null when they do not touch. */
    internal fun sharedArea(a: NailMask, b: NailMask): SharedArea? {
        val left = max(a.originX, b.originX)
        val top = max(a.originY, b.originY)
        val right = min(a.originX + a.width, b.originX + b.width)
        val bottom = min(a.originY + a.height, b.originY + b.height)
        if (left >= right || top >= bottom) return null
        var count = 0
        var sumX = 0.0
        var sumY = 0.0
        for (y in top until bottom) {
            for (x in left until right) {
                if (a.coverageAt(x - a.originX, y - a.originY) < SOLID_ALPHA) continue
                if (b.coverageAt(x - b.originX, y - b.originY) < SOLID_ALPHA) continue
                count += 1
                sumX += x + PIXEL_CENTER
                sumY += y + PIXEL_CENTER
            }
        }
        if (count == 0) return null
        return SharedArea(count, (sumX / count).toFloat(), (sumY / count).toFloat())
    }

    private fun solidPixels(mask: NailMask): Int = mask.alpha.count { (it.toInt() and ALPHA_MASK) >= SOLID_ALPHA }

    private fun tipDistance(nail: DetectedNail, shared: SharedArea): Float =
        hypot(
            (nail.roi.axisToTip.x - shared.centroidX).toDouble(),
            (nail.roi.axisToTip.y - shared.centroidY).toDouble(),
        ).toFloat()

    /** Fraction of the smaller mask that must be shared before it counts as the same plate. */
    internal const val OVERLAP_FRACTION = 0.3f

    private const val SOLID_ALPHA = 128
    private const val ALPHA_MASK = 0xFF
    private const val PIXEL_CENTER = 0.5f
}
