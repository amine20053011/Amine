package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.Prediction
import com.example.data.PredictionCategory
import com.example.data.PredictionStatus
import com.example.data.UiState
import com.example.data.computePredictionStats
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.PredictionCard
import com.example.ui.components.StatTile
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldShimmer
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurface
import com.example.ui.theme.StadiumNightBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusWon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class TodayFilter(val labelAr: String) {
    ALL("الكل"),
    FREE("مجاني"),
    COMBO("كوبون مجمّع"),
    PENDING("انتظار"),
    WON("رابح")
}

@Composable
fun TodayScreen(
    predictionsState: UiState<List<Prediction>>,
    settings: AppSettings?,
    onPredictionClick: (Prediction) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(TodayFilter.ALL) }

    val allPredictions = (predictionsState as? UiState.Success)?.data.orEmpty()
    val stats = remember(allPredictions) { computePredictionStats(allPredictions) }
    val filtered = remember(allPredictions, selectedFilter) {
        when (selectedFilter) {
            TodayFilter.ALL -> allPredictions
            TodayFilter.FREE -> allPredictions.filter { it.categoryEnum == PredictionCategory.FREE }
            TodayFilter.COMBO -> allPredictions.filter { it.categoryEnum == PredictionCategory.COMBO }
            TodayFilter.PENDING -> allPredictions.filter { it.statusEnum == PredictionStatus.PENDING }
            TodayFilter.WON -> allPredictions.filter { it.statusEnum == PredictionStatus.WON }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stadium Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                color = PitchSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LocalArtworkImage(
                        resId = R.drawable.img_stadium_hero_1798825580427,
                        contentDescription = stringResource(R.string.cd_hero_stadium),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        StadiumNightBg.copy(alpha = 0.94f),
                                        StadiumNightBg.copy(alpha = 0.62f),
                                        StadiumNightBg.copy(alpha = 0.28f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = GoldAccent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "توقعات اليوم • كرة القدم",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldShimmer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = settings?.dailyBannerText?.takeIf { it.isNotBlank() }
                                    ?: "أقوى اختيارات أمين اليومية",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                maxLines = 2
                            )
                            Text(
                                text = "تحليلات مباشرة ومحدثة لحظة بلحظة",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldBright
                            )
                        }
                    }
                }
            }
        }

        // Quick Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label = stringResource(R.string.win_rate_label),
                    value = if (stats.won + stats.lost > 0) "${stats.winRatePercent}%" else "--",
                    valueColor = GoldShimmer,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.won_count_label),
                    value = stats.won.toString(),
                    valueColor = StatusWon,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.pending_count_label),
                    value = stats.pending.toString(),
                    valueColor = StatusPending,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "سلسلة الربح",
                    value = "${stats.winStreak}",
                    valueColor = EmeraldBright,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(TodayFilter.entries) { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = filter.labelAr,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = OnEmerald,
                            containerColor = PitchSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = PitchBorder,
                            selectedBorderColor = EmeraldPrimary
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("today_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        when (predictionsState) {
            is UiState.Loading -> item { LoadingStateView() }
            is UiState.Error -> item { ErrorStateView(predictionsState.message) }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = stringResource(R.string.empty_today_title),
                            subtitle = stringResource(R.string.empty_today_subtitle)
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { prediction ->
                        PredictionCard(
                            prediction = prediction,
                            onClick = { onPredictionClick(prediction) }
                        )
                    }
                }
            }
        }

        // Compact Responsible Analysis Footer
        item {
            Text(
                text = stringResource(R.string.disclaimer_18),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TextSecondary.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .padding(vertical = 8.dp)
            )
        }
    }
}
