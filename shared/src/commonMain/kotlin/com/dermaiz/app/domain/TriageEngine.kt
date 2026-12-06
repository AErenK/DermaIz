package com.dermaiz.app.domain

data class TriageResult(
    val imageOnlyPriority: String,
    val combinedPriority: String,
    val rationale: String,
    val recommendedDepartment: String = "Dermatoloji (Cildiye) Polikliniği",
    val urgencyAdvice: String
)

object TriageEngine {
    private val highRiskClasses = setOf("mel", "melanoma", "bcc", "akiec")
    private val moderateRiskClasses = setOf("bkl", "df", "vasc")

    /**
     * 1. Yaklaşım (yalnızca görüntü) ve 2. Yaklaşım (görüntü + belirti)
     * triyaj önceliklerini deneysel kurallarla hesaplar.
     */
    fun evaluate(
        aiPrediction: String?,
        aiConfidence: Double?,
        isQualityOk: Boolean = true,
        duration: String,
        hasBleeding: Boolean,
        changes: String
    ): TriageResult {
        val normalizedPred = aiPrediction?.lowercase()?.trim().orEmpty()
        val confidence = aiConfidence ?: 0.0

        // 1. Yaklaşım: Yalnızca görüntü analizi sonucu
        val imageOnlyPriority = when {
            !isQualityOk -> "Belirsiz (Yeni Görsel Gerekli)"
            normalizedPred in highRiskClasses && confidence >= 0.50 -> "Yüksek"
            normalizedPred in highRiskClasses || normalizedPred in moderateRiskClasses -> "Orta"
            else -> "Düşük"
        }

        // Belirti risk sinyalleri
        val normalizedChanges = changes.lowercase()
        val hasRapidOrSuspiciousChange = listOf(
            "büyüdü", "büyüme", "koyulaş", "renk", "şekil", "asimetri", "yara", "kabuk", "hızlı"
        ).any { normalizedChanges.contains(it) }

        // 2. Yaklaşım: Görüntü + Belirti birlikte değerlendirmesi
        val combinedPriority = when {
            !isQualityOk -> "Orta" // Düşük kalite nedeniyle hekim/yeniden çekim önerilir; düşük öncelik verilmez
            imageOnlyPriority == "Yüksek" -> "Yüksek"
            hasBleeding -> "Yüksek"
            imageOnlyPriority == "Orta" && hasRapidOrSuspiciousChange -> "Yüksek"
            hasRapidOrSuspiciousChange -> "Orta"
            imageOnlyPriority == "Orta" -> "Orta"
            else -> "Düşük"
        }

        val reasons = mutableListOf<String>()
        if (!isQualityOk) reasons.add("Görüntü kalitesi düşük olduğu için kesin eleme yapılmadı")
        if (normalizedPred.isNotBlank()) {
            reasons.add("Model tahmini: $aiPrediction (%${(confidence * 100).toInt()})")
        }
        if (hasBleeding) reasons.add("Kanama/sızıntı bildirildi")
        if (hasRapidOrSuspiciousChange) reasons.add("Boyut/renk/şekil değişimi tarif edildi")
        if (duration.isNotBlank()) reasons.add("Süre: $duration")

        val urgencyAdvice = when (combinedPriority) {
            "Yüksek" -> "En kısa sürede (öncelikli olarak) Dermatoloji polikliniğine başvurmanız önerilir."
            "Orta" -> "Yakın dönemde Dermatoloji polikliniğinden randevu almanız önerilir."
            else -> "Rutin takip veya uygun bir zamanda Dermatoloji değerlendirmesi önerilir. Değişiklik olursa tekrar başvurun."
        }

        return TriageResult(
            imageOnlyPriority = imageOnlyPriority,
            combinedPriority = combinedPriority,
            rationale = reasons.joinToString(" • "),
            urgencyAdvice = urgencyAdvice
        )
    }
}
