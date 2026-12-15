package br.com.unhasdequecor.data.vision.nail

import br.com.unhasdequecor.data.vision.HandLandmarks
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Recupera unhas que as janelas por dedo perderam, a partir da probabilidade do
 * modelo na foto inteira ([NailProbabilityField]).
 *
 * Nas fotos de perto (unhas grandes) e com dedos dobrados os pontos do MediaPipe
 * caem fora da unha: a janela do dedo é recusada ou não contém a placa, e a unha
 * fica sem cor, embora o modelo a encontre com nitidez na foto toda. Aqui cada mancha
 * compacta do modelo que não cobre uma unha já achada vira uma unha nova, ligada ao
 * dedo livre cuja ponta está mais perto. Nunca passa de 5 unhas por mão.
 */
internal object WholeFrameNailRecovery {

    fun recover(
        field: NailProbabilityField,
        existing: List<DetectedNail>,
        landmarks: HandLandmarks,
        maxNails: Int = MAX_NAILS,
    ): List<DetectedNail> {
        val slots = maxNails - existing.size
        if (slots <= 0) return emptyList()
        val freeFingers = Finger.ALL.filter { finger -> existing.none { it.finger == finger } }
        if (freeFingers.isEmpty()) return emptyList()

        val labels = IntArray(field.gridWidth * field.gridHeight)
        val components = label(field, labels)
        if (components.isEmpty()) return emptyList()

        val imageArea = field.imageWidth.toFloat() * field.imageHeight.toFloat()
        val cellArea = 1f / (field.scaleX * field.scaleY)
        val candidates = components.filter { comp ->
            val areaShare = comp.cells.size * cellArea / imageArea
            comp.cells.size >= MIN_CELLS &&
                areaShare in MIN_AREA_SHARE..MAX_AREA_SHARE &&
                comp.cells.size.toFloat() / comp.bboxCells() >= MIN_COMPACTNESS &&
                overlapShare(comp, field, existing) <= MAX_OVERLAP_SHARE
        }.sortedByDescending { it.probabilitySum }.take(min(slots, freeFingers.size))
        if (candidates.isEmpty()) return emptyList()

        val assignment = assignFingers(candidates, freeFingers, field, landmarks)
        return candidates.mapIndexedNotNull { index, comp ->
            val finger = assignment[index] ?: return@mapIndexedNotNull null
            buildNail(comp, finger, field, labels, landmarks)
        }
    }

    internal class Component(val label: Int) {
        val cells = ArrayList<Int>()
        var probabilitySum = 0f
        var minX = Int.MAX_VALUE
        var minY = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var maxY = Int.MIN_VALUE

        fun bboxCells(): Int = (maxX - minX + 1) * (maxY - minY + 1)
    }

    private fun label(field: NailProbabilityField, labels: IntArray): List<Component> {
        val width = field.gridWidth
        val components = ArrayList<Component>()
        val queue = IntArray(field.usedWidth * field.usedHeight)
        for (startY in 0 until field.usedHeight) {
            for (startX in 0 until field.usedWidth) {
                val start = startY * width + startX
                if (labels[start] != 0 || field.probability[start] < THRESHOLD) continue
                val comp = Component(components.size + 1)
                labels[start] = comp.label
                var head = 0
                var tail = 0
                queue[tail++] = start
                while (head < tail) {
                    val cell = queue[head++]
                    val x = cell % width
                    val y = cell / width
                    comp.cells += cell
                    comp.probabilitySum += field.probability[cell]
                    comp.minX = min(comp.minX, x)
                    comp.maxX = max(comp.maxX, x)
                    comp.minY = min(comp.minY, y)
                    comp.maxY = max(comp.maxY, y)
                    for (dir in 0 until 4) {
                        val nx = x + DX[dir]
                        val ny = y + DY[dir]
                        if (nx !in 0 until field.usedWidth || ny !in 0 until field.usedHeight) continue
                        val next = ny * width + nx
                        if (labels[next] != 0 || field.probability[next] < THRESHOLD) continue
                        labels[next] = comp.label
                        queue[tail++] = next
                    }
                }
                components += comp
            }
        }
        return components
    }

