package com.dermaiz.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LesionRecord(
    val id: String? = null,
    @SerialName("patient_id") val patientId: String,
    @SerialName("patient_email") val patientEmail: String? = null,
    @SerialName("image_url") val imageUrl: String,
    val duration: String,
    @SerialName("has_bleeding") val hasBleeding: Boolean = false,
    val changes: String,
    @SerialName("ai_prediction") val aiPrediction: String? = null,
    @SerialName("ai_confidence") val aiConfidence: Double? = null,
    @SerialName("gradcam_url") val gradcamUrl: String? = null,
    @SerialName("system_priority") val systemPriority: String = "Orta",
    @SerialName("doctor_priority") val doctorPriority: String? = null,
    @SerialName("doctor_notes") val doctorNotes: String? = null,
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String? = null
)
