package br.com.unhasdequecor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import br.com.unhasdequecor.domain.repository.UsageStatsRepository
import br.com.unhasdequecor.domain.usage.UsageEvent
import br.com.unhasdequecor.ui.navigation.AppNavHost
import br.com.unhasdequecor.ui.theme.UnhasDeQueCorTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var usageStats: UsageStatsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UnhasDeQueCorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavHost()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Só marca o dia em que o app foi aberto (resumo local do teste).
        usageStats.track(UsageEvent.APP_OPENED)
    }
}
