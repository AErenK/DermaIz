package com.dermaiz.app.network

import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.model.LesionRecord
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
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
}
