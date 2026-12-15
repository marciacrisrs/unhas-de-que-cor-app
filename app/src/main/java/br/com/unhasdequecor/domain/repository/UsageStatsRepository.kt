package br.com.unhasdequecor.domain.repository

import br.com.unhasdequecor.domain.usage.UsageEvent
import br.com.unhasdequecor.domain.usage.UsageSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Contadores de uso guardados só no aparelho. */
interface UsageStatsRepository {
    fun observe(): Flow<UsageSummary>
    suspend fun record(event: UsageEvent)

    /** Conta sem esperar (para Activity e ViewModels sem corrotina). */
    fun track(event: UsageEvent)

    /** Dia de hoje (epoch day no fuso do aparelho). */
    fun today(): Long
}

/** Padrão para testes e construtores que não precisam contar uso. */
object NoOpUsageStatsRepository : UsageStatsRepository {
    override fun observe(): Flow<UsageSummary> = flowOf(UsageSummary())
    override suspend fun record(event: UsageEvent) = Unit
    override fun track(event: UsageEvent) = Unit
    override fun today(): Long = 0L
}
