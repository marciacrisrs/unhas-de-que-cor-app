package br.com.unhasdequecor.testing

import br.com.unhasdequecor.domain.repository.UsageStatsRepository
import br.com.unhasdequecor.domain.usage.UsageEvent
import br.com.unhasdequecor.domain.usage.UsageSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeUsageStatsRepository(
    initial: UsageSummary = UsageSummary(),
    private val todayDay: Long = 0L,
) : UsageStatsRepository {
    val events = mutableListOf<UsageEvent>()
    val summary = MutableStateFlow(initial)

    override fun observe(): Flow<UsageSummary> = summary
    override suspend fun record(event: UsageEvent) {
        events += event
    }
    override fun track(event: UsageEvent) {
        events += event
    }
    override fun today(): Long = todayDay
}
