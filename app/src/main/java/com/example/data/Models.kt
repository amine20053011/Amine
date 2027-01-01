package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "amine20050311@gmail.com"
const val APP_SETTINGS_DOC_ID = "app_config"

enum class PredictionCategory(val labelAr: String, val isVipTier: Boolean) {
    FREE("مجاني", false),
    COMBO("كوبون مجمّع", false),
    VIP("VIP", true),
    VIP_COMBO("كوبون VIP", true);

    companion object {
        fun fromRaw(raw: String?): PredictionCategory {
            return entries.firstOrNull { it.name == raw } ?: FREE
        }
    }
}

enum class PredictionStatus(val labelAr: String) {
    PENDING("انتظار"),
    WON("رابح"),
    LOST("خاسر"),
    VOID("ملغي");

    companion object {
        fun fromRaw(raw: String?): PredictionStatus {
            return entries.firstOrNull { it.name == raw } ?: PENDING
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Prediction(
    @DocumentId val id: String = "",
    val league: String = "",
    val homeTeam: String = "",
    val awayTeam: String = "",
    val matchTime: String = "",
    val matchDate: String = "",
    val pick: String = "",
    val odds: Double = 1.50,
    val confidence: Long = 3L,
    val category: String = PredictionCategory.FREE.name,
    val status: String = PredictionStatus.PENDING.name,
    val visibility: String = "PUBLIC",
    val analysis: String? = null,
    val authorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: PredictionCategory get() = PredictionCategory.fromRaw(category)
    val statusEnum: PredictionStatus get() = PredictionStatus.fromRaw(status)
    val confidenceStars: Int get() = confidence.toInt().coerceIn(1, 5)
    val isVipCollection: Boolean get() = visibility == "VIP" || categoryEnum.isVipTier
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val vipEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val visibility: String = "PUBLIC",
    val contactUrl: String? = null,
    val contactLabel: String? = null,
    val vipMessage: String? = null,
    val dailyBannerText: String? = null,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PredictionStats(
    val total: Int = 0,
    val won: Int = 0,
    val lost: Int = 0,
    val pending: Int = 0,
    val voidCount: Int = 0,
    val winRatePercent: Int = 0,
    val averageOdds: Double = 0.0,
    val winStreak: Int = 0
)

fun computePredictionStats(predictions: List<Prediction>): PredictionStats {
    if (predictions.isEmpty()) return PredictionStats()
    val won = predictions.count { it.statusEnum == PredictionStatus.WON }
    val lost = predictions.count { it.statusEnum == PredictionStatus.LOST }
    val pending = predictions.count { it.statusEnum == PredictionStatus.PENDING }
    val voidCount = predictions.count { it.statusEnum == PredictionStatus.VOID }
    val decided = won + lost
    val winRate = if (decided > 0) ((won.toDouble() / decided) * 100.0).toInt() else 0
    val avgOdds = predictions.map { it.odds }.filter { it > 1.0 }.average().let {
        if (it.isNaN()) 0.0 else it
    }
    var streak = 0
    val settledOrdered = predictions
        .filter { it.statusEnum == PredictionStatus.WON || it.statusEnum == PredictionStatus.LOST }
        .sortedByDescending { it.matchDate + "_" + (it.createdAt?.seconds ?: 0L).toString().padStart(12, '0') }
    for (tip in settledOrdered) {
        if (tip.statusEnum == PredictionStatus.WON) streak++ else break
    }
    return PredictionStats(
        total = predictions.size,
        won = won,
        lost = lost,
        pending = pending,
        voidCount = voidCount,
        winRatePercent = winRate,
        averageOdds = avgOdds,
        winStreak = streak
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PredictionInput(
    val existingId: String? = null,
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val matchDate: String,
    val matchTime: String,
    val pick: String,
    val odds: Double,
    val confidence: Int,
    val category: PredictionCategory,
    val status: PredictionStatus,
    val analysis: String
)

fun buildShareText(prediction: Prediction): String = buildString {
    val tierTag = if (prediction.isVipCollection) "👑 VIP | " else ""
    appendLine("⚽ Tips By Amine | ${tierTag}${prediction.league}")
    appendLine("━━━━━━━━━━━━━━━━━━")
    appendLine("${prediction.homeTeam} 🆚 ${prediction.awayTeam}")
    appendLine("🕒 ${prediction.matchTime}")
    appendLine("🎯 التوقع: ${prediction.pick}")
    appendLine("📈 المعامل: ${"%.2f".format(prediction.odds)}")
    appendLine("⭐ الثقة: ${prediction.confidenceStars}/5")
    if (prediction.statusEnum != PredictionStatus.PENDING) {
        val statusIcon = when (prediction.statusEnum) {
            PredictionStatus.WON -> "✅"
            PredictionStatus.LOST -> "❌"
            PredictionStatus.VOID -> "⚪"
            PredictionStatus.PENDING -> "⏳"
        }
        appendLine("الحالة: $statusIcon ${prediction.statusEnum.labelAr}")
    }
    if (!prediction.analysis.isNullOrBlank()) {
        appendLine()
        appendLine("📝 التحليل: ${prediction.analysis}")
    }
    appendLine()
    append("#TipsByAmine #توقعات_كرة_القدم")
}