    private fun cellCenterX(cell: Int, field: NailProbabilityField): Float =
        (cell % field.gridWidth + 0.5f) / field.scaleX

    private fun cellCenterY(cell: Int, field: NailProbabilityField): Float =
        (cell / field.gridWidth + 0.5f) / field.scaleY

    /** Parte da mancha que já está pintada por uma unha achada pelo caminho por dedo. */
    private fun overlapShare(comp: Component, field: NailProbabilityField, existing: List<DetectedNail>): Float {
        if (existing.isEmpty()) return 0f
        var covered = 0
        for (cell in comp.cells) {
            val x = cellCenterX(cell, field).toInt()
            val y = cellCenterY(cell, field).toInt()
            if (existing.any { it.mask.coverageAt(x - it.mask.originX, y - it.mask.originY) >= SOLID_ALPHA }) covered++
        }
        return covered.toFloat() / comp.cells.size
    }

    private fun centroid(comp: Component, field: NailProbabilityField): ImageCoordinates.PixelPoint {
        var sx = 0f
        var sy = 0f
        for (cell in comp.cells) {
            sx += cellCenterX(cell, field)
            sy += cellCenterY(cell, field)
        }
        return ImageCoordinates.PixelPoint(sx / comp.cells.size, sy / comp.cells.size)
    }

    private fun landmarkPx(landmarks: HandLandmarks, index: Int, field: NailProbabilityField): ImageCoordinates.PixelPoint {
        val p = landmarks.point(index)
        return ImageCoordinates.PixelPoint(p.x * field.imageWidth, p.y * field.imageHeight)
    }

    /** Liga cada mancha ao dedo livre de ponta mais próxima (guloso pela menor distância). */
    private fun assignFingers(
        candidates: List<Component>,
        freeFingers: List<Finger>,
        field: NailProbabilityField,
        landmarks: HandLandmarks,
    ): Array<Finger?> {
        val centers = candidates.map { centroid(it, field) }
        val pairs = ArrayList<Triple<Float, Int, Finger>>()
        centers.forEachIndexed { index, center ->
            for (finger in freeFingers) {
                val tip = landmarkPx(landmarks, finger.tipIndex, field)
                pairs += Triple(ImageCoordinates.distancePx(center, tip), index, finger)
            }
        }
        pairs.sortBy { it.first }
        val result = arrayOfNulls<Finger>(candidates.size)
        val used = HashSet<Finger>()
        for ((_, index, finger) in pairs) {
            if (result[index] != null || finger in used) continue
            result[index] = finger
            used += finger
        }
        return result
    }

