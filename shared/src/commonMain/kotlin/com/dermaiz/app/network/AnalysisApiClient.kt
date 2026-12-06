package com.dermaiz.app.network

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.header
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
    var baseUrl: String = "https://footnote-nucleus-pretended.ngrok-free.dev"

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
        ) {
            header("ngrok-skip-browser-warning", "true")
        }
        return json.decodeFromString<AnalysisResponse>(response.bodyAsText())
    }
}
