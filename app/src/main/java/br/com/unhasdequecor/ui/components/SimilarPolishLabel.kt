package br.com.unhasdequecor.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import br.com.unhasdequecor.data.catalog.RealPolishCatalog
import br.com.unhasdequecor.domain.model.NailColor
import br.com.unhasdequecor.domain.recommendation.RealPolishMatcher

private val matcher = RealPolishMatcher(RealPolishCatalog.polishes)

/** "Parecido com: Risqué Duna". Não mostra nada quando nenhum esmalte real é parecido o bastante. */
@Composable
fun SimilarPolishLabel(color: NailColor, modifier: Modifier = Modifier) {
    val polish = remember(color.id) { matcher.closestTo(color) } ?: return
    Text(
        text = "Parecido com: ${polish.brand} ${polish.name}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
