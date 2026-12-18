package br.com.unhasdequecor.ui.about

import br.com.unhasdequecor.domain.usage.UsageSummary
import br.com.unhasdequecor.testing.FakeUsageStatsRepository
import br.com.unhasdequecor.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class AboutViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `summary text follows local usage counters`() = runTest {
        val usage = FakeUsageStatsRepository(
            initial = UsageSummary(firstOpenDay = 10, openDays = setOf(10, 14), favoritesAdded = 1),
            todayDay = 15,
        )
        val viewModel = AboutViewModel(usage)
        val job = launch { viewModel.usageSummaryText.collect {} }

        val text = viewModel.usageSummaryText.first { it.isNotBlank() }
        assertThat(text).contains("Dias desde o primeiro uso: 5")
        assertThat(text).contains("Voltou depois de 3 dias: sim")
        assertThat(text).contains("Cores salvas nos favoritos: 1")
        job.cancel()
    }
}
