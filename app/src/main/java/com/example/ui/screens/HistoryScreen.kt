package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Prediction
import com.example.data.PredictionStatus
import com.example.data.UiState
import com.example.data.computePredictionStats
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.PredictionCard
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldShimmer
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurface
import com.example.ui.theme.PitchSurfaceHighest
import com.example.ui.theme.StatusLost
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusVoid
import com.example.ui.theme.StatusWon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HistoryScreen(
    publicState: UiState<List<Prediction>>,
    vipState: UiState<List<Prediction>>,
    isVipAllowed: Boolean,
    onPredictionClick: (Prediction) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<PredictionStatus?>(null) }

    val combinedList = remember(publicState, vipState, isVipAllowed) {
        val pub = (publicState as? UiState.Success)?.data.orEmpty()
        val vip = if (isVipAllowed) (vipState as? UiState.Success)?.data.orEmpty() else emptyList()
        (pub + vip).sortedWith(
            compareByDescending<Prediction> { it.matchDate }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }
    val stats = remember(combinedList) { computePredictionStats(combinedList) }
    val filtered = remember(combinedList, statusFilter) {
        if (statusFilter == null) combinedList
        else combinedList.filter { it.statusEnum == statusFilter }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Win Rate Gauge Analytics Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PitchSurface,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Win rate radial ring
                    Box(
                        modifier = Modifier.size(112.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val sweep = (stats.winRatePercent.coerceIn(0, 100) / 100f) * 360f
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = PitchSurfaceHighest,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            if (sweep > 0f) {
                                drawArc(
                                    color = EmeraldPrimary,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (stats.won + stats.lost > 0) "${stats.winRatePercent}%" else "--",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                                color = GoldShimmer
                            )
                            Text(
                                text = stringResource(R.string.win_rate_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    // Breakdown column
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "سجل الأداء الشفاف",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricMini("رابح", stats.won.toString(), StatusWon)
                            MetricMini("خاسر", stats.lost.toString(), StatusLost)
                            MetricMini("انتظار", stats.pending.toString(), StatusPending)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricMini(
                                "متوسط المعامل",
                                if (stats.averageOdds > 0.0) "%.2f".format(stats.averageOdds) else "--",
                                GoldShimmer
                            )
                            MetricMini("ملغي", stats.voidCount.toString(), StatusVoid)
                            MetricMini("السلسلة", stats.winStreak.toString(), EmeraldBright)
                        }
                    }
                }
            }
        }

        // Status filter chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val selected = statusFilter == null
                    FilterChip(
                        selected = selected,
                        onClick = { statusFilter = null },
                        label = { Text(stringResource(R.string.filter_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = OnEmerald,
                            containerColor = PitchSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = PitchBorder,
                            selectedBorderColor = EmeraldPrimary
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("history_filter_all")
                    )
                }
                items(PredictionStatus.entries) { status ->
                    val selected = statusFilter == status
                    FilterChip(
                        selected = selected,
                        onClick = { statusFilter = status },
                        label = { Text(status.labelAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = OnEmerald,
                            containerColor = PitchSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = PitchBorder,
                            selectedBorderColor = EmeraldPrimary
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("history_filter_${status.name.lowercase()}")
                    )
                }
            }
        }

        when (publicState) {
            is UiState.Loading -> item { LoadingStateView() }
            is UiState.Error -> item { ErrorStateView(publicState.message) }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = stringResource(R.string.empty_history_title),
                            subtitle = stringResource(R.string.empty_history_subtitle)
                        )
                    }
                } else {
                    items(filtered, key = { "${it.visibility}_${it.id}" }) { tip ->
                        PredictionCard(
                            prediction = tip,
                            onClick = { onPredictionClick(tip) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMini(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}
