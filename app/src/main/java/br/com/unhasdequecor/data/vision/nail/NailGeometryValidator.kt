package br.com.unhasdequecor.data.vision.nail

import kotlin.math.abs

/**
 * Deterministic safety barrier for live nail geometry.
 *
 * The tracker may smooth or predict a detection, but it must never turn a
 * degenerate ROI/mask pair into a renderable nail.
 */
object NailGeometryValidator {
    enum class Reason {
        VALID,
        ROI_TOO_SMALL,
        ROI_TOO_LARGE,
        ROI_ASPECT_INVALID,
        NAIL_DIMENSIONS_INVALID,
        AXIS_TOO_SHORT,
        MASK_INVALID,
        MASK_ROI_MISMATCH,
    }

    data class Result(
        val valid: Boolean,
        val reason: Reason,
    )

    fun validate(nail: DetectedNail): Result {
        val roi = nail.roi
        val boundsWidth = roi.bounds.width()
        val boundsHeight = roi.bounds.height()

        if (hasInvalidNailDimensions(roi)) {
            return Result(false, Reason.NAIL_DIMENSIONS_INVALID)
        }

        if (boundsWidth < MIN_ROI_WIDTH_PX || boundsHeight < MIN_ROI_HEIGHT_PX) {
            return Result(false, Reason.ROI_TOO_SMALL)
        }
        if (boundsWidth > MAX_ROI_DIMENSION_PX || boundsHeight > MAX_ROI_DIMENSION_PX) {
            return Result(false, Reason.ROI_TOO_LARGE)
        }

        val aspect = maxOf(boundsWidth, boundsHeight).toFloat() /
            minOf(boundsWidth, boundsHeight).coerceAtLeast(1).toFloat()
        if (aspect > MAX_ROI_ASPECT_RATIO) {
            return Result(false, Reason.ROI_ASPECT_INVALID)
        }

        val axisLength = ImageCoordinates.distancePx(roi.axisFromDip, roi.axisToTip)
        if (axisLength < MIN_AXIS_LENGTH_PX) {
            return Result(false, Reason.AXIS_TOO_SHORT)
        }

        val mask = nail.mask
        if (hasInvalidMask(mask)) {
            return Result(false, Reason.MASK_INVALID)
        }

        if (hasMaskRoiMismatch(mask, roi)) {
            return Result(false, Reason.MASK_ROI_MISMATCH)
        }

        return Result(true, Reason.VALID)
    }

    private fun hasInvalidNailDimensions(roi: NailRoi): Boolean =
        roi.lengthPx < NailPlateCalibration.MIN_NAIL_LEN_PX ||
            roi.lengthPx > NailPlateCalibration.MAX_NAIL_LEN_PX ||
            roi.widthPx < NailPlateCalibration.MIN_NAIL_WID_PX ||
            roi.widthPx > NailPlateCalibration.MAX_NAIL_WID_PX

    private fun hasInvalidMask(mask: NailMask): Boolean =
        hasInvalidMaskDimensions(mask) || mask.alpha.size != mask.width * mask.height

    private fun hasInvalidMaskDimensions(mask: NailMask): Boolean =
        mask.width < MIN_MASK_DIMENSION_PX ||
            mask.height < MIN_MASK_DIMENSION_PX ||
            mask.width > MAX_MASK_DIMENSION_PX ||
            mask.height > MAX_MASK_DIMENSION_PX

    /**
     * A máscara precisa começar na ROI (segmentadores geométricos) ou cobrir uma janela que
     * contém a ROI (o [TfliteNailPlateSegmenter] recorta com contexto em volta), sem ser
     * desproporcional a ela. Antes só aceitava a mesma origem, o que descartava toda unha do
     * modelo TFLite no ao vivo.
     */
    private fun hasMaskRoiMismatch(mask: NailMask, roi: NailRoi): Boolean {
        val b = roi.bounds
        val sameOrigin = abs(mask.originX - b.left) <= MAX_ORIGIN_DELTA_PX &&
            abs(mask.originY - b.top) <= MAX_ORIGIN_DELTA_PX
        val containsRoi = mask.originX <= b.left + MAX_ORIGIN_DELTA_PX &&
            mask.originY <= b.top + MAX_ORIGIN_DELTA_PX &&
            mask.originX + mask.width >= b.right - MAX_ORIGIN_DELTA_PX &&
            mask.originY + mask.height >= b.bottom - MAX_ORIGIN_DELTA_PX
        if (!sameOrigin && !containsRoi) return true
        return mask.width > b.width() * MAX_MASK_TO_ROI_RATIO + MASK_SLACK_PX ||
            mask.height > b.height() * MAX_MASK_TO_ROI_RATIO + MASK_SLACK_PX
    }

    private const val MIN_ROI_WIDTH_PX = 10
    private const val MIN_ROI_HEIGHT_PX = 14
    private const val MAX_ROI_DIMENSION_PX = 220
    private const val MAX_ROI_ASPECT_RATIO = 8f
    private const val MIN_AXIS_LENGTH_PX = 10f
    private const val MIN_MASK_DIMENSION_PX = 8
    // ROI máxima (220) × contexto do TFLite (1,75) com folga de arredondamento.
    private const val MAX_MASK_DIMENSION_PX = 400
    private const val MAX_MASK_TO_ROI_RATIO = 2f
    private const val MASK_SLACK_PX = 4
    private const val MAX_ORIGIN_DELTA_PX = 1
}
