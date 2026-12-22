package com.dermaiz.app

import androidx.compose.ui.window.ComposeUIViewController
import com.dermaiz.app.domain.TriageEngine
import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.AnalysisApiClient
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import com.dermaiz.app.ui.screens.TURKISH_CITIES
import com.dermaiz.app.ui.screens.lesionClassDisplayName
import com.dermaiz.app.ui.screens.lesionClinicalSummary
import com.dermaiz.app.ui.screens.patientFriendlyClassInfo
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.posix.memcpy
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

fun MainViewController() = ComposeUIViewController { App() }

fun handleSupabaseDeepLink(url: NSURL) {
    Supabase.client.handleDeeplinks(url)
}

data class IosSessionState(
    val isAuthenticated: Boolean,
    val needsProfileCompletion: Boolean,
    val userId: String,
    val email: String,
    val role: String,
    val city: String,
    val fullName: String,
    val age: String,
    val gender: String,
    val hospitalName: String,
    val specialty: String,
    val licenseNo: String
)

data class IosDoctorItem(
    val id: String,
    val userId: String,
    val fullName: String,
    val hospitalName: String,
    val city: String,
    val specialty: String
)

data class IosLesionItem(
    val id: String,
    val patientId: String,
    val patientEmail: String,
    val doctorId: String,
    val doctorName: String,
    val hospitalName: String,
    val imageUrl: String,
    val duration: String,
    val hasBleeding: Boolean,
    val hasItching: Boolean,
    val familyHistory: Boolean,
    val bodyLocation: String,
    val changes: String,
    val aiPrediction: String,
    val aiConfidence: Double,
    val hasAiResult: Boolean,
    val gradcamUrl: String,
    val systemPriority: String,
    val doctorPriority: String,
    val doctorNotes: String,
    val status: String,
    val createdAt: String
)

data class IosTriageOutcome(
    val aiPrediction: String,
    val aiConfidence: Double,
    val hasAiResult: Boolean,
    val imageOnlyPriority: String,
    val combinedPriority: String,
    val rationale: String,
    val recommendedDepartment: String,
    val urgencyAdvice: String
)

data class IosClassExplanation(
    val title: String,
    val plainExplanation: String,
    val whatToWatchFor: String
)

@OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class)
object IosDermaBridge {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var authJob: Job? = null

