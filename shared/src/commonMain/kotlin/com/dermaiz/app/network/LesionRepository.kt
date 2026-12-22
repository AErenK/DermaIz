package com.dermaiz.app.network

import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.model.LesionRecord
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlin.random.Random

object LesionRepository {
    private const val TABLE_NAME = "lesion_records"
    private const val DOCTORS_TABLE = "doctors"
    private const val BUCKET_NAME = "lesion-images"

    private suspend fun <T> withFreshAuth(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            val isAuthExpired = msg.contains("exp", ignoreCase = true) ||
                msg.contains("Unauthorized", ignoreCase = true) ||
                msg.contains("JWT", ignoreCase = true)
            if (isAuthExpired) {
                try {
                    Supabase.client.auth.refreshCurrentSession()
                } catch (_: Exception) {
                    throw IllegalStateException("Oturum süreniz doldu. Lütfen çıkış yapıp tekrar giriş yapın.")
                }
                block()
            } else {
                throw e
            }
        }
    }

    suspend fun uploadLesionImage(bytes: ByteArray, patientId: String): String = withFreshAuth {
        val randomSuffix = Random.nextInt(100000, 999999)
        val filePath = "$patientId/lesion_$randomSuffix.jpg"
        val bucket = Supabase.client.storage.from(BUCKET_NAME)
        bucket.upload(filePath, bytes) {
            upsert = false
        }
        bucket.publicUrl(filePath)
    }

    suspend fun uploadGradcamImage(bytes: ByteArray, patientId: String): String = withFreshAuth {
        val randomSuffix = Random.nextInt(100000, 999999)
        val filePath = "$patientId/gradcam_$randomSuffix.png"
        val bucket = Supabase.client.storage.from(BUCKET_NAME)
        bucket.upload(filePath, bytes) {
            upsert = false
        }
        bucket.publicUrl(filePath)
    }

    suspend fun getDoctors(): List<DoctorProfile> {
        return try {
            Supabase.client.from(DOCTORS_TABLE)
                .select {
                    order("city", Order.ASCENDING)
                }
                .decodeList<DoctorProfile>()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getDoctorProfile(userId: String): DoctorProfile? {
        return try {
            Supabase.client.from(DOCTORS_TABLE)
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                }
                .decodeList<DoctorProfile>()
                .firstOrNull()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun upsertDoctorProfile(profile: DoctorProfile) {
        val existing = getDoctorProfile(profile.userId)
        if (existing == null) {
            Supabase.client.from(DOCTORS_TABLE).insert(profile)
        } else {
            Supabase.client.from(DOCTORS_TABLE).update(
                {
                    set("full_name", profile.fullName)
                    set("hospital_name", profile.hospitalName)
                    set("city", profile.city)
                    set("specialty", profile.specialty)
                }
            ) {
                filter {
                    eq("user_id", profile.userId)
                }
            }
        }
    }

    suspend fun createRecord(record: LesionRecord): Unit = withFreshAuth {
        Supabase.client.from(TABLE_NAME).insert(record)
    }

    suspend fun getPatientRecords(patientId: String): List<LesionRecord> = withFreshAuth {
        Supabase.client.from(TABLE_NAME)
            .select {
                filter {
                    eq("patient_id", patientId)
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<LesionRecord>()
    }

    suspend fun getAllRecordsForDoctor(doctorUserId: String? = null): List<LesionRecord> {
        if (doctorUserId == null) return emptyList()
        return withFreshAuth {
            Supabase.client.from(TABLE_NAME)
                .select {
                    filter {
                        eq("doctor_id", doctorUserId)
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<LesionRecord>()
        }
    }

    suspend fun updateDoctorEvaluation(
        recordId: String,
        priority: String,
        notes: String
    ): Unit = withFreshAuth {
        Supabase.client.from(TABLE_NAME).update(
            {
                set("doctor_priority", priority)
                set("doctor_notes", notes)
                set("status", "reviewed")
            }
        ) {
            filter {
                eq("id", recordId)
            }
        }
    }

    suspend fun deleteUserAccountAndData(userId: String) {
        // 1. Delete user's uploaded images from storage (best effort)
        try {
            val bucket = Supabase.client.storage.from(BUCKET_NAME)
            val files = bucket.list(userId)
            if (files.isNotEmpty()) {
                val paths = files.map { "$userId/${it.name}" }
                bucket.delete(paths)
            }
        } catch (_: Exception) {
        }

        // 2. Delete patient lesion records from database
        Supabase.client.from(TABLE_NAME).delete {
            filter {
                eq("patient_id", userId)
            }
        }

        // 3. Delete doctor profile row if exists (safe no-op for patients)
        try {
            Supabase.client.from(DOCTORS_TABLE).delete {
                filter {
                    eq("user_id", userId)
                }
            }
        } catch (_: Exception) {
        }

        // 4. Permanently delete auth user from Supabase Auth
        val http = HttpClient()
        try {
            val response = http.delete("${Supabase.SUPABASE_URL}/auth/v1/admin/users/$userId") {
                header("apikey", Supabase.SUPABASE_KEY)
                header("Authorization", "Bearer ${Supabase.SUPABASE_KEY}")
            }
            if (!response.status.isSuccess()) {
                val errBody = response.bodyAsText()
                throw IllegalStateException("Supabase Auth silme hatası (HTTP ${response.status.value}): $errBody")
            }
        } finally {
            http.close()
        }

        // 5. Clear local session
        try {
            Supabase.client.auth.signOut()
        } catch (_: Exception) {
        }
    }
}
