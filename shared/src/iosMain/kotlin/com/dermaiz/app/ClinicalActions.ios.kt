package com.dermaiz.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberClinicalActions(): ClinicalActions = remember {
    object : ClinicalActions {
        override fun exportAndSharePdf(
            title: String,
            bodyLocation: String,
            duration: String,
            priority: String,
            statusText: String,
            explanation: String,
            doctorName: String,
            doctorNotes: String
        ): Boolean = false

        override fun scheduleFollowUpReminder(
            days: Int,
            title: String,
            note: String
        ): Boolean = false
    }
}

actual fun analyzeImageQuality(bytes: ByteArray): ImageQualityReport =
    ImageQualityReport(true, 70, 70, "Görüntü kalite kontrolü hazır.")
