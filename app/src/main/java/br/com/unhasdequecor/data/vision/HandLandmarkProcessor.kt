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

    fun detectLandmarksWithOrientationFallback(bitmap: Bitmap): OrientedHandLandmarks? {
        val landmarks = detectLandmarks(bitmap) ?: return null
        return OrientedHandLandmarks(bitmap = bitmap, landmarks = landmarks)
    }
}