    private fun metaStr(user: UserInfo?, key: String): String {
        return try {
            user?.userMetadata?.get(key)?.jsonPrimitive?.content.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun buildSessionState(user: UserInfo?): IosSessionState {
        if (user == null) {
            return IosSessionState(
                isAuthenticated = false,
                needsProfileCompletion = false,
                userId = "",
                email = "",
                role = "",
                city = "",
                fullName = "",
                age = "",
                gender = "",
                hospitalName = "",
                specialty = "",
                licenseNo = ""
            )
        }
        val role = metaStr(user, "role")
        val city = metaStr(user, "city")
        val fullName = metaStr(user, "full_name").ifBlank { metaStr(user, "name") }
        return IosSessionState(
            isAuthenticated = true,
            needsProfileCompletion = role.isBlank() || city.isBlank(),
            userId = user.id,
            email = user.email.orEmpty(),
            role = role,
            city = city,
            fullName = fullName,
            age = metaStr(user, "age"),
            gender = metaStr(user, "gender"),
            hospitalName = metaStr(user, "hospital_name"),
            specialty = metaStr(user, "specialty"),
            licenseNo = metaStr(user, "license_no")
        )
    }

    fun startObservingAuth(onStateChanged: (IosSessionState) -> Unit) {
        authJob?.cancel()
        authJob = scope.launch {
            Supabase.client.auth.sessionStatus.collectLatest { status ->
                val state = when (status) {
                    is SessionStatus.Authenticated -> {
                        var user = status.session.user ?: Supabase.client.auth.currentUserOrNull()
                        val role = metaStr(user, "role")
                        val city = metaStr(user, "city")
                        if (role.isBlank() || city.isBlank()) {
                            user = try {
                                Supabase.client.auth.retrieveUserForCurrentSession(updateSession = true)
                            } catch (_: Exception) {
                                user
                            }
                        }
                        buildSessionState(user)
                    }
                    is SessionStatus.Initializing -> null
                    else -> buildSessionState(null)
                }
                if (state != null) {
                    withContext(Dispatchers.Main) {
                        onStateChanged(state)
                    }
                }
            }
        }
    }

    fun getCurrentSessionState(): IosSessionState {
        return buildSessionState(Supabase.client.auth.currentUserOrNull())
    }

    fun signInWithEmail(
        email: String,
        password: String,
        expectedRole: String,
        onSuccess: (IosSessionState) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                Supabase.client.auth.signInWith(Email) {
                    this.email = email.trim()
                    this.password = password
                }
                val user = Supabase.client.auth.currentUserOrNull()
                val role = metaStr(user, "role")
                if (role.isNotBlank() && role != expectedRole) {
                    Supabase.client.auth.signOut()
                    val expectedTab = if (role == "doctor") "Hekim Girişi" else "Hasta Girişi"
                    withContext(Dispatchers.Main) {
                        onError("Bu hesap '$expectedTab' rolüne kayıtlı. Lütfen doğru sekmeyi seçin.")
                    }
                    return@launch
                }
                val state = buildSessionState(user)
                withContext(Dispatchers.Main) { onSuccess(state) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Giriş hatası: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun signInWithGoogle(onError: (String) -> Unit) {
        scope.launch {
            try {
                Supabase.client.auth.signInWith(Google)
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Google girişi başlatılamadı: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun registerUser(
        email: String,
        password: String,
        role: String,
        city: String,
        fullName: String,
        age: String,
        gender: String,
        title: String,
        specialty: String,
        hospitalName: String,
        licenseNo: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val cleanName = fullName.trim()
                val titledName = "$title $cleanName".trim()
                Supabase.client.auth.signUpWith(Email) {
                    this.email = email.trim()
                    this.password = password
                    data = buildJsonObject {
                        put("role", role)
                        put("city", city)
                        put("full_name", if (role == "doctor") titledName else cleanName)
                        if (role == "patient") {
                            put("age", age.trim())
                            put("gender", gender)
                        } else {
                            put("hospital_name", hospitalName.trim())
                            put("specialty", specialty)
                            put("license_no", licenseNo.trim())
                        }
                    }
                }
                val signedUser = Supabase.client.auth.currentUserOrNull()
                if (role == "doctor" && signedUser != null) {
                    try {
                        LesionRepository.upsertDoctorProfile(
                            DoctorProfile(
                                userId = signedUser.id,
                                fullName = titledName,
                                hospitalName = hospitalName.trim(),
                                city = city,
                                specialty = specialty
                            )
                        )
                    } catch (_: Exception) {
                    }
                }
                withContext(Dispatchers.Main) {
                    onSuccess("Kayıt oluşturuldu. E-posta doğrulama linkini onayladıktan sonra giriş yapabilirsiniz.")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Kayıt hatası: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun completeProfile(
        role: String,
        city: String,
        fullName: String,
        age: String,
        gender: String,
        title: String,
        specialty: String,
        hospitalName: String,
        licenseNo: String,
        onSuccess: (IosSessionState) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val cleanName = fullName.trim()
                val titledName = "$title $cleanName".trim()
                val currentUser = Supabase.client.auth.currentUserOrNull()
                Supabase.client.auth.updateUser {
                    data = buildJsonObject {
                        put("role", role)
                        put("city", city)
                        put("full_name", if (role == "doctor") titledName else cleanName)
                        if (role == "patient") {
                            put("age", age.trim())
                            put("gender", gender)
                        } else {
                            put("hospital_name", hospitalName.trim())
                            put("specialty", specialty)
                            put("license_no", licenseNo.trim())
                        }
                    }
                }
                if (role == "doctor" && currentUser != null) {
                    LesionRepository.upsertDoctorProfile(
                        DoctorProfile(
                            userId = currentUser.id,
                            fullName = titledName,
                            hospitalName = hospitalName.trim(),
                            city = city,
                            specialty = specialty
                        )
                    )
                }
                val refreshed = try {
                    Supabase.client.auth.retrieveUserForCurrentSession(updateSession = true)
                } catch (_: Exception) {
                    Supabase.client.auth.currentUserOrNull()
                }
                val state = buildSessionState(refreshed)
                withContext(Dispatchers.Main) { onSuccess(state) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Profil kaydedilemedi: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun updatePatientCity(
        city: String,
        onSuccess: (IosSessionState) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                Supabase.client.auth.updateUser {
                    data = buildJsonObject {
                        put("city", city)
                    }
                }
                val refreshed = try {
                    Supabase.client.auth.retrieveUserForCurrentSession(updateSession = true)
                } catch (_: Exception) {
                    Supabase.client.auth.currentUserOrNull()
                }
                val state = buildSessionState(refreshed)
                withContext(Dispatchers.Main) { onSuccess(state) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Şehir güncellenemedi: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun sendPasswordReset(
        email: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val clean = email.trim()
                if (clean.isBlank()) {
                    withContext(Dispatchers.Main) { onError("Lütfen geçerli bir e-posta adresi girin.") }
                    return@launch
                }
                Supabase.client.auth.resetPasswordForEmail(clean)
                withContext(Dispatchers.Main) {
                    onSuccess("Şifre sıfırlama bağlantısı $clean adresine gönderildi.")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Şifre sıfırlama hatası: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun signOut(onDone: () -> Unit) {
        scope.launch {
            try {
                Supabase.client.auth.signOut()
            } catch (_: Exception) {
            }
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun deleteAccountAndData(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val uid = Supabase.client.auth.currentUserOrNull()?.id
                if (uid.isNullOrBlank()) {
                    withContext(Dispatchers.Main) { onError("Aktif kullanıcı oturumu bulunamadı.") }
                    return@launch
                }
                LesionRepository.deleteUserAccountAndData(uid)
                withContext(Dispatchers.Main) { onSuccess() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Hesap silinemedi: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun fetchDoctors(
        onResult: (List<IosDoctorItem>) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val list = LesionRepository.getDoctors().map {
                    IosDoctorItem(
                        id = it.id.orEmpty(),
                        userId = it.userId,
                        fullName = it.fullName,
                        hospitalName = it.hospitalName,
                        city = it.city,
                        specialty = it.specialty
                    )
                }
                withContext(Dispatchers.Main) { onResult(list) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onError(e.message ?: "Hekimler yüklenemedi") }
            }
        }
    }

    fun fetchDoctorProfile(
        userId: String,
        onResult: (IosDoctorItem?) -> Unit
    ) {
        scope.launch {
            val prof = LesionRepository.getDoctorProfile(userId)?.let {
                IosDoctorItem(
                    id = it.id.orEmpty(),
                    userId = it.userId,
                    fullName = it.fullName,
                    hospitalName = it.hospitalName,
                    city = it.city,
                    specialty = it.specialty
                )
            }
            withContext(Dispatchers.Main) { onResult(prof) }
        }
    }

    fun saveDoctorProfile(
        userId: String,
        fullName: String,
        hospitalName: String,
        city: String,
        specialty: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                LesionRepository.upsertDoctorProfile(
                    DoctorProfile(
                        userId = userId,
                        fullName = fullName.trim(),
                        hospitalName = hospitalName.trim(),
                        city = city,
                        specialty = specialty.trim().ifBlank { "Dermatoloji" }
                    )
                )
                withContext(Dispatchers.Main) { onSuccess() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Kaydetme hatası: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    private fun LesionRecord.toIosItem() = IosLesionItem(
        id = id.orEmpty(),
        patientId = patientId,
        patientEmail = patientEmail.orEmpty(),
        doctorId = doctorId.orEmpty(),
        doctorName = doctorName.orEmpty(),
        hospitalName = hospitalName.orEmpty(),
        imageUrl = imageUrl,
        duration = duration,
        hasBleeding = hasBleeding,
        hasItching = hasItching,
        familyHistory = familyHistory,
        bodyLocation = bodyLocation.orEmpty(),
        changes = changes,
        aiPrediction = aiPrediction.orEmpty(),
        aiConfidence = aiConfidence ?: 0.0,
        hasAiResult = !aiPrediction.isNullOrBlank(),
        gradcamUrl = gradcamUrl.orEmpty(),
        systemPriority = systemPriority,
        doctorPriority = doctorPriority.orEmpty(),
        doctorNotes = doctorNotes.orEmpty(),
        status = status,
        createdAt = createdAt.orEmpty()
    )

    fun fetchPatientRecords(
        patientId: String,
        onResult: (List<IosLesionItem>) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val items = LesionRepository.getPatientRecords(patientId).map { it.toIosItem() }
                withContext(Dispatchers.Main) { onResult(items) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onError(e.message ?: "Kayıtlar yüklenemedi") }
            }
        }
    }

    fun fetchDoctorRecords(
        doctorUserId: String,
        onResult: (List<IosLesionItem>) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val items = LesionRepository.getAllRecordsForDoctor(doctorUserId).map { it.toIosItem() }
                withContext(Dispatchers.Main) { onResult(items) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onError(e.message ?: "Vakalar yüklenemedi") }
            }
        }
    }

    private fun NSData.toByteArray(): ByteArray {
        val size = length.toInt()
        if (size == 0) return ByteArray(0)
        val bytes = ByteArray(size)
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), this.bytes, length)
        }
        return bytes
    }

    fun submitAnalysisAndRecord(
        imageData: NSData,
        duration: String,
        bodyLocation: String,
        hasBleeding: Boolean,
        hasItching: Boolean,
        familyHistory: Boolean,
        doctorId: String?,
        doctorName: String?,
        hospitalName: String?,
        changes: String,
        onSuccess: (IosTriageOutcome) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val bytes = imageData.toByteArray()
                val currentUser = Supabase.client.auth.currentUserOrNull()
                if (bytes.isEmpty() || currentUser == null) {
                    withContext(Dispatchers.Main) { onError("Fotoğraf veya oturum bilgisi eksik.") }
                    return@launch
                }

                val analysis = try {
                    AnalysisApiClient.analyzeLesion(bytes)
                } catch (_: Exception) {
                    null
                }

                if (analysis != null && !analysis.isQualityOk) {
                    withContext(Dispatchers.Main) {
                        onError(analysis.qualityMessage ?: "Fotoğraf kalitesi yetersiz, lütfen yeniden çekin.")
                    }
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
                    doctorId = doctorId?.takeIf { it.isNotBlank() },
                    doctorName = doctorName?.takeIf { it.isNotBlank() },
                    hospitalName = hospitalName?.takeIf { it.isNotBlank() },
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

                val outcome = IosTriageOutcome(
                    aiPrediction = triage.aiPrediction.orEmpty(),
                    aiConfidence = triage.aiConfidence ?: 0.0,
                    hasAiResult = !triage.aiPrediction.isNullOrBlank(),
                    imageOnlyPriority = triage.imageOnlyPriority,
                    combinedPriority = triage.combinedPriority,
                    rationale = triage.rationale,
                    recommendedDepartment = triage.recommendedDepartment,
                    urgencyAdvice = triage.urgencyAdvice
                )
                withContext(Dispatchers.Main) { onSuccess(outcome) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Kayıt gönderilemedi: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun updateDoctorEvaluation(
        recordId: String,
        priority: String,
        notes: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                LesionRepository.updateDoctorEvaluation(recordId, priority, notes)
                withContext(Dispatchers.Main) { onSuccess() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Güncelleme hatası: ${e.message ?: "Bilinmeyen hata"}")
                }
            }
        }
    }

    fun getTurkishCities(): List<String> = TURKISH_CITIES

    fun getPatientExplanation(code: String?): IosClassExplanation {
        val info = patientFriendlyClassInfo(code)
        return IosClassExplanation(
            title = info.title,
            plainExplanation = info.plainExplanation,
            whatToWatchFor = info.whatToWatchFor
        )
    }

    fun getClassDisplayName(code: String?): String = lesionClassDisplayName(code)

    fun getClassClinicalSummary(code: String?): String = lesionClinicalSummary(code)
}
