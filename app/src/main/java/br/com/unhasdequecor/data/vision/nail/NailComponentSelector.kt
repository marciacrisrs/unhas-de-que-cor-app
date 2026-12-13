package br.com.unhasdequecor.data.vision.nail

import br.com.unhasdequecor.data.vision.nail.ImageCoordinates.PixelPoint
import kotlin.math.hypot
import kotlin.math.max

/**
 * Picks, from a soft segmentation field, the connected component that belongs
 * to the finger described by [NailRoi].
 *
 * The model is run on a context crop (ROI × 1.75) that often contains the
 * neighbouring nail too. Selecting "the component under the axis midpoint, or
 * else the largest one" made a finger whose midpoint fell on skin (typically
 * the thumb, or any finger seen from the back in a closed hand) take the
 * neighbour's nail, so the same plate was painted twice and the real plate was
 * left unpainted.
 *
 * Here every component is scored against the anatomical prior instead:
 * overlap with the ROI plate polygon plus proximity to the fingertip landmark.
 * A component that neither touches the prior nor lies within reach of the tip
 * is never chosen, so a miss is reported as a miss instead of borrowing a
 * neighbour's plate. Landmarks only localize; coverage still comes from the
 * model.
 */
object NailComponentSelector {

    /** Soft probability field (0..255) of a crop whose top-left is ([originX], [originY]) in image space. */
    class Field(
        val alpha: ByteArray,
        val width: Int,
        val height: Int,
        val originX: Int,
        val originY: Int,
    ) {
        init {
            require(width > 0 && height > 0)
            require(alpha.size == width * height)
        }
    }

    /**
     * Returns a copy of [field].alpha keeping only the selected component, or
     * null when no component matches the finger at any threshold.
     */
    fun select(
        field: Field,
        roi: NailRoi,
        thresholds: IntArray = DEFAULT_THRESHOLDS,
        minComponentPixels: Int = DEFAULT_MIN_COMPONENT_PIXELS,
    ): ByteArray? {
        val prior = rasterizePrior(field, roi.polygon)
        val priorPixels = prior.count { it }.coerceAtLeast(1)
        val tipX = roi.axisToTip.x - field.originX
        val tipY = roi.axisToTip.y - field.originY
        val reach = max(roi.lengthPx, roi.widthPx) * REACH_FACTOR
        for (threshold in thresholds) {
            val best = bestComponent(
                field = field,
                threshold = threshold,
                prior = prior,
                priorPixels = priorPixels,
                tipX = tipX,
                tipY = tipY,
                reach = reach,
                minComponentPixels = minComponentPixels,
            ) ?: continue
            val result = ByteArray(field.alpha.size)
            for (index in best) result[index] = field.alpha[index]
            return result
        }
        return null
    }

    private class Candidate(val pixels: IntArray, val overlap: Float, val tipDistance: Float) {
        fun score(reach: Float): Float = overlap + (1f - tipDistance / reach).coerceAtLeast(0f)
    }

    private fun bestComponent(
        field: Field,
        threshold: Int,
        prior: BooleanArray,
        priorPixels: Int,
        tipX: Float,
        tipY: Float,
        reach: Float,
        minComponentPixels: Int,
    ): IntArray? {
        val width = field.width
        val height = field.height
        val binary = BooleanArray(field.alpha.size) { (field.alpha[it].toInt() and ALPHA_MASK) >= threshold }
        val visited = BooleanArray(binary.size)
        val queue = IntArray(binary.size)
        var best: Candidate? = null
        var bestScore = 0f
        for (start in binary.indices) {
            if (!binary[start] || visited[start]) continue
            var head = 0
            var tail = 0
            queue[tail++] = start
            visited[start] = true
            var overlap = 0
            var nearest = Float.MAX_VALUE
            while (head < tail) {
                val current = queue[head++]
                val x = current % width
                val y = current / width
                if (prior[current]) overlap += 1
                val distance = hypot((x + PIXEL_CENTER - tipX).toDouble(), (y + PIXEL_CENTER - tipY).toDouble()).toFloat()
                if (distance < nearest) nearest = distance
                if (x > 0) tail = visit(current - 1, binary, visited, queue, tail)
                if (x + 1 < width) tail = visit(current + 1, binary, visited, queue, tail)
                if (y > 0) tail = visit(current - width, binary, visited, queue, tail)
                if (y + 1 < height) tail = visit(current + width, binary, visited, queue, tail)
            }
            if (tail < minComponentPixels) continue
            val overlapRatio = overlap.toFloat() / priorPixels
            if (nearest > reach && overlapRatio < MIN_PRIOR_OVERLAP) continue
            val candidate = Candidate(queue.copyOf(tail), overlapRatio, nearest)
            val score = candidate.score(reach)
            if (score > bestScore) {
                best = candidate
                bestScore = score
            }
        }
        return best?.pixels
    }

    private fun visit(index: Int, binary: BooleanArray, visited: BooleanArray, queue: IntArray, tail: Int): Int {
        if (!binary[index] || visited[index]) return tail
        visited[index] = true
        queue[tail] = index
        return tail + 1
    }

    internal fun rasterizePrior(field: Field, polygon: List<PixelPoint>): BooleanArray {
        val prior = BooleanArray(field.alpha.size)
        if (polygon.size < MIN_POLYGON_POINTS) return prior
        val local = polygon.map { PixelPoint(it.x - field.originX, it.y - field.originY) }
        for (y in 0 until field.height) {
            for (x in 0 until field.width) {
                prior[y * field.width + x] = contains(local, x + PIXEL_CENTER, y + PIXEL_CENTER)
            }
        }
        return prior
    }

    private fun contains(polygon: List<PixelPoint>, x: Float, y: Float): Boolean {
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[j]
            if ((a.y > y) != (b.y > y) && x < (b.x - a.x) * (y - a.y) / (b.y - a.y) + a.x) {
                inside = !inside
            }
            j = i
        }
        return inside
    }

    val DEFAULT_THRESHOLDS = intArrayOf(128, 96, 64)
    const val DEFAULT_MIN_COMPONENT_PIXELS = 12

    /** Max distance (× plate size) from the fingertip for a component with no prior overlap. */
    internal const val REACH_FACTOR = 0.9f

    /** Overlap with the prior polygon that keeps a far component eligible. */
    internal const val MIN_PRIOR_OVERLAP = 0.05f

    private const val ALPHA_MASK = 0xFF
    private const val PIXEL_CENTER = 0.5f
    private const val MIN_POLYGON_POINTS = 3
}
