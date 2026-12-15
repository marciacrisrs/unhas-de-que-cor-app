package br.com.unhasdequecor.domain.usage

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UsageSummaryTest {

    @Test
    fun `empty summary has no return and placeholder days`() {
        val summary = UsageSummary()

        assertThat(summary.returnedAfter(3)).isFalse()
        assertThat(summary.daysSinceFirstOpen(10)).isNull()
        assertThat(summary.toShareText(today = 10, versionName = "1.0.18"))
            .contains("Dias desde o primeiro uso: -")
    }

    @Test
    fun `return after 3 and 7 days counts from first open day`() {
        val summary = UsageSummary(firstOpenDay = 100, openDays = setOf(100, 101, 104))

        assertThat(summary.returnedAfter(UsageSummary.RETURN_DAY_3)).isTrue()
        assertThat(summary.returnedAfter(UsageSummary.RETURN_DAY_7)).isFalse()
        assertThat(summary.daysWithAppOpen).isEqualTo(3)
    }

    @Test
    fun `share text lists every counter`() {
        val summary = UsageSummary(
            firstOpenDay = 100,
            openDays = setOf(100, 103, 108),
            recommendations = 5,
            favoritesAdded = 2,
            liveTryOnSessions = 4,
        )

        val text = summary.toShareText(today = 110, versionName = "1.0.18")

        assertThat(text).contains("versão 1.0.18")
        assertThat(text).contains("Dias desde o primeiro uso: 10")
        assertThat(text).contains("Dias em que abriu o app: 3")
        assertThat(text).contains("Voltou depois de 3 dias: sim")
        assertThat(text).contains("Voltou depois de 7 dias: sim")
        assertThat(text).contains("Sugestões de cor vistas: 5")
        assertThat(text).contains("Cores salvas nos favoritos: 2")
        assertThat(text).contains("Vezes no try-on ao vivo: 4")
    }

    @Test
    fun `days since first open never goes negative`() {
        assertThat(UsageSummary(firstOpenDay = 100).daysSinceFirstOpen(90)).isEqualTo(0)
    }
}
