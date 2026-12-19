package br.com.unhasdequecor.data.repository

import br.com.unhasdequecor.domain.repository.NoOpUsageStatsRepository
import br.com.unhasdequecor.domain.time.Clock
import br.com.unhasdequecor.domain.usage.UsageEvent
import br.com.unhasdequecor.domain.usage.UsageSummary
import br.com.unhasdequecor.testing.InMemoryPreferencesDataStore
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UsageStatsRepositoryImplTest {

    private var now = DAY_MS * 20_000L
    private val clock = Clock { now }

    private fun repository(scope: TestScope, offsetMs: Int = 0) = UsageStatsRepositoryImpl(
        dataStore = InMemoryPreferencesDataStore(),
        clock = clock,
        offsetMillisAt = { offsetMs },
        scope = scope,
    )

    @Test
    fun `app opens mark distinct days and keep first day`() = runTest {
        val repo = repository(this)
        repo.record(UsageEvent.APP_OPENED)
        repo.record(UsageEvent.APP_OPENED)
        now += 4 * DAY_MS
        repo.record(UsageEvent.APP_OPENED)

        val summary = repo.observe().first()
        assertThat(summary.firstOpenDay).isEqualTo(20_000L)
        assertThat(summary.openDays).containsExactly(20_000L, 20_004L)
        assertThat(summary.returnedAfter(3)).isTrue()
    }

    @Test
    fun `counters increase per event`() = runTest {
        val repo = repository(this)
        repo.record(UsageEvent.RECOMMENDATION_SHOWN)
        repo.record(UsageEvent.RECOMMENDATION_SHOWN)
        repo.record(UsageEvent.FAVORITE_ADDED)
        repo.record(UsageEvent.LIVE_TRY_ON_OPENED)

        val summary = repo.observe().first()
        assertThat(summary.recommendations).isEqualTo(2)
        assertThat(summary.favoritesAdded).isEqualTo(1)
        assertThat(summary.liveTryOnSessions).isEqualTo(1)
        assertThat(summary.firstOpenDay).isEqualTo(20_000L)
    }

    @Test
    fun `track records without waiting`() = runTest {
        val repo = repository(this)
        repo.track(UsageEvent.LIVE_TRY_ON_OPENED)
        advanceUntilIdle()

        assertThat(repo.observe().first().liveTryOnSessions).isEqualTo(1)
    }

    @Test
    fun `today uses the device time zone offset`() = runTest {
        now = DAY_MS * 20_000L + 1_000L
        val saoPaulo = repository(this, offsetMs = -3 * 3_600_000)

        assertThat(saoPaulo.today()).isEqualTo(19_999L)
    }

    @Test
    fun `stored open days are capped`() = runTest {
        val repo = repository(this)
        repeat(UsageSummary.MAX_STORED_DAYS + 5) {
            repo.record(UsageEvent.APP_OPENED)
            now += DAY_MS
        }

        val summary = repo.observe().first()
        assertThat(summary.openDays).hasSize(UsageSummary.MAX_STORED_DAYS)
        assertThat(summary.firstOpenDay).isEqualTo(20_000L)
    }

    @Test
    fun `no-op repository records nothing`() = runTest {
        NoOpUsageStatsRepository.record(UsageEvent.APP_OPENED)
        NoOpUsageStatsRepository.track(UsageEvent.APP_OPENED)

        assertThat(NoOpUsageStatsRepository.observe().first()).isEqualTo(UsageSummary())
        assertThat(NoOpUsageStatsRepository.today()).isEqualTo(0L)
    }

    private companion object {
        const val DAY_MS = 86_400_000L
    }
}
