package br.com.unhasdequecor.domain.model

/**
 * Um esmalte que existe à venda, com a marca e o nome oficial.
 *
 * [hex] é o tom de referência que a própria marca usa na amostra do site. Tela e frasco
 * nunca ficam iguais, então o tom é aproximado.
 */
data class RealPolish(
    val id: String,
    val brand: String,
    val name: String,
    val hex: Long,
    val collection: String? = null,
)
