package br.com.unhasdequecor.data.vision

import android.graphics.Bitmap

data class OrientedHandLandmarks(
    val bitmap: Bitmap,
    val landmarks: HandLandmarks,
)

interface HandLandmarkProcessor {
    /**
     * Falha do próprio detector (modelo ausente, init ou inferência lançou).
     * `null` quando o detector está funcionando — “sem mão” não conta como falha.
     */
    val detectorFailure: Throwable?
        get() = null

    fun detectLandmarks(bitmap: Bitmap): HandLandmarks?

    /**
     * Ao vivo: quadros seguidos da mesma câmera. O modo vídeo do MediaPipe segue a mão
     * de um quadro para o outro (não procura a palma do zero a cada quadro), o que a
     * perde menos com a mão em movimento. Padrão: o mesmo que [detectLandmarks].
     */
    fun detectLandmarksInVideo(bitmap: Bitmap): HandLandmarks? = detectLandmarks(bitmap)

    fun detectLandmarksWithOrientationFallback(bitmap: Bitmap): OrientedHandLandmarks? {
        val landmarks = detectLandmarks(bitmap) ?: return null
        return OrientedHandLandmarks(bitmap = bitmap, landmarks = landmarks)
    }
}
