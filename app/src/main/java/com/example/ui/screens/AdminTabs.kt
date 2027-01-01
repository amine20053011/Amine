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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.Prediction
import com.example.data.PredictionStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldShimmer
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurface
import com.example.ui.theme.PitchSurfaceHigh
import com.example.ui.theme.StatusLost
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusVoid
import com.example.ui.theme.StatusWon
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun AdminManageTipsTab(
    tips: List<Prediction>,
    onUpdateStatus: (Prediction, PredictionStatus) -> Unit,
    onEdit: (Prediction) -> Unit,
    onDelete: (Prediction) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<Prediction?>(null) }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = PitchSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("حذف التوقع؟") },
            text = { Text("سيتم حذف مباراة ${target.homeTeam} ضد ${target.awayTeam} نهائياً.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target)
                        pendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete), color = StatusLost)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (tips.isEmpty()) {
            item {
                EmptyStateView(
                    title = "لا توجد توقعات للإدارة",
                    subtitle = "ابدأ بنشر أول توقع من تبويب \"نشر توقع\"."
                )
            }
        } else {
            items(tips, key = { "${it.visibility}_${it.id}" }) { tip ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PitchSurface,
                    border = BorderStroke(
                        1.dp,
                        if (tip.isVipCollection) GoldAccent.copy(alpha = 0.4f) else PitchBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CategoryBadge(tip.categoryEnum)
                                StatusBadge(tip.statusEnum)
                            }
                            Row {
                                IconButton(
                                    onClick = { onEdit(tip) },
                                    modifier = Modifier.testTag("edit_tip_${tip.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.edit),
                                        tint = GoldShimmer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDelete = tip },
                                    modifier = Modifier.testTag("delete_tip_${tip.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = StatusLost,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${tip.homeTeam} 🆚 ${tip.awayTeam}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tip.pick} • معامل ${"%.2f".format(tip.odds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        // One-tap status settlement row
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PredictionStatus.entries) { statusOption ->
                                val selected = tip.statusEnum == statusOption
                                val statusColor = when (statusOption) {
                                    PredictionStatus.WON -> StatusWon
                                    PredictionStatus.LOST -> StatusLost
                                    PredictionStatus.PENDING -> StatusPending
                                    PredictionStatus.VOID -> StatusVoid
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateStatus(tip, statusOption) },
                                    label = {
                                        Text(
                                            text = statusOption.labelAr,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = statusColor,
                                        selectedLabelColor = OnEmerald,
                                        containerColor = PitchSurfaceHigh,
                                        labelColor = statusColor
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = statusColor.copy(alpha = 0.4f),
                                        selectedBorderColor = statusColor
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("status_${tip.id}_${statusOption.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminUsersTab(
    usersState: UiState<List<UserProfile>>,
    onToggleVip: (UserProfile, Boolean) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted)
                },
                label = { Text("ابحث بالاسم أو البريد") },
                singleLine = true,
                colors = adminTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_users_search")
            )
        }

        when (usersState) {
            is UiState.Loading -> item { LoadingStateView() }
            is UiState.Error -> item { ErrorStateView(usersState.message) }
            is UiState.Success -> {
                val filtered = usersState.data.filter { user ->
                    val q = searchQuery.trim().lowercase()
                    q.isEmpty() ||
                        user.displayName.lowercase().contains(q) ||
                        (user.email?.lowercase()?.contains(q) == true)
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "لا يوجد متابعون مطابقون",
                            subtitle = "عندما يسجل المتابعون دخولهم بالتطبيق ستظهر أسماؤهم هنا لتفعيل VIP."
                        )
                    }
                } else {
                    items(filtered, key = { it.userId }) { user ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PitchSurface,
                            border = BorderStroke(
                                1.dp,
                                if (user.vipEnabled) GoldAccent.copy(alpha = 0.5f) else PitchBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (user.vipEnabled) {
                                            Icon(
                                                imageVector = Icons.Rounded.WorkspacePremium,
                                                contentDescription = null,
                                                tint = GoldShimmer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = user.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = user.email ?: user.userId,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "VIP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (user.vipEnabled) GoldShimmer else TextMuted
                                    )
                                    Switch(
                                        checked = user.vipEnabled,
                                        onCheckedChange = { onToggleVip(user, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = OnEmerald,
                                            checkedTrackColor = GoldAccent,
                                            uncheckedThumbColor = TextSecondary,
                                            uncheckedTrackColor = PitchSurfaceHigh
                                        ),
                                        modifier = Modifier.testTag("toggle_vip_${user.userId}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminSettingsTab(
    settings: AppSettings?,
    isBusy: Boolean,
    onSave: (String, String, String, String) -> Unit
) {
    var bannerText by remember(settings?.updatedAt) {
        mutableStateOf(settings?.dailyBannerText ?: "أقوى اختيارات أمين اليومية")
    }
    var vipMessage by remember(settings?.updatedAt) {
        mutableStateOf(settings?.vipMessage ?: "احصل على توقعات النخبة اليومية والكوبونات الخاصة.")
    }
    var contactLabel by remember(settings?.updatedAt) {
        mutableStateOf(settings?.contactLabel ?: "تواصل مع أمين لتفعيل VIP")
    }
    var contactUrl by remember(settings?.updatedAt) {
        mutableStateOf(settings?.contactUrl ?: "")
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
                border = BorderStroke(1.dp, PitchBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "إعدادات العرض والتواصل",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldShimmer
                    )
                    OutlinedTextField(
                        value = bannerText,
                        onValueChange = { bannerText = it.take(200) },
                        label = { Text("عنوان البانر اليومي") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vipMessage,
                        onValueChange = { vipMessage = it.take(300) },
                        label = { Text("رسالة قسم VIP") },
                        minLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contactLabel,
                        onValueChange = { contactLabel = it.take(80) },
                        label = { Text("نص زر التواصل") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contactUrl,
                        onValueChange = { contactUrl = it.take(300) },
                        label = { Text("رابط فيسبوك / واتساب / تيليجرام (https://...)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_contact_url_input")
                    )

                    Button(
                        onClick = { onSave(contactUrl, contactLabel, vipMessage, bannerText) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = OnEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_settings_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = OnEmerald,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.save))
                        }
                    }
                }
            }
        }
    }
}
