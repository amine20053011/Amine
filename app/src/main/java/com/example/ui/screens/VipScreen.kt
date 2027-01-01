package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.Prediction
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.PredictionCard
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldShimmer
import com.example.ui.theme.OnGold
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PitchSurface
import com.example.ui.theme.PitchSurfaceHigh
import com.example.ui.theme.StadiumNightBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VipScreen(
    isVipAllowed: Boolean,
    vipPredictionsState: UiState<List<Prediction>>,
    settings: AppSettings?,
    onPredictionClick: (Prediction) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Luxury VIP Banner Header
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f)),
                color = PitchSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LocalArtworkImage(
                        resId = R.drawable.img_vip_banner_1798825581502,
                        contentDescription = stringResource(R.string.cd_vip_banner),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        StadiumNightBg.copy(alpha = 0.25f),
                                        StadiumNightBg.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = GoldContainer,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, GoldShimmer.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isVipAllowed) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                                        contentDescription = null,
                                        tint = if (isVipAllowed) EmeraldBright else GoldShimmer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isVipAllowed) stringResource(R.string.vip_active_badge) else "VIP CLUB",
                                        fontFamily = if (isVipAllowed) MaterialTheme.typography.labelSmall.fontFamily else OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isVipAllowed) EmeraldBright else GoldShimmer
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.vip_locked_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = GoldShimmer
                            )
                            Text(
                                text = settings?.vipMessage?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.vip_locked_default),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        if (!isVipAllowed) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PitchSurface,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GoldContainer,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = GoldShimmer,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Text(
                            text = "هذا القسم مخصص لأعضاء VIP فقط",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "توقعات النخبة والكوبونات المجمّعة القوية محمية بالكامل ولا تظهر إلا بعد أن يفعّل لك أمين صلاحية VIP لحسابك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PitchSurfaceHigh, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VipPerkRow("توقعات فردية يومية بثقة عالية (4–5 نجوم)")
                            VipPerkRow("كوبونات مجمّعة مدروسة بمعاملات مميزة")
                            VipPerkRow("تحليل فني مفصّل وتحديث فوري للنتائج")
                        }

                        val contactUrl = settings?.contactUrl?.trim().orEmpty()
                        if (contactUrl.startsWith("http://") || contactUrl.startsWith("https://")) {
                            Button(
                                onClick = {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(contactUrl))
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        onShowMessage("تعذر فتح رابط التواصل، تحقق منه لاحقاً")
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAccent,
                                    contentColor = OnGold
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("vip_contact_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = settings?.contactLabel?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.vip_contact_cta),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Surface(
                                color = GoldContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "تواصل مع أمين عبر صفحته على فيسبوك لطلب تفعيل حسابك في قسم VIP.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldShimmer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            when (vipPredictionsState) {
                is UiState.Loading -> item { LoadingStateView() }
                is UiState.Error -> item { ErrorStateView(vipPredictionsState.message) }
                is UiState.Success -> {
                    val tips = vipPredictionsState.data
                    if (tips.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "لا توجد توقعات VIP الآن",
                                subtitle = stringResource(R.string.vip_pending_empty)
                            )
                        }
                    } else {
                        items(tips, key = { "vip_${it.id}" }) { tip ->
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
}

@Composable
private fun VipPerkRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = GoldShimmer,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
    }
}
