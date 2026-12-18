package br.com.unhasdequecor.domain.usecase

import br.com.unhasdequecor.domain.repository.HistoryRepository
import br.com.unhasdequecor.domain.repository.NoOpUsageStatsRepository
import br.com.unhasdequecor.domain.repository.UsageStatsRepository
import br.com.unhasdequecor.domain.usage.UsageEvent
import javax.inject.Inject

class ToggleFavoriteUseCase @Inject constructor(
    private val historyRepository: HistoryRepository,
    private val usageStats: UsageStatsRepository = NoOpUsageStatsRepository,
) {
    suspend operator fun invoke(colorId: String, currentlyFavorite: Boolean) {
        historyRepository.setFavorite(colorId, !currentlyFavorite)
        if (!currentlyFavorite) usageStats.record(UsageEvent.FAVORITE_ADDED)
    }
}
