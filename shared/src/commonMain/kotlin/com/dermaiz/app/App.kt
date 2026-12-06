package com.dermaiz.app

import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dermaiz.app.domain.TriageEngine
import com.dermaiz.app.domain.TriageResult
import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.AnalysisApiClient
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import com.dermaiz.app.ui.screens.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
@Composable
fun App() {
    DermaTheme {
        val navController = rememberNavController()
        val scope = rememberCoroutineScope()

        var pendingImageBytes by remember { mutableStateOf<ByteArray?>(null) }
        var preselectedDoctor by remember { mutableStateOf<DoctorProfile?>(null) }
        var lastTriageResult by remember { mutableStateOf<TriageResult?>(null) }
        var isSubmitting by remember { mutableStateOf(false) }
        var submitError by remember { mutableStateOf<String?>(null) }

        NavHost(navController = navController, startDestination = "login") {

            // 1. Giriş Sayfası
            composable("login") {
                LoginScreen(
                    onNavigateToPatient = {
                        navController.navigate("patient_home") {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                    onNavigateToDoctor = {
                        navController.navigate("doctor_evaluation") {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                    onNavigateToCompleteProfile = {
                        navController.navigate("complete_profile") {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate("register")
                    }
                )
            }

            // 1.5 Google Girişi Sonrası Profil Tamamlama
            composable("complete_profile") {
                CompleteProfileScreen(
                    onNavigateToPatient = {
                        navController.navigate("patient_home") {
                            popUpTo("complete_profile") { inclusive = true }
                        }
                    },
                    onNavigateToDoctor = {
                        navController.navigate("doctor_evaluation") {
                            popUpTo("complete_profile") { inclusive = true }
                        }
                    },
                    onLogout = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // 2. Kayıt Ol Sayfası
            composable("register") {
                RegisterScreen(
                    onNavigateBackToLogin = {
                        navController.popBackStack()
                    }
                )
            }

            // 3. Hasta Ana Ekranı
            composable("patient_home") {
                PatientHomeScreen(
                    onNavigateToAnalysis = { chosenDoctor ->
                        preselectedDoctor = chosenDoctor
                        submitError = null
                        navController.navigate("image_selection")
                    },
                    onLogout = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // 4. Fotoğraf Seçim Ekranı
            composable("image_selection") {
                ImageSelectionScreen(
                    onBack = { navController.popBackStack() },
                    onImageSelected = { imageBytes ->
                        pendingImageBytes = imageBytes
                        submitError = null
                        navController.navigate("symptom_form")
                    }
                )
            }

            // 5. Belirti Formu -> FastAPI Analizi + Grad-CAM + Triyaj + Storage + Veritabanı
            composable("symptom_form") {
                SymptomFormScreen(
                    preselectedDoctor = preselectedDoctor,
                    isSubmitting = isSubmitting,
                    errorMessage = submitError,
                    onBack = { navController.popBackStack() },
                    onSubmit = { duration, bodyLocation, hasBleeding, hasItching, familyHistory, selectedDoctor, changes ->
                        val bytes = pendingImageBytes
                        val currentUser = Supabase.client.auth.currentUserOrNull()
                        if (bytes == null || currentUser == null) {
                            submitError = "Fotoğraf veya oturum bilgisi eksik."
                            return@SymptomFormScreen
                        }

                        scope.launch {
                            isSubmitting = true
                            submitError = null
                            try {
                                val analysis = try {
                                    AnalysisApiClient.analyzeLesion(bytes)
                                } catch (_: Exception) {
                                    null
                                }

                                if (analysis != null && !analysis.isQualityOk) {
                                    submitError = analysis.qualityMessage
                                        ?: "Fotoğraf kalitesi yetersiz, lütfen yeniden çekin."
                                    return@launch
                                }

                                val imageUrl = LesionRepository.uploadLesionImage(
                                    bytes = bytes,
                                    patientId = currentUser.id
                                )

                                val gradcamUrl = analysis?.gradcamBase64?.let { rawBase64 ->
                                    try {
                                        val cleanBase64 = rawBase64.substringAfter("base64,", rawBase64).trim()
                                        val gradcamBytes = Base64.decode(cleanBase64)
                                        LesionRepository.uploadGradcamImage(
                                            bytes = gradcamBytes,
                                            patientId = currentUser.id
                                        )
                                    } catch (_: Exception) {
                                        null
                                    }
                                }

                                val triage = TriageEngine.evaluate(
                                    aiPrediction = analysis?.prediction,
                                    aiConfidence = analysis?.confidence,
                                    isQualityOk = analysis?.isQualityOk ?: true,
                                    duration = duration,
                                    hasBleeding = hasBleeding,
                                    hasItching = hasItching,
                                    familyHistory = familyHistory,
                                    bodyLocation = bodyLocation,
                                    changes = changes
                                )

                                val record = LesionRecord(
                                    patientId = currentUser.id,
                                    patientEmail = currentUser.email,
                                    doctorId = selectedDoctor?.userId,
                                    doctorName = selectedDoctor?.fullName,
                                    hospitalName = selectedDoctor?.hospitalName,
                                    imageUrl = imageUrl,
                                    duration = duration,
                                    hasBleeding = hasBleeding,
                                    hasItching = hasItching,
                                    familyHistory = familyHistory,
                                    bodyLocation = bodyLocation,
                                    changes = changes,
                                    aiPrediction = analysis?.prediction,
                                    aiConfidence = analysis?.confidence,
                                    gradcamUrl = gradcamUrl,
                                    systemPriority = triage.combinedPriority,
                                    status = "pending"
                                )
                                LesionRepository.createRecord(record)
                                pendingImageBytes = null
                                preselectedDoctor = null
                                lastTriageResult = triage
                                navController.navigate("referral_prototype") {
                                    popUpTo("patient_home") { inclusive = false }
                                }
                            } catch (e: Exception) {
                                submitError = "Kayıt gönderilemedi: ${e.message}"
                            } finally {
                                isSubmitting = false
                            }
                        }
                    }
                )
            }

            // 6. MHRS / Neyim Var? Yönlendirme Prototipi
            composable("referral_prototype") {
                val result = lastTriageResult ?: TriageEngine.evaluate(
                    aiPrediction = null,
                    aiConfidence = null,
                    duration = "",
                    hasBleeding = false,
                    changes = ""
                )
                ReferralPrototypeScreen(
                    triageResult = result,
                    onDone = {
                        navController.navigate("patient_home") {
                            popUpTo("patient_home") { inclusive = true }
                        }
                    }
                )
            }

            // 7. Doktor Değerlendirme Paneli
            composable("doctor_evaluation") {
                DoctorEvaluationScreen(
                    onLogout = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
