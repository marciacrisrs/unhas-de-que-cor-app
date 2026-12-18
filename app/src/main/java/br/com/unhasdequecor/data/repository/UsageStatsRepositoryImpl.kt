package br.com.unhasdequecor.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import br.com.unhasdequecor.domain.repository.UsageStatsRepository
import br.com.unhasdequecor.domain.time.Clock
import br.com.unhasdequecor.domain.usage.UsageEvent
import br.com.unhasdequecor.domain.usage.UsageSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Guarda os contadores do resumo de uso no DataStore local. Sem rede, sem
 * identificador do aparelho, sem foto: só datas (dia) e contagens.
 */
@Singleton
class UsageStatsRepositoryImpl internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
    private val offsetMillisAt: (Long) -> Int,
    private val scope: CoroutineScope,
) : UsageStatsRepository {

    @Inject
    constructor(
        dataStore: DataStore<Preferences>,
        clock: Clock,
    ) : this(
        dataStore = dataStore,
        clock = clock,
        offsetMillisAt = { TimeZone.getDefault().getOffset(it) },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    )

    override fun observe(): Flow<UsageSummary> = dataStore.data.map { prefs ->
        UsageSummary(
            firstOpenDay = prefs[KEY_FIRST_DAY],
            openDays = prefs[KEY_OPEN_DAYS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet(),
            recommendations = prefs[KEY_RECOMMENDATIONS] ?: 0,
            favoritesAdded = prefs[KEY_FAVORITES] ?: 0,
            liveTryOnSessions = prefs[KEY_LIVE] ?: 0,
        )
    }

    override suspend fun record(event: UsageEvent) {
        val day = today()
        dataStore.edit { prefs ->
            if (prefs[KEY_FIRST_DAY] == null) prefs[KEY_FIRST_DAY] = day
            when (event) {
                UsageEvent.APP_OPENED -> {
                    val days = prefs[KEY_OPEN_DAYS].orEmpty().mapNotNull { it.toLongOrNull() }.toSortedSet()
                    days.add(day)
                    prefs[KEY_OPEN_DAYS] = days.toList()
                        .takeLast(UsageSummary.MAX_STORED_DAYS)
                        .map { it.toString() }
                        .toSet()
                }
                UsageEvent.RECOMMENDATION_SHOWN -> prefs.increment(KEY_RECOMMENDATIONS)
                UsageEvent.FAVORITE_ADDED -> prefs.increment(KEY_FAVORITES)
                UsageEvent.LIVE_TRY_ON_OPENED -> prefs.increment(KEY_LIVE)
            }
        }
    }

    override fun track(event: UsageEvent) {
        scope.launch { runCatching { record(event) } }
    }

    override fun today(): Long {
        val now = clock.now()
        return Math.floorDiv(now + offsetMillisAt(now), MILLIS_PER_DAY)
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.increment(
        key: Preferences.Key<Int>,
    ) {
        this[key] = (this[key] ?: 0) + 1
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
        val KEY_FIRST_DAY = longPreferencesKey("usage_first_open_day")
        val KEY_OPEN_DAYS = stringSetPreferencesKey("usage_open_days")
        val KEY_RECOMMENDATIONS = intPreferencesKey("usage_recommendations")
        val KEY_FAVORITES = intPreferencesKey("usage_favorites_added")
        val KEY_LIVE = intPreferencesKey("usage_live_try_on")
    }
}
