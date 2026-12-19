package br.com.unhasdequecor.data.vision.nail

/**
 * Fecha buracos e "mordidas" dentro da máscara da unha.
 *
 * O modelo às vezes deixa de fora pedaços do meio da unha, e a pele aparece no meio da
 * tinta. Um pixel dentro do contorno convexo da máscara (a cerca do
 * [NailPlateMaskBoundaryGuard]) é pintado quando há unha dos dois lados dele na mesma
 * linha ou na mesma coluna. Completar o contorno inteiro pintava pele na borda.
 *
 * Fica como está quando o contorno passa de [MAX_HULL_PLATE_COVERAGE] × a placa estimada
 * (a máscara já se espalhou pela pele) ou quando a máscara cobre menos de [MIN_SOLIDITY]
 * do contorno (são pedaços separados, não uma unha com falhas). O polegar fica de fora.
 */
internal object NailMaskConcavityFill {

    fun fill(mask: NailMask, roi: NailRoi): NailMask {
        // Polegar de lado: o contorno pega a pele de cima da unha, e preencher junta as duas.
        if (roi.finger == Finger.THUMB) return mask
        val hull = mask.boundaryPolygon ?: return mask
        if (hull.size < MIN_POLYGON_POINTS) return mask
        val local = hull.map {
            ImageCoordinates.PixelPoint(x = it.x - mask.originX, y = it.y - mask.originY)
        }
        val inside = BooleanArray(mask.width * mask.height)
        var hullPixels = 0
        var solidPixels = 0
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                if (!NailPlateMaskBoundaryGuard.pointInPolygon(x + PIXEL_CENTER, y + PIXEL_CENTER, local)) continue
                val index = y * mask.width + x
                inside[index] = true
                hullPixels++
                if ((mask.alpha[index].toInt() and ALPHA_MASK) >= SOLID) solidPixels++
            }
        }
        if (hullPixels == 0 || solidPixels >= hullPixels) return mask
        val plateArea = (roi.lengthPx * roi.widthPx).coerceAtLeast(1f)
        if (hullPixels > plateArea * MAX_HULL_PLATE_COVERAGE) return mask
        if (solidPixels.toFloat() / hullPixels < MIN_SOLIDITY) return mask

        val solid = BooleanArray(mask.alpha.size) { (mask.alpha[it].toInt() and ALPHA_MASK) >= SOLID }
        val rowFirst = IntArray(mask.height) { -1 }
        val rowLast = IntArray(mask.height) { -1 }
        val colFirst = IntArray(mask.width) { -1 }
        val colLast = IntArray(mask.width) { -1 }
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                if (!solid[y * mask.width + x]) continue
                if (rowFirst[y] < 0) rowFirst[y] = x
                rowLast[y] = x
                if (colFirst[x] < 0) colFirst[x] = y
                colLast[x] = y
            }
        }
        val alpha = mask.alpha.copyOf()
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                val index = y * mask.width + x
                if (solid[index] || !inside[index]) continue
                val betweenRow = x > rowFirst[y] && x < rowLast[y]
                val betweenCol = y > colFirst[x] && y < colLast[x]
                if (betweenRow || betweenCol) alpha[index] = FULL
            }
        }
        return mask.copy(alpha = alpha)
    }

    // Medidos no conjunto de 58 fotos × 7 condições: IoU, precisão e recall iguais ±0,01.
    internal const val MAX_HULL_PLATE_COVERAGE = 1.5f
    internal const val MIN_SOLIDITY = 0.6f
    private const val SOLID = 128
    private const val FULL = 255.toByte()
    private const val ALPHA_MASK = 0xFF
    private const val MIN_POLYGON_POINTS = 3
    private const val PIXEL_CENTER = 0.5f
}
