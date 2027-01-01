package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.Prediction
import com.example.data.PredictionCategory
import com.example.data.PredictionInput
import com.example.data.PredictionStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldShimmer
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurface
import com.example.ui.theme.PitchSurfaceHigh
import com.example.ui.theme.StatusLost
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminSection(val labelAr: String) {
    PUBLISH("نشر توقع"),
    MANAGE("إدارة التوقعات"),
    USERS("أعضاء VIP"),
    SETTINGS("الإعدادات")
}

private val DATE_FORMAT_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

@Composable
fun AdminScreen(
    publicState: UiState<List<Prediction>>,
    vipState: UiState<List<Prediction>>,
    usersState: UiState<List<UserProfile>>,
    settings: AppSettings?,
    isBusy: Boolean,
    onSubmitPrediction: (PredictionInput, () -> Unit) -> Unit,
    onUpdateStatus: (Prediction, PredictionStatus) -> Unit,
    onDeletePrediction: (Prediction) -> Unit,
    onToggleVip: (UserProfile, Boolean) -> Unit,
    onSaveSettings: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf(AdminSection.PUBLISH) }
    var editingPrediction by remember { mutableStateOf<Prediction?>(null) }

    val allTips = remember(publicState, vipState) {
        val pub = (publicState as? UiState.Success)?.data.orEmpty()
        val vip = (vipState as? UiState.Success)?.data.orEmpty()
        (pub + vip).sortedWith(
            compareByDescending<Prediction> { it.matchDate }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
    ) {
        // Section Selector Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminSection.entries) { section ->
                val selected = activeSection == section
                val icon = when (section) {
                    AdminSection.PUBLISH -> Icons.Rounded.AddCircle
                    AdminSection.MANAGE -> Icons.Rounded.ListAlt
                    AdminSection.USERS -> Icons.Rounded.Group
                    AdminSection.SETTINGS -> Icons.Rounded.Settings
                }
                FilterChip(
                    selected = selected,
                    onClick = { activeSection = section },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(section.labelAr) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldAccent,
                        selectedLabelColor = OnEmerald,
                        selectedLeadingIconColor = OnEmerald,
                        containerColor = PitchSurface,
                        labelColor = TextSecondary,
                        iconColor = TextMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = PitchBorder,
                        selectedBorderColor = GoldAccent
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_tab_${section.name.lowercase()}")
                )
            }
        }

        when (activeSection) {
            AdminSection.PUBLISH -> PublishPredictionForm(
                editing = editingPrediction,
                isBusy = isBusy,
                onCancelEdit = { editingPrediction = null },
                onSubmit = { input, clear ->
                    onSubmitPrediction(input) {
                        clear()
                        editingPrediction = null
                    }
                }
            )
            AdminSection.MANAGE -> AdminManageTipsTab(
                tips = allTips,
                onUpdateStatus = onUpdateStatus,
                onEdit = { tip ->
                    editingPrediction = tip
                    activeSection = AdminSection.PUBLISH
                },
                onDelete = onDeletePrediction
            )
            AdminSection.USERS -> AdminUsersTab(
                usersState = usersState,
                onToggleVip = onToggleVip
            )
            AdminSection.SETTINGS -> AdminSettingsTab(
                settings = settings,
                isBusy = isBusy,
                onSave = onSaveSettings
            )
        }
    }
}

