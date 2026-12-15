package br.com.unhasdequecor.ui.result

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.unhasdequecor.data.vision.nail.NailTryOnPipeline
import br.com.unhasdequecor.domain.model.ColorRecommendation
import br.com.unhasdequecor.domain.model.NailColor
import br.com.unhasdequecor.ui.components.ErrorContent
import br.com.unhasdequecor.ui.components.HandTryOnPreview
import br.com.unhasdequecor.ui.components.InfoTag
import br.com.unhasdequecor.ui.components.LoadingContent
import br.com.unhasdequecor.ui.components.NailPolishMark
import br.com.unhasdequecor.ui.components.NailSwatch
import br.com.unhasdequecor.ui.components.PrimaryCtaButton
import br.com.unhasdequecor.ui.components.SecondaryCtaButton
import br.com.unhasdequecor.ui.components.SimilarPolishLabel
import br.com.unhasdequecor.ui.theme.SoftSurfaceShape

private const val PHOTO_WEIGHT = 0.48f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenHandReference: () -> Unit,
    onOpenLiveTryOn: (String) -> Unit,
    viewModel: ResultViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        ResultTopBar(onBack = onBack)
        when {
            state.isLoading -> LoadingContent()
            state.errorMessage != null -> ErrorContent(
                message = state.errorMessage.orEmpty(),
                onRetry = viewModel::recommendAgain,
            )
            else -> {
                val recommendation = state.recommendation ?: return
                ResultSuccessContent(
                    state = state,
                    nailTryOnPipeline = viewModel.nailTryOnPipeline,
                    onOpenHandReference = onOpenHandReference,
                    onOpenLiveTryOn = { onOpenLiveTryOn(recommendation.color.id) },
                    onToggleFavorite = viewModel::onToggleFavorite,
                    onSelectColor = viewModel::selectColor,
                    onRecommendAgain = viewModel::recommendAgain,
                    onOpenHistory = onOpenHistory,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ResultTopBar(onBack: () -> Unit) {
    CenterAlignedTopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sua cor ideal", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
        },
        actions = {
            NailPolishMark(modifier = Modifier.padding(end = 12.dp), markSize = 36.dp, decorative = true)
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
internal fun ResultSuccessContent(
    state: ResultUiState,
    nailTryOnPipeline: NailTryOnPipeline?,
    onOpenHandReference: () -> Unit,
    onOpenLiveTryOn: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectColor: (String) -> Unit,
    onRecommendAgain: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val recommendation = checkNotNull(state.recommendation)
    val color = recommendation.color
    val context = LocalContext.current
    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { it / 5 },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            // Layout do guia: foto com o try-on à esquerda, nome e detalhes à direita.
            ResultColorCard(
                state = state,
                recommendation = recommendation,
                nailTryOnPipeline = nailTryOnPipeline,
                onToggleFavorite = onToggleFavorite,
                onOpenHandReference = onOpenHandReference,
                onOpenLiveTryOn = onOpenLiveTryOn,
            )
            Spacer(modifier = Modifier.height(16.dp))
            ResultPrimaryActions(
                isFavorite = state.isFavorite,
                onToggleFavorite = onToggleFavorite,
                onShare = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Minha cor do momento no Unhas de Que Cor? é ${color.name}.",
                        )
                    }
                    context.startActivity(Intent.createChooser(share, "Compartilhar"))
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
            SecondaryCtaButton(
                text = "Experimentar ao vivo",
                onClick = onOpenLiveTryOn,
                icon = Icons.Outlined.Videocam,
                modifier = Modifier.semantics {
                    contentDescription = "Experimentar a cor ${color.name} ao vivo na câmera"
                },
            )
            if (!state.hasHandReference || state.isSampleHand) {
                Spacer(modifier = Modifier.height(10.dp))
                SecondaryCtaButton(
                    text = "Usar minha mão",
                    onClick = onOpenHandReference,
                    icon = Icons.Outlined.PanTool,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            ResultTip(tip = color.tip)
            Spacer(modifier = Modifier.height(14.dp))
            SimilarColorsSection(
                primary = color,
                similar = recommendation.similarColors,
                onSelectColor = onSelectColor,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = recommendation.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onRecommendAgain,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Quero outra sugestão")
            }
            TextButton(
                onClick = onOpenHistory,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Ver histórico")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ResultColorCard(
    state: ResultUiState,
    recommendation: ColorRecommendation,
    nailTryOnPipeline: NailTryOnPipeline?,
    onToggleFavorite: () -> Unit,
    onOpenHandReference: () -> Unit,
    onOpenLiveTryOn: () -> Unit,
) {
    val color = recommendation.color
    Surface(
        shape = SoftSurfaceShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            ResultTryOnPhoto(
                state = state,
                color = color,
                nailTryOnPipeline = nailTryOnPipeline,
                onToggleFavorite = onToggleFavorite,
                onOpenHandReference = onOpenHandReference,
                onOpenLiveTryOn = onOpenLiveTryOn,
                modifier = Modifier.weight(PHOTO_WEIGHT),
            )
            ResultColorDetails(
                recommendation = recommendation,
                modifier = Modifier
                    .weight(1f - PHOTO_WEIGHT)
                    .padding(start = 14.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultColorDetails(
    recommendation: ColorRecommendation,
    modifier: Modifier = Modifier,
) {
    val color = recommendation.color
    Column(modifier = modifier) {
        Text(
            text = "Sua cor do momento é",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = color.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        SimilarPolishLabel(color = color)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            color.tags.take(3).forEach { tag ->
                InfoTag(label = tag.displayName)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = color.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val matches = listOfNotNull(
            recommendation.context.occasion?.displayName,
            recommendation.context.mood?.displayName,
        )
        if (matches.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Combina com",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            matches.forEach { label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultTryOnPhoto(
    state: ResultUiState,
    color: NailColor,
    nailTryOnPipeline: NailTryOnPipeline?,
    onToggleFavorite: () -> Unit,
    onOpenHandReference: () -> Unit,
    onOpenLiveTryOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        val handPath = state.handLocalPath
        // Sem pipeline (testes visuais), mostra o mesmo espaço reservado de quem não tem foto da mão.
        if (handPath != null && nailTryOnPipeline != null) {
            HandTryOnPreview(
                imagePath = handPath,
                revision = state.handRevision,
                polishColor = Color(color.hex),
                colorName = color.name,
                sampleId = state.handSampleId.takeIf { state.isSampleHand },
                nailPipeline = nailTryOnPipeline,
                onImprovePhoto = onOpenHandReference.takeUnless { state.isSampleHand },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(SoftSurfaceShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        // Atalho para o ao vivo no topo da foto: o botão de texto fica abaixo do card.
        PhotoIconButton(
            onClick = onOpenLiveTryOn,
            icon = Icons.Outlined.Videocam,
            description = "Experimentar a cor ${color.name} ao vivo na câmera",
            modifier = Modifier.align(Alignment.TopStart),
        )
        PhotoIconButton(
            onClick = onToggleFavorite,
            icon = if (state.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            description = if (state.isFavorite) "Remover dos favoritos" else "Salvar nos favoritos",
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

@Composable
private fun PhotoIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
) {
    // 40dp e 6dp de margem: ocupa menos da foto e ainda é fácil de tocar.
    IconButton(
        onClick = onClick,
        modifier = modifier
            .padding(6.dp)
            .size(40.dp)
            .background(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                CircleShape,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ResultPrimaryActions(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PrimaryCtaButton(
            text = if (isFavorite) "Salvo" else "Salvar",
            onClick = onToggleFavorite,
            icon = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            modifier = Modifier
                .weight(1f)
                .semantics {
                    contentDescription = if (isFavorite) "Remover dos favoritos" else "Salvar nos favoritos"
                },
        )
        SecondaryCtaButton(
            text = "Compartilhar",
            onClick = onShare,
            icon = Icons.Outlined.Share,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ResultTip(tip: String) {
    Surface(
        shape = SoftSurfaceShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Dica: ") }
                    append(tip)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SimilarColorsSection(
    primary: NailColor,
    similar: List<NailColor>,
    onSelectColor: (String) -> Unit,
) {
    val palette = listOf(primary) + similar
    val names = palette.joinToString { it.name }
    Surface(
        shape = SoftSurfaceShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Text(
                text = "CORES PARECIDAS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Toque para ver no try-on",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .semantics {
                        contentDescription =
                            "Cores parecidas. Toque para trocar o esmalte no try-on: $names"
                    },
            ) {
                palette.forEach { item ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(64.dp),
                    ) {
                        NailSwatch(
                            colorHex = item.hex,
                            colorName = item.name,
                            width = 52.dp,
                            height = 72.dp,
                            selected = item.id == primary.id,
                            onClick = { onSelectColor(item.id) },
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}
