package br.com.unhasdequecor.ui.about

/** Crédito a modelos, bibliotecas e fontes de terceiros que vão dentro do app. */
data class ThirdPartyNotice(
    val name: String,
    val author: String,
    val source: String,
    val license: String,
)

object ThirdPartyNotices {
    /** Ainda sem conteúdo. */
    val entries: List<ThirdPartyNotice> = emptyList()

    fun asPlainText(): String = ""
}
