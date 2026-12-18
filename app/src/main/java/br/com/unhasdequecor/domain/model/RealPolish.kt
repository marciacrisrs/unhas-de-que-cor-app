package br.com.unhasdequecor.domain.model

/**
 * Um esmalte que existe à venda, com a marca e o nome oficial.
 *
 * [hex] é o tom de referência. Quando [estimated] é falso, é a amostra que a própria marca publica
 * no site. Quando é verdadeiro, a marca não publica o tom e ele foi tirado da foto do frasco na loja,
 * então é menos confiável. Tela e frasco nunca ficam iguais: o tom é sempre aproximado.
 */
data class RealPolish(
    val id: String,
    val brand: String,
    val name: String,
    val hex: Long,
    val collection: String? = null,
    val estimated: Boolean = false,
)
