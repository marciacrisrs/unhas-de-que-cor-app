package br.com.unhasdequecor.ui.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.unhasdequecor.BuildConfig
import br.com.unhasdequecor.domain.repository.UsageStatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AboutViewModel @Inject constructor(
    usageStats: UsageStatsRepository,
) : ViewModel() {
    /** Texto do resumo de uso para a pessoa enviar no formulário do teste. */
    val usageSummaryText: StateFlow<String> = usageStats.observe()
        .map { it.toShareText(today = usageStats.today(), versionName = BuildConfig.VERSION_NAME) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), "")

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
