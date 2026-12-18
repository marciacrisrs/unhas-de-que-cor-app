package br.com.unhasdequecor.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.unhasdequecor.ui.components.FilterTab
import br.com.unhasdequecor.ui.components.HistoryRow
import br.com.unhasdequecor.ui.components.HistoryRowModel
import br.com.unhasdequecor.ui.components.NailEmptyState
import br.com.unhasdequecor.ui.components.NailPolishMark
import br.com.unhasdequecor.ui.theme.SoftSurfaceShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onOpenResult: (HistoryRowUi) -> Unit,
    mode: HistoryScreenMode = HistoryScreenMode.FULL,
    onBack: (() -> Unit)? = null,
    onDiscover: (() -> Unit)? = null,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(mode) {
        if (mode == HistoryScreenMode.FAVORITES_ONLY) {
            viewModel.onFilterSelected(HistoryFilter.FAVORITES)
        }
    }

    val title = if (mode == HistoryScreenMode.FAVORITES_ONLY) "Favoritos" else "Histórico"
    val subtitle = if (mode == HistoryScreenMode.FAVORITES_ONLY) {
        "Cores que você quer repetir"
    } else {
        "Suas escolhas recentes"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HistoryChrome(
            title = title,
            subtitle = subtitle,
            favorites = mode == HistoryScreenMode.FAVORITES_ONLY,
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            if (onBack == null) {
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (mode == HistoryScreenMode.FULL) {
                HistoryFilterTabs(
                    filter = state.filter,
                    onFilterSelected = viewModel::onFilterSelected,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (state.isEmpty) {
                val favoritesEmpty = state.filter == HistoryFilter.FAVORITES ||
                    mode == HistoryScreenMode.FAVORITES_ONLY
                NailEmptyState(
                    title = if (favoritesEmpty) "Sem favoritas ainda" else "Seu histórico começa aqui",
                    message = if (favoritesEmpty) {
                        "Toque no coração de uma cor sugerida para guardar ela aqui."
                    } else {
                        "Cada cor sugerida para você fica guardada neste aparelho."
                    },
                    actionLabel = "Descobrir minha cor",
                    onAction = onDiscover,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                HistoryList(
                    state = state,
                    showStats = mode == HistoryScreenMode.FULL,
                    onToggleFavorite = viewModel::onToggleFavorite,
                    onOpenResult = onOpenResult,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryChrome(
    title: String,
    subtitle: String,
    favorites: Boolean,
    onBack: (() -> Unit)?,
) {
    if (onBack != null) {
        TopAppBar(
            title = {
                Column {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                }
            },
            actions = {
                HistoryMark(favorites = favorites, size = 40.dp, endPadding = 12.dp)
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )
    } else {
        HistoryHeader(title = title, subtitle = subtitle, favorites = favorites)
    }
}

@Composable
private fun HistoryMark(
    favorites: Boolean,
    size: Dp,
    endPadding: Dp = 0.dp,
) {
    if (favorites) {
        Icon(
            Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .padding(end = endPadding)
                .size(size),
        )
    } else {
        NailPolishMark(
            modifier = Modifier.padding(end = endPadding),
            markSize = size,
            decorative = true,
        )
    }
}

@Composable
private fun HistoryHeader(
    title: String,
    subtitle: String,
    favorites: Boolean,
) {
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HistoryMark(favorites = favorites, size = 44.dp)
    }
}

@Composable
private fun HistoryFilterTabs(
    filter: HistoryFilter,
    onFilterSelected: (HistoryFilter) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilterTab(
            label = "Todas",
            selected = filter == HistoryFilter.ALL,
            onClick = { onFilterSelected(HistoryFilter.ALL) },
        )
        FilterTab(
            label = "Favoritas",
            selected = filter == HistoryFilter.FAVORITES,
            onClick = { onFilterSelected(HistoryFilter.FAVORITES) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = if (filter == HistoryFilter.FAVORITES) {
                        MaterialTheme.colorScheme.onSecondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(16.dp),
                )
            },
        )
    }
}

@Composable
private fun HistoryList(
    state: HistoryUiState,
    showStats: Boolean,
    onToggleFavorite: (HistoryRowUi) -> Unit,
    onOpenResult: (HistoryRowUi) -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        state.groups.forEach { group ->
            item(key = "header-${group.monthLabel}") {
                Text(
                    text = group.monthLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }
            item(key = "card-${group.monthLabel}") {
                HistoryMonthCard(
                    group = group,
                    onToggleFavorite = onToggleFavorite,
                    onOpenResult = onOpenResult,
                )
            }
        }
        if (showStats) {
            item {
                HistoryStatsBanner(distinctColorCount = state.distinctColorCount)
            }
        } else {
            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}

@Composable
private fun HistoryMonthCard(
    group: HistoryMonthGroupUi,
    onToggleFavorite: (HistoryRowUi) -> Unit,
    onOpenResult: (HistoryRowUi) -> Unit,
) {
    Surface(
        shape = SoftSurfaceShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            group.entries.forEach { entry ->
                HistoryRow(
                    model = HistoryRowModel(
                        colorName = entry.colorName,
                        colorHex = entry.colorHex,
                        tags = entry.tags,
                        dateLabel = entry.dateLabel,
                        isFavorite = entry.isFavorite,
                    ),
                    onFavoriteClick = { onToggleFavorite(entry) },
                    onClick = { onOpenResult(entry) },
                )
            }
        }
    }
}

@Composable
private fun HistoryStatsBanner(distinctColorCount: Int) {
    Spacer(modifier = Modifier.height(4.dp))
    Surface(
        shape = SoftSurfaceShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Outlined.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = buildAnnotatedString {
                    append("Você já explorou ")
                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        ),
                    ) {
                        append("$distinctColorCount")
                    }
                    append(" cores diferentes. Continue explorando e descubra novas combinações!")
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    Spacer(modifier = Modifier.height(88.dp))
}
