package br.com.unhasdequecor.domain.usage

/**
 * Contadores locais de uso. Dias são "epoch days" no fuso do aparelho.
 */
data class UsageSummary(
    val firstOpenDay: Long? = null,
    val openDays: Set<Long> = emptySet(),
    val recommendations: Int = 0,
    val favoritesAdded: Int = 0,
    val liveTryOnSessions: Int = 0,
) {
    val daysWithAppOpen: Int get() = openDays.size

    /** Abriu o app em algum dia pelo menos [days] dias depois do primeiro uso. */
    fun returnedAfter(days: Int): Boolean {
        val first = firstOpenDay ?: return false
        return openDays.any { it - first >= days }
    }

    fun daysSinceFirstOpen(today: Long): Long? = firstOpenDay?.let { (today - it).coerceAtLeast(0) }

    fun toShareText(today: Long, versionName: String): String {
        val sinceFirst = daysSinceFirstOpen(today)?.toString() ?: "-"
        return buildString {
            appendLine("Resumo de uso do Unhas de Que Cor? (versão $versionName)")
            appendLine("Dias desde o primeiro uso: $sinceFirst")
            appendLine("Dias em que abriu o app: $daysWithAppOpen")
            appendLine("Voltou depois de 3 dias: ${yesNo(returnedAfter(RETURN_DAY_3))}")
            appendLine("Voltou depois de 7 dias: ${yesNo(returnedAfter(RETURN_DAY_7))}")
            appendLine("Sugestões de cor vistas: $recommendations")
            appendLine("Cores salvas nos favoritos: $favoritesAdded")
            append("Vezes no try-on ao vivo: $liveTryOnSessions")
        }
    }

    private fun yesNo(value: Boolean) = if (value) "sim" else "não"

    companion object {
        const val RETURN_DAY_3 = 3
        const val RETURN_DAY_7 = 7

        /** Guarda no máximo estes dias distintos (o teste dura 14). */
        const val MAX_STORED_DAYS = 90
    }
}
