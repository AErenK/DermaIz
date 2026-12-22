package com.dermaiz.app

import androidx.compose.runtime.Composable

data class ImageQualityReport(
    val isGood: Boolean,
    val brightnessScore: Int, // 0..100
    val sharpnessScore: Int,  // 0..100
    val summary: String
)

interface ClinicalActions {
    fun exportAndSharePdf(
        title: String,
        bodyLocation: String,
        duration: String,
        priority: String,
        statusText: String,
        explanation: String,
        doctorName: String,
        doctorNotes: String
    ): Boolean

    fun scheduleFollowUpReminder(
        days: Int = 14,
        title: String = "Dermaİz Lezyon Kontrolü",
        note: String = "Lezyonunuzda boyut, renk veya şekil değişimi olup olmadığını kontrol etmek için yeni bir fotoğraf yükleyebilirsiniz."
    ): Boolean
}

@Composable
expect fun rememberClinicalActions(): ClinicalActions

expect fun analyzeImageQuality(bytes: ByteArray): ImageQualityReport
