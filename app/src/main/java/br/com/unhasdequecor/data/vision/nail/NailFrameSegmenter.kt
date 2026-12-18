package br.com.unhasdequecor.data.vision.nail

import android.graphics.Bitmap

/**
 * Probabilidade de unha na foto inteira, numa grade do tamanho da entrada do modelo.
 * A foto ocupa o canto superior esquerdo da grade (`usedWidth` x `usedHeight` células),
 * reduzida pela mesma escala nos dois eixos; o resto da grade é borda preta.
 */
class NailProbabilityField(
    val probability: FloatArray,
    val gridWidth: Int,
    val gridHeight: Int,
    val usedWidth: Int,
    val usedHeight: Int,
    val imageWidth: Int,
    val imageHeight: Int,
) {
    init {
        require(gridWidth > 0 && gridHeight > 0)
        require(probability.size == gridWidth * gridHeight)
        require(usedWidth in 1..gridWidth && usedHeight in 1..gridHeight)
        require(imageWidth > 0 && imageHeight > 0)
    }

    /** Células da grade por pixel da foto. */
    val scaleX: Float get() = usedWidth.toFloat() / imageWidth
    val scaleY: Float get() = usedHeight.toFloat() / imageHeight

    fun at(gx: Int, gy: Int): Float = probability[gy * gridWidth + gx]
}

/**
 * Segmenta unhas na foto inteira, sem depender dos pontos da mão. Serve de reforço
 * quando os pontos do MediaPipe ficam mal colocados (foto de perto, dedos dobrados)
 * e as janelas por dedo não acham a unha que o modelo vê com facilidade na foto toda.
 */
fun interface NailFrameSegmenter {
    fun segmentFrame(image: Bitmap): NailProbabilityField?

    companion object {
        val NONE: NailFrameSegmenter = NailFrameSegmenter { null }
    }
}
