package com.dermaiz.app.network

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AnalysisResponse(
    val prediction: String,
    val confidence: Double,
    @SerialName("is_quality_ok") val isQualityOk: Boolean = true,
    @SerialName("quality_message") val qualityMessage: String? = null,
    @SerialName("gradcam_base64") val gradcamBase64: String? = null
)

object AnalysisApiClient {
    // Android emülatör için 10.0.2.2, iOS simülatör için 127.0.0.1 kullanılır
    var baseUrl: String = "http://192.168.1.102:8000"

    private val httpClient = HttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun analyzeLesion(imageBytes: ByteArray): AnalysisResponse {
        val response = httpClient.submitFormWithBinaryData(
            url = "$baseUrl/analyze",
            formData = formData {
                append(
                    key = "file",
                    value = imageBytes,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, "image/jpeg")
                        append(HttpHeaders.ContentDisposition, "filename=\"lesion.jpg\"")
                    }
                )
            }
        )
        return json.decodeFromString<AnalysisResponse>(response.bodyAsText())
    }
}