@Composable
private fun PublishPredictionForm(
    editing: Prediction?,
    isBusy: Boolean,
    onCancelEdit: () -> Unit,
    onSubmit: (PredictionInput, () -> Unit) -> Unit
) {
    val todayDefault = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    var league by remember(editing?.id) { mutableStateOf(editing?.league ?: "") }
    var homeTeam by remember(editing?.id) { mutableStateOf(editing?.homeTeam ?: "") }
    var awayTeam by remember(editing?.id) { mutableStateOf(editing?.awayTeam ?: "") }
    var matchDate by remember(editing?.id) { mutableStateOf(editing?.matchDate ?: todayDefault) }
    var matchTime by remember(editing?.id) { mutableStateOf(editing?.matchTime ?: "20:00") }
    var pick by remember(editing?.id) { mutableStateOf(editing?.pick ?: "") }
    var oddsText by remember(editing?.id) {
        mutableStateOf(if (editing != null) "%.2f".format(Locale.US, editing.odds) else "1.80")
    }
    var confidence by remember(editing?.id) { mutableIntStateOf(editing?.confidenceStars ?: 4) }
    var category by remember(editing?.id) {
        mutableStateOf(editing?.categoryEnum ?: PredictionCategory.FREE)
    }
    var status by remember(editing?.id) {
        mutableStateOf(editing?.statusEnum ?: PredictionStatus.PENDING)
    }
    var analysis by remember(editing?.id) { mutableStateOf(editing?.analysis ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableCategories = remember(editing?.id) {
        if (editing == null) PredictionCategory.entries
        else if (editing.isVipCollection) listOf(PredictionCategory.VIP, PredictionCategory.VIP_COMBO)
        else listOf(PredictionCategory.FREE, PredictionCategory.COMBO)
    }

    val fieldColors = adminTextFieldColors()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = PitchSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editing == null) "نشر توقع كرة قدم جديد" else "تعديل التوقع",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldShimmer
                        )
                        if (editing != null) {
                            TextButton(onClick = onCancelEdit) {
                                Text(stringResource(R.string.cancel), color = StatusLost)
                            }
                        }
                    }

                    // Category Selection
                    Text("الفئة", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableCategories) { cat ->
                            val selected = category == cat
                            FilterChip(
                                selected = selected,
                                onClick = { category = cat },
                                label = { Text(cat.labelAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (cat.isVipTier) GoldContainer else EmeraldPrimary,
                                    selectedLabelColor = if (cat.isVipTier) GoldShimmer else OnEmerald,
                                    containerColor = PitchSurfaceHigh,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = PitchBorder,
                                    selectedBorderColor = if (cat.isVipTier) GoldAccent else EmeraldPrimary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("category_chip_${cat.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = league,
                        onValueChange = { league = it.take(80) },
                        label = { Text("الدوري / البطولة (مثال: الدوري الإنجليزي)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_league_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = homeTeam,
                            onValueChange = { homeTeam = it.take(80) },
                            label = { Text("الفريق المضيف") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_home_input")
                        )
                        OutlinedTextField(
                            value = awayTeam,
                            onValueChange = { awayTeam = it.take(80) },
                            label = { Text("الفريق الضيف") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_away_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = matchDate,
                            onValueChange = { matchDate = it.take(10) },
                            label = { Text("التاريخ (yyyy-MM-dd)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = matchTime,
                            onValueChange = { matchTime = it.take(60) },
                            label = { Text("الوقت") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = pick,
                        onValueChange = { pick = it.take(120) },
                        label = { Text("التوقع (مثال: فوز ريال مدريد / +2.5 هدف)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pick_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = oddsText,
                            onValueChange = { oddsText = it.replace(",", ".").take(6) },
                            label = { Text("المعامل (Odds)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_odds_input")
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1.5f)
                        ) {
                            Text(
                                text = "الثقة ($confidence/5)",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldShimmer
                            )
                            Row(horizontalArrangement = Arrangement.Center) {
                                for (i in 1..5) {
                                    IconButton(
                                        onClick = { confidence = i },
                                        modifier = Modifier.testTag("confidence_star_$i")
                                    ) {
                                        Icon(
                                            imageVector = if (i <= confidence) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "ثقة $i",
                                            tint = if (i <= confidence) GoldShimmer else TextMuted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = analysis,
                        onValueChange = { analysis = it.take(600) },
                        label = { Text("تحليل المباراة (اختياري)") },
                        minLines = 2,
                        maxLines = 4,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusLost
                        )
                    }

                    Button(
                        onClick = {
                            val parsedOdds = oddsText.toDoubleOrNull()
                            when {
                                league.isBlank() || homeTeam.isBlank() || awayTeam.isBlank() || pick.isBlank() -> {
                                    validationError = "يرجى تعبئة الدوري والفريقين ونص التوقع"
                                }
                                !DATE_FORMAT_REGEX.matches(matchDate.trim()) -> {
                                    validationError = "اكتب التاريخ بصيغة yyyy-MM-dd مثل 2027-01-02"
                                }
                                parsedOdds == null || parsedOdds !in 1.01..100.0 -> {
                                    validationError = "أدخل معاملاً صحيحاً بين 1.01 و 100.0"
                                }
                                else -> {
                                    validationError = null
                                    onSubmit(
                                        PredictionInput(
                                            existingId = editing?.id,
                                            league = league,
                                            homeTeam = homeTeam,
                                            awayTeam = awayTeam,
                                            matchDate = matchDate,
                                            matchTime = matchTime.ifBlank { "20:00" },
                                            pick = pick,
                                            odds = parsedOdds,
                                            confidence = confidence,
                                            category = category,
                                            status = status,
                                            analysis = analysis
                                        )
                                    ) {
                                        league = ""
                                        homeTeam = ""
                                        awayTeam = ""
                                        pick = ""
                                        oddsText = "1.80"
                                        confidence = 4
                                        status = PredictionStatus.PENDING
                                        analysis = ""
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = OnEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("publish_tip_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = OnEmerald,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (editing == null) stringResource(R.string.publish_now) else "حفظ التعديلات",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun adminTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = PitchBorder,
    focusedLabelColor = EmeraldBright,
    unfocusedLabelColor = TextSecondary,
    cursorColor = EmeraldPrimary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = PitchSurfaceHigh,
    unfocusedContainerColor = PitchSurfaceHigh
)