    private fun buildNail(
        comp: Component,
        finger: Finger,
        field: NailProbabilityField,
        labels: IntArray,
        landmarks: HandLandmarks,
    ): DetectedNail? {
        val left = floor((comp.minX - 1).coerceAtLeast(0) / field.scaleX).toInt().coerceIn(0, field.imageWidth - 1)
        val top = floor((comp.minY - 1).coerceAtLeast(0) / field.scaleY).toInt().coerceIn(0, field.imageHeight - 1)
        val right = ceil((comp.maxX + 2) / field.scaleX).toInt().coerceIn(left + 1, field.imageWidth)
        val bottom = ceil((comp.maxY + 2) / field.scaleY).toInt().coerceIn(top + 1, field.imageHeight)
        val width = right - left
        val height = bottom - top
        val alpha = ByteArray(width * height)
        var solid = 0
        val maxGx = field.usedWidth - 1
        val maxGy = field.usedHeight - 1
        for (y in 0 until height) {
            val gy = ((top + y + 0.5f) * field.scaleY - 0.5f).coerceIn(0f, maxGy.toFloat())
            val y0 = gy.toInt()
            val y1 = min(y0 + 1, maxGy)
            val fy = gy - y0
            for (x in 0 until width) {
                val gx = ((left + x + 0.5f) * field.scaleX - 0.5f).coerceIn(0f, maxGx.toFloat())
                val x0 = gx.toInt()
                val x1 = min(x0 + 1, maxGx)
                val fx = gx - x0
                // Só a própria mancha: a célula mais próxima não pode ser de outra unha.
                val nearest = labels[gy.roundToInt() * field.gridWidth + gx.roundToInt()]
                if (nearest != 0 && nearest != comp.label) continue
                val p = (field.at(x0, y0) * (1f - fx) + field.at(x1, y0) * fx) * (1f - fy) +
                    (field.at(x0, y1) * (1f - fx) + field.at(x1, y1) * fx) * fy
                val a = ((p - EDGE_LOW) / (EDGE_HIGH - EDGE_LOW)).coerceIn(0f, 1f)
                if (a <= 0f) continue
                val value = (a * 255f).roundToInt()
                alpha[y * width + x] = value.toByte()
                if (value >= SOLID_ALPHA) solid++
            }
        }
        if (solid < MIN_SOLID_PIXELS) return null
        val hull = componentHull(alpha, width, height, left, top) ?: return null

        val center = centroid(comp, field)
        val dip = landmarkPx(landmarks, finger.dipIndex, field)
        val tip = landmarkPx(landmarks, finger.tipIndex, field)
        var dx = tip.x - dip.x
        var dy = tip.y - dip.y
        val norm = hypot(dx, dy)
        if (norm < 1f) {
            dx = 0f
            dy = -1f
        } else {
            dx /= norm
            dy /= norm
        }
        var minAlong = Float.MAX_VALUE
        var maxAlong = -Float.MAX_VALUE
        var minAcross = Float.MAX_VALUE
        var maxAcross = -Float.MAX_VALUE
        for (point in hull) {
            val rx = point.x - center.x
            val ry = point.y - center.y
            val along = rx * dx + ry * dy
            val across = -rx * dy + ry * dx
            minAlong = min(minAlong, along)
            maxAlong = max(maxAlong, along)
            minAcross = min(minAcross, across)
            maxAcross = max(maxAcross, across)
        }
        val length = (maxAlong - minAlong).coerceAtLeast(1f)
        val widthPx = (maxAcross - minAcross).coerceAtLeast(1f)
        val roi = NailRoi(
            finger = finger,
            bounds = ImageCoordinates.PixelRect(left, top, right, bottom),
            polygon = hull,
            axisFromDip = ImageCoordinates.PixelPoint(center.x + dx * minAlong, center.y + dy * minAlong),
            axisToTip = ImageCoordinates.PixelPoint(center.x + dx * maxAlong, center.y + dy * maxAlong),
            lengthPx = length,
            widthPx = widthPx,
            rotationDegrees = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat(),
            geometricConfidence = RECOVERED_GEOMETRIC_CONFIDENCE,
        )
        val meanProbability = comp.probabilitySum / comp.cells.size
        val confidence = (GEO_WEIGHT * RECOVERED_GEOMETRIC_CONFIDENCE + SEG_WEIGHT * meanProbability).coerceIn(0f, 1f)
        return DetectedNail(
            finger = finger,
            roi = roi,
            mask = NailMask(
                width = width,
                height = height,
                alpha = alpha,
                originX = left,
                originY = top,
                boundaryPolygon = hull,
            ),
            confidence = confidence,
        )
    }

    const val MAX_NAILS = 5
    private const val THRESHOLD = 0.5f
    private const val EDGE_LOW = 0.4f
    private const val EDGE_HIGH = 0.6f
    private const val SOLID_ALPHA = 128
    private const val MIN_CELLS = 4
    private const val MIN_SOLID_PIXELS = 16
    private const val MIN_AREA_SHARE = 0.0004f
    private const val MAX_AREA_SHARE = 0.12f
    private const val MIN_COMPACTNESS = 0.45f
    private const val MAX_OVERLAP_SHARE = 0.2f
    private const val RECOVERED_GEOMETRIC_CONFIDENCE = 0.5f
    private const val GEO_WEIGHT = 0.65f
    private const val SEG_WEIGHT = 0.35f
    private val DX = intArrayOf(1, -1, 0, 0)
    private val DY = intArrayOf(0, 0, 1, -1)
}
