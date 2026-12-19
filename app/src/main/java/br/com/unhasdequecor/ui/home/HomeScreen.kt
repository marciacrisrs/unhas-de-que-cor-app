package br.com.unhasdequecor.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.unhasdequecor.domain.model.HistoryEntry
import br.com.unhasdequecor.ui.components.BrandHeader
import br.com.unhasdequecor.ui.theme.RecommendationCardShape
import br.com.unhasdequecor.ui.theme.SoftSurfaceShape

private val RecentSwatchGap = 4.dp
private const val MAX_RECENT_SWATCHES = 4

@Composable
fun HomeScreen(
    onChooseByContext: () -> Unit,
    onChooseForMe: () -> Unit,
    onOpenStyle: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHandReference: () -> Unit,
    onOpenInspiration: (colorId: String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    LaunchedEffect(state.flashMessage) {
        val text = state.flashMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeFlashMessage()
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(550),
        label = "homeFade",
    )

    HomeContent(
        state = state,
        actions = HomeActions(
            onChooseByContext = onChooseByContext,
            onChooseForMe = onChooseForMe,
            onOpenStyle = onOpenStyle,
            onOpenHistory = onOpenHistory,
            onOpenFavorites = onOpenFavorites,
            onOpenHandReference = onOpenHandReference,
            onOpenInspiration = onOpenInspiration,
        ),
        snackbarHostState = snackbarHostState,
        contentAlpha = alpha,
    )
}

/** Callbacks da Home, agrupados para o conteúdo poder ser renderizado sem ViewModel. */
internal data class HomeActions(
    val onChooseByContext: () -> Unit = {},
    val onChooseForMe: () -> Unit = {},
    val onOpenStyle: () -> Unit = {},
    val onOpenHistory: () -> Unit = {},
    val onOpenFavorites: () -> Unit = {},
    val onOpenHandReference: () -> Unit = {},
    val onOpenInspiration: (colorId: String) -> Unit = {},
)

/** Conteúdo da Home sem ViewModel: usado pela tela e pelos testes visuais. */
@Composable
internal fun HomeContent(
    state: HomeUiState,
    actions: HomeActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    contentAlpha: Float = 1f,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .alpha(contentAlpha),
        ) {
            BrandHeader(lockupHeight = 84.dp)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroActionCard(
                    title = "Escolher minha cor",
                    subtitle = "Receba a cor ideal para o seu momento",
                    icon = Icons.Outlined.Palette,
                    emphasized = true,
                    onClick = actions.onChooseByContext,
                    modifier = Modifier.weight(1f),
                )
                HeroActionCard(
                    title = "Escolha por mim",
                    subtitle = "Surpreenda-se com uma cor incrível",
                    icon = Icons.Outlined.AutoAwesome,
                    emphasized = false,
                    onClick = actions.onChooseForMe,
                    modifier = Modifier.weight(1f),
                )
            }

            state.inspiration?.let { inspiration ->
                Spacer(modifier = Modifier.height(16.dp))
                InspirationCard(
                    title = inspiration.name,
                    subtitle = inspiration.description,
                    polishColor = Color(inspiration.hex),
                    onClick = { actions.onOpenInspiration(inspiration.id) },
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "CONTINUE EXPLORANDO",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExploreTile("Por contexto", Icons.Outlined.Event, actions.onChooseByContext, Modifier.weight(1f))
                ExploreTile("Estilo", Icons.Outlined.Checkroom, actions.onOpenStyle, Modifier.weight(1f))
                ExploreTile("Favoritos", Icons.Outlined.FavoriteBorder, actions.onOpenFavorites, Modifier.weight(1f))
                ExploreTile("Histórico", Icons.Outlined.History, actions.onOpenHistory, Modifier.weight(1f))
            }

            // Ordem do guia: últimas escolhas logo abaixo dos atalhos.
            if (state.recentColors.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                RecentChoicesCard(
                    recentColors = state.recentColors,
                    onOpenHistory = actions.onOpenHistory,
                )
            }

            if (state.showHandInvite) {
                Spacer(modifier = Modifier.height(12.dp))
                HandReferenceInviteCard(
                    isSampleHand = state.isSampleHand,
                    onClick = actions.onOpenHandReference,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun RecentChoicesCard(
    recentColors: List<HistoryEntry>,
    onOpenHistory: () -> Unit,
) {
    Surface(
        shape = SoftSurfaceShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenHistory)
            .semantics {
                role = Role.Button
                contentDescription = "Ver suas últimas escolhas"
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Suas últimas escolhas",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "Veja e inspire-se novamente",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(RecentSwatchGap),
                modifier = Modifier.clearAndSetSemantics { },
            ) {
                recentColors.take(MAX_RECENT_SWATCHES).forEach { entry ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(entry.colorHex)),
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeroActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    emphasized: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RecommendationCardShape
    val background = if (emphasized) {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.primary.darken(HERO_GRADIENT_DARKEN),
            ),
        )
    } else {
        SolidColor(MaterialTheme.colorScheme.surface)
    }
    val contentColor = if (emphasized) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val bodyColor = if (emphasized) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .heightIn(min = 216.dp)
            .clip(shape)
            .background(background)
            .then(
                if (!emphasized) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 18.dp)
            .semantics {
                role = Role.Button
                contentDescription = "$title. $subtitle"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(
                    if (emphasized) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = bodyColor,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .then(
                    if (emphasized) {
                        Modifier.background(MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

private const val HERO_GRADIENT_DARKEN = 0.18f

/** Escurece a cor em [fraction] (0..1), mantendo o alfa. */
private fun Color.darken(fraction: Float): Color = Color(
    red = red * (1f - fraction),
    green = green * (1f - fraction),
    blue = blue * (1f - fraction),
    alpha = alpha,
)

@Composable
private fun InspirationCard(
    title: String,
    subtitle: String,
    polishColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = SoftSurfaceShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription =
                    "Inspiração do dia: $title. $subtitle. Toque para ver o try-on."
            },
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "INSPIRAÇÃO DO DIA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clearAndSetSemantics { },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ver no try-on",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            // A unha pintada é a estrela do card, no lugar do frasco.
            PolishedNailArt(polishColor = polishColor)
        }
    }
}

@Composable
private fun HandReferenceInviteCard(
    isSampleHand: Boolean,
    onClick: () -> Unit,
) {
    val title = if (isSampleHand) {
        "Troque o exemplo pela sua mão"
    } else {
        "Cadastrar minha mão"
    }
    val subtitle = if (isSampleHand) {
        "Assim o try-on fica mais fiel a você."
    } else {
        "Salve uma foto da sua mão para o try-on virtual."
    }
    Surface(
        shape = SoftSurfaceShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = "$title. $subtitle"
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.PanTool,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExploreTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(SoftSurfaceShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, SoftSurfaceShape)
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 4.dp)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PolishedNailArt(polishColor: Color) {
    val nailShape = RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 24,
        bottomEndPercent = 24,
    )
    Box(
        modifier = Modifier
            .size(width = 68.dp, height = 96.dp)
            .clip(nailShape)
            .background(polishColor)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), nailShape)
            .clearAndSetSemantics { },
    ) {
        // Brilho do esmalte: faixa clara e suave perto da borda esquerda.
        Box(
            modifier = Modifier
                .padding(start = 14.dp, top = 18.dp)
                .size(width = 10.dp, height = 40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.38f)),
        )
    }
}
