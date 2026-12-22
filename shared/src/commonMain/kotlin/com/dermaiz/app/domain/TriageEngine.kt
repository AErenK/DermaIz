package com.dermaiz.app.domain

data class TriageResult(
    val aiPrediction: String? = null,
    val aiConfidence: Double? = null,
    val imageOnlyPriority: String,
    val combinedPriority: String,
    val rationale: String,
    val recommendedDepartment: String = "Dermatoloji (Cildiye) Polikliniği",
    val urgencyAdvice: String
)

object TriageEngine {
    private val highRiskClasses = setOf("mel", "melanoma", "bcc", "scc", "akiec")
    private val moderateRiskClasses = setOf("bkl", "df", "vasc", "bullous", "drug_eruption")

    /**
     * 1. Yaklaşım (yalnızca görüntü) ve 2. Yaklaşım (görüntü + belirti + klinik öykü)
     * triyaj önceliklerini deneysel kurallarla hesaplar.
     */
    fun evaluate(
        aiPrediction: String?,
        aiConfidence: Double?,
        isQualityOk: Boolean = true,
        duration: String,
        hasBleeding: Boolean,
        hasItching: Boolean = false,
        familyHistory: Boolean = false,
        bodyLocation: String? = null,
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

        // 2. Yaklaşım: Görüntü + Belirti + Aile Öyküsü birlikte değerlendirmesi
        val combinedPriority = when {
            !isQualityOk -> "Orta"
            imageOnlyPriority == "Yüksek" -> "Yüksek"
            hasBleeding -> "Yüksek"
            imageOnlyPriority == "Orta" && (hasRapidOrSuspiciousChange || familyHistory) -> "Yüksek"
            hasRapidOrSuspiciousChange || hasItching || familyHistory -> "Orta"
            imageOnlyPriority == "Orta" -> "Orta"
            else -> "Düşük"
        }

        val reasons = mutableListOf<String>()
        if (!isQualityOk) reasons.add("Görüntü kalitesi düşük olduğu için kesin eleme yapılmadı")
        if (normalizedPred.isNotBlank()) {
            reasons.add("Model tahmini: $aiPrediction (%${(confidence * 100).toInt()})")
        }
        if (!bodyLocation.isNullOrBlank()) reasons.add("Bölge: $bodyLocation")
        if (hasBleeding) reasons.add("Kanama/sızıntı bildirildi")
        if (hasItching) reasons.add("Kaşıntı/ağrı eşlik ediyor")
        if (familyHistory) reasons.add("Ailede cilt kanseri öyküsü mevcut")
        if (hasRapidOrSuspiciousChange) reasons.add("Boyut/renk/şekil değişimi tarif edildi")
        if (duration.isNotBlank()) reasons.add("Süre: $duration")

        val urgencyAdvice = when (combinedPriority) {
            "Yüksek" -> "En kısa sürede (öncelikli olarak) Dermatoloji polikliniğine başvurmanız önerilir."
            "Orta" -> "Yakın dönemde Dermatoloji polikliniğinden randevu almanız önerilir."
            else -> "Rutin takip veya uygun bir zamanda Dermatoloji değerlendirmesi önerilir. Değişiklik olursa tekrar başvurun."
        }

        return TriageResult(
            aiPrediction = aiPrediction,
            aiConfidence = aiConfidence,
            imageOnlyPriority = imageOnlyPriority,
            combinedPriority = combinedPriority,
            rationale = reasons.joinToString(" • "),
            urgencyAdvice = urgencyAdvice
        )
    }
}
