package br.com.unhasdequecor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.unhasdequecor.ui.theme.SoftSurfaceShape

/** Formato de unha: ponta arredondada em cima, base mais reta. */
private val NailShape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomStartPercent = 24,
    bottomEndPercent = 24,
)

/** Unha pintada (decorativa): cor do esmalte com um traço de brilho. */
@Composable
fun PaintedNail(
    polishColor: Color,
    modifier: Modifier = Modifier,
    width: Dp = 44.dp,
    height: Dp = 62.dp,
) {
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(NailShape)
            .background(polishColor)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), NailShape)
            .clearAndSetSemantics { },
    ) {
        Box(
            modifier = Modifier
                .padding(start = width * 0.2f, top = height * 0.18f)
                .size(width = width * 0.15f, height = height * 0.42f)
                .clip(RoundedCornerShape(percent = 50))
                .background(Color.White.copy(alpha = 0.38f)),
        )
    }
}

/**
 * Estado vazio com três unhas pintadas na paleta da marca, um título, um texto curto
 * e, se houver, uma ação.
 */
@Composable
fun NailEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SoftSurfaceShape,
        color = scheme.surface.copy(alpha = 0.72f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                PaintedNail(scheme.secondary, Modifier.rotate(-12f), width = 36.dp, height = 52.dp)
                PaintedNail(scheme.primary, width = 44.dp, height = 64.dp)
                PaintedNail(scheme.tertiary, Modifier.rotate(12f), width = 36.dp, height = 52.dp)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(20.dp))
                PrimaryCtaButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.width(240.dp),
                )
            }
        }
    }
}
