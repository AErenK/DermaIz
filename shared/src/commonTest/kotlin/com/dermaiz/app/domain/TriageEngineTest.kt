package com.dermaiz.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TriageEngineTest {

    @Test
    fun highRiskPredictionIsHighPriority() {
        val result = TriageEngine.evaluate(
            aiPrediction = "mel",
            aiConfidence = 0.72,
            isQualityOk = true,
            duration = "2 ay",
            hasBleeding = false,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Yüksek", result.imageOnlyPriority)
        assertEquals("Yüksek", result.combinedPriority)
    }

    @Test
    fun bleedingEscalatesBenignImageToHighPriority() {
        val result = TriageEngine.evaluate(
            aiPrediction = "nv",
            aiConfidence = 0.88,
            isQualityOk = true,
            duration = "3 hafta",
            hasBleeding = true,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Düşük", result.imageOnlyPriority)
        assertEquals("Yüksek", result.combinedPriority)
        assertTrue(result.rationale.contains("Kanama"))
    }

    @Test
    fun moderateRiskWithFamilyHistoryEscalatesToHigh() {
        val result = TriageEngine.evaluate(
            aiPrediction = "bkl",
            aiConfidence = 0.65,
            isQualityOk = true,
            duration = "6 ay",
            hasBleeding = false,
            familyHistory = true,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Orta", result.imageOnlyPriority)
        assertEquals("Yüksek", result.combinedPriority)
    }

    @Test
    fun lowQualityImageNeverReturnsLowPriority() {
        val result = TriageEngine.evaluate(
            aiPrediction = "normal",
            aiConfidence = 0.90,
            isQualityOk = false,
            duration = "1 hafta",
            hasBleeding = false,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Belirsiz (Yeni Görsel Gerekli)", result.imageOnlyPriority)
        assertEquals("Orta", result.combinedPriority)
    }

    @Test
    fun benignStableCaseRemainsLowPriority() {
        val result = TriageEngine.evaluate(
            aiPrediction = "nv",
            aiConfidence = 0.91,
            isQualityOk = true,
            duration = "1 yıl",
            hasBleeding = false,
            hasItching = false,
            familyHistory = false,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Düşük", result.imageOnlyPriority)
        assertEquals("Düşük", result.combinedPriority)
    }

    @Test
    fun acneWithItchingEscalatesToModeratePriority() {
        val result = TriageEngine.evaluate(
            aiPrediction = "acne",
            aiConfidence = 0.89,
            isQualityOk = true,
            duration = "10 gün",
            hasBleeding = false,
            hasItching = true,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Düşük", result.imageOnlyPriority)
        assertEquals("Orta", result.combinedPriority)
    }

    @Test
    fun sccPredictionIsHighPriority() {
        val result = TriageEngine.evaluate(
            aiPrediction = "scc",
            aiConfidence = 0.71,
            isQualityOk = true,
            duration = "2 ay",
            hasBleeding = false,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Yüksek", result.imageOnlyPriority)
        assertEquals("Yüksek", result.combinedPriority)
    }

    @Test
    fun bullousPredictionStartsAtModeratePriority() {
        val result = TriageEngine.evaluate(
            aiPrediction = "bullous",
            aiConfidence = 0.76,
            isQualityOk = true,
            duration = "5 gün",
            hasBleeding = false,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Orta", result.imageOnlyPriority)
        assertEquals("Orta", result.combinedPriority)
    }

    @Test
    fun vitiligoStableRemainsLowPriority() {
        val result = TriageEngine.evaluate(
            aiPrediction = "vitiligo",
            aiConfidence = 0.84,
            isQualityOk = true,
            duration = "6 ay",
            hasBleeding = false,
            hasItching = false,
            changes = "Belirgin değişim yok"
        )
        assertEquals("Düşük", result.imageOnlyPriority)
        assertEquals("Düşük", result.combinedPriority)
    }
}
