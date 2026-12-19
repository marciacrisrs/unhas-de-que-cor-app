package br.com.unhasdequecor.data.vision.nail

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Final spatial safety barrier between segmentation and recolor.
 *
 * The segmenter may refine the anatomical prior from image evidence. When a
 * refined boundary is present on the mask, that boundary is the safety fence;
 * otherwise we fall back to the original ROI polygon for legacy masks.
 *
 * The learned mask's own hull cannot stop a blob the model spread over the
 * tip of a thumb seen from the side. For the thumb, a mask much larger than the
 * estimated plate is also held inside a band around the nail axis
 * ([ThumbBand]); the tip side stays open because long nails pass the fingertip.
 */
object NailPlateMaskBoundaryGuard {

    fun clamp(mask: NailMask, roi: NailRoi): NailMask {
        if (mask.alpha.none { (it.toInt() and ALPHA_MASK) != 0 }) return mask

        val sourcePolygon = mask.boundaryPolygon ?: roi.polygon
        val polygon = sourcePolygon.map { point ->
            ImageCoordinates.PixelPoint(
                x = point.x - mask.originX,
                y = point.y - mask.originY,
            )
        }
        if (polygon.size < MIN_POLYGON_POINTS) return mask
        val band = if (mask.boundaryPolygon != null && oversizedThumb(mask, roi)) ThumbBand.of(roi, mask) else null

        val alpha = mask.alpha.copyOf()
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                val index = y * mask.width + x
                if ((alpha[index].toInt() and ALPHA_MASK) == 0) continue
                val px = x + PIXEL_CENTER
                val py = y + PIXEL_CENTER
                if (!pointInPolygon(px, py, polygon) || (band != null && !band.contains(px, py))) {
                    alpha[index] = 0
                }
            }
        }
        return if (alpha.contentEquals(mask.alpha)) {
            mask
        } else {
            mask.copy(alpha = alpha)
        }
    }

    /** Thumb mask whose solid area passes [OVERSIZE_COVERAGE] × the estimated plate. */
    internal fun oversizedThumb(mask: NailMask, roi: NailRoi): Boolean {
        if (roi.finger != Finger.THUMB) return false
        val plateArea = (roi.lengthPx * roi.widthPx).coerceAtLeast(1f)
        return mask.width * mask.height * mask.filledRatio() > plateArea * OVERSIZE_COVERAGE
    }

    /**
     * Band around the nail axis in mask coordinates: up to [BAND_LATERAL] × half
     * the plate width to each side, and up to [BAND_PROXIMAL] × the plate length
     * below the estimated cuticle. Open toward the tip.
     */
    internal class ThumbBand(
        private val tipX: Float,
        private val tipY: Float,
        private val dirX: Float,
        private val dirY: Float,
        private val maxLateral: Float,
        private val minAlong: Float,
    ) {
        fun contains(x: Float, y: Float): Boolean {
            val dx = x - tipX
            val dy = y - tipY
            val along = dx * dirX + dy * dirY
            val lateral = abs(dx * dirY - dy * dirX)
            return lateral <= maxLateral && along >= minAlong
        }

        companion object {
            fun of(roi: NailRoi, mask: NailMask): ThumbBand? {
                val ax = roi.axisToTip.x - roi.axisFromDip.x
                val ay = roi.axisToTip.y - roi.axisFromDip.y
                val norm = hypot(ax, ay)
                if (norm < MIN_AXIS_PX || roi.widthPx <= 0f || roi.lengthPx <= 0f) return null
                return ThumbBand(
                    tipX = roi.axisToTip.x - mask.originX,
                    tipY = roi.axisToTip.y - mask.originY,
                    dirX = ax / norm,
                    dirY = ay / norm,
                    maxLateral = roi.widthPx / 2f * BAND_LATERAL,
                    minAlong = -roi.lengthPx * (1f + BAND_PROXIMAL),
                )
            }
        }
    }

    internal fun pointInPolygon(
        x: Float,
        y: Float,
        polygon: List<ImageCoordinates.PixelPoint>,
    ): Boolean {
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val xi = polygon[i].x
            val yi = polygon[i].y
            val xj = polygon[j].x
            val yj = polygon[j].y
            val denominator = (yj - yi).takeIf { abs(it) > EPSILON } ?: EPSILON
            val intersects = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / denominator + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    // Medidos no conjunto de 58 fotos × 7 condições e nos quadros do vídeo de 19/12.
    internal const val OVERSIZE_COVERAGE = 1.5f
    internal const val BAND_LATERAL = 1.3f
    internal const val BAND_PROXIMAL = 0.25f
    private const val MIN_AXIS_PX = 1f
    private const val ALPHA_MASK = 0xFF
    private const val EPSILON = 1e-5f
    private const val MIN_POLYGON_POINTS = 3
    private const val PIXEL_CENTER = 0.5f
}
