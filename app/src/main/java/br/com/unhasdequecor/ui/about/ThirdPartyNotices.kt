package br.com.unhasdequecor.ui.about

/** Crédito a modelos, bibliotecas e fontes de terceiros que vão dentro do app. */
data class ThirdPartyNotice(
    val name: String,
    val author: String,
    val source: String,
    val license: String,
)

/**
 * Mesma lista de `THIRD_PARTY_NOTICES.md`, na raiz do repositório. Ao trocar um modelo,
 * uma biblioteca ou uma fonte empacotada, atualize os dois.
 */
object ThirdPartyNotices {
    val entries: List<ThirdPartyNotice> = listOf(
        ThirdPartyNotice(
            name = "Modelo de segmentação de unhas (MobileNetV2)",
            author = "Ferri Krisdiantoro",
            source = "https://github.com/ferrikrisdiantoro/nail-color-studio",
            license = "MIT, conforme o README do projeto",
        ),
        ThirdPartyNotice(
            name = "MediaPipe Hand Landmarker",
            author = "Google",
            source = "https://github.com/google-ai-edge/mediapipe",
            license = "Apache 2.0",
        ),
        ThirdPartyNotice(
            name = "TensorFlow Lite",
            author = "The TensorFlow Authors",
            source = "https://github.com/tensorflow/tensorflow",
            license = "Apache 2.0",
        ),
        ThirdPartyNotice(
            name = "Playfair Display",
            author = "Claus Eggers Sørensen",
            source = "https://github.com/google/fonts/tree/main/ofl/playfairdisplay",
            license = "SIL Open Font License 1.1",
        ),
        ThirdPartyNotice(
            name = "Poppins",
            author = "Indian Type Foundry",
            source = "https://github.com/google/fonts/tree/main/ofl/poppins",
            license = "SIL Open Font License 1.1",
        ),
    )

    fun asPlainText(): String = entries.joinToString(separator = "\n\n") { entry ->
        "${entry.name}\n${entry.author} · ${entry.license}\n${entry.source}"
    }
}
