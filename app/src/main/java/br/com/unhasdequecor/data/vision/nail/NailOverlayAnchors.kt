package br.com.unhasdequecor.data.vision.nail

/**
 * Âncoras normalizadas (0–1) no espaço da imagem (ContentScale.FillBounds + aspect da bitmap).
 * Pose das amostras: punho semi-fechado com unhas de frente para a câmera
 * (exceto `retinta_polegar`: polegar erguido + unhas de frente — diversidade de pose/tom).
 *
 * Preferência: máscara em `hand_nail_masks/` (recoloração). As âncoras são fallback.
 * Nas amostras com máscara, o centro de cada âncora é o centróide da unha na máscara.
 */
data class NailOverlayAnchor(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    val rotationDegrees: Float = 0f,
)

object NailOverlayAnchors {
    /**
     * Fallback só para **amostras** sem layout próprio / máscara.
     * Em foto do usuário, se MediaPipe falhar, a UI **não** pinta estas âncoras
     * (ficam longe das unhas reais) — mostra só a foto + orientação.
     */
    val DEFAULT: List<NailOverlayAnchor> = listOf(
        NailOverlayAnchor(0.28f, 0.34f, 0.075f, 0.055f, -28f),
        NailOverlayAnchor(0.42f, 0.28f, 0.070f, 0.060f, -8f),
        NailOverlayAnchor(0.54f, 0.26f, 0.070f, 0.062f, 2f),
        NailOverlayAnchor(0.66f, 0.30f, 0.065f, 0.058f, 14f),
        NailOverlayAnchor(0.76f, 0.38f, 0.060f, 0.052f, 28f),
    )

    private val SAMPLE_LAYOUTS: Map<String, List<NailOverlayAnchor>> = mapOf(
        "clara_vermelho" to listOf(
            NailOverlayAnchor(0.251f, 0.182f, 0.075f, 0.095f, -20f),
            NailOverlayAnchor(0.387f, 0.404f, 0.085f, 0.095f, -5f),
            NailOverlayAnchor(0.495f, 0.493f, 0.090f, 0.100f, 5f),
            NailOverlayAnchor(0.586f, 0.580f, 0.085f, 0.095f, 15f),
            NailOverlayAnchor(0.677f, 0.637f, 0.075f, 0.085f, 28f),
        ),
        "media_rosa" to listOf(
            NailOverlayAnchor(0.459f, 0.153f, 0.080f, 0.105f, -16f),
            NailOverlayAnchor(0.508f, 0.281f, 0.075f, 0.110f, -3f),
            NailOverlayAnchor(0.540f, 0.388f, 0.080f, 0.115f, 4f),
            NailOverlayAnchor(0.576f, 0.481f, 0.075f, 0.110f, 12f),
            NailOverlayAnchor(0.573f, 0.562f, 0.070f, 0.100f, 20f),
        ),
        "morena_nude" to listOf(
            NailOverlayAnchor(0.400f, 0.195f, 0.075f, 0.085f, -22f),
            NailOverlayAnchor(0.435f, 0.395f, 0.080f, 0.095f, -4f),
            NailOverlayAnchor(0.510f, 0.495f, 0.085f, 0.100f, 4f),
            NailOverlayAnchor(0.580f, 0.575f, 0.080f, 0.095f, 14f),
            NailOverlayAnchor(0.650f, 0.635f, 0.070f, 0.085f, 25f),
        ),
        "retinta_vinho" to listOf(
            NailOverlayAnchor(0.318f, 0.250f, 0.080f, 0.090f, -18f),
            NailOverlayAnchor(0.392f, 0.399f, 0.085f, 0.100f, -4f),
            NailOverlayAnchor(0.486f, 0.448f, 0.090f, 0.105f, 3f),
            NailOverlayAnchor(0.563f, 0.505f, 0.085f, 0.100f, 13f),
            NailOverlayAnchor(0.623f, 0.568f, 0.075f, 0.090f, 23f),
        ),
        // Pose diversa (polegar erguido + unhas de frente) — pele retinta.
        "retinta_polegar" to listOf(
            NailOverlayAnchor(0.458f, 0.118f, 0.090f, 0.105f, -4f),
            NailOverlayAnchor(0.555f, 0.492f, 0.122f, 0.068f, 8f),
            NailOverlayAnchor(0.556f, 0.588f, 0.128f, 0.070f, 5f),
            NailOverlayAnchor(0.562f, 0.680f, 0.122f, 0.066f, 9f),
            NailOverlayAnchor(0.588f, 0.790f, 0.115f, 0.065f, 14f),
        ),
        "morena_clara_coral" to listOf(
            NailOverlayAnchor(0.446f, 0.151f, 0.070f, 0.075f, -16f),
            NailOverlayAnchor(0.487f, 0.360f, 0.075f, 0.080f, -2f),
            NailOverlayAnchor(0.551f, 0.455f, 0.080f, 0.085f, 5f),
            NailOverlayAnchor(0.622f, 0.518f, 0.075f, 0.080f, 14f),
            NailOverlayAnchor(0.686f, 0.567f, 0.070f, 0.070f, 24f),
        ),
    )

    fun forSample(sampleId: String?): List<NailOverlayAnchor> =
        sampleId?.let { SAMPLE_LAYOUTS[it] } ?: DEFAULT

    fun hasMaskAsset(sampleId: String?): Boolean =
        sampleId != null && sampleId in MASK_SAMPLES

    /**
     * Amostras com máscara de placa (contorno da unha, borda suave), uma por tom de pele:
     * clara, média, morena clara e retinta. Centros das âncoras vêm dos centróides dessas
     * máscaras. `morena_nude` (esmalte perto do tom da pele) e `retinta_polegar` (unha
     * natural) seguem com MediaPipe na foto da amostra.
     */
    private val MASK_SAMPLES = setOf(
        "clara_vermelho",
        "media_rosa",
        "morena_clara_coral",
        "retinta_vinho",
    )
}
