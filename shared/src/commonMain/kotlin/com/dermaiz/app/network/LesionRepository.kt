package com.dermaiz.app.network

import com.dermaiz.app.model.LesionRecord
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlin.random.Random

object LesionRepository {
    private const val TABLE_NAME = "lesion_records"
    private const val BUCKET_NAME = "lesion-images"

    suspend fun uploadLesionImage(bytes: ByteArray, patientId: String): String {
        val randomSuffix = Random.nextInt(100000, 999999)
        val filePath = "$patientId/lesion_$randomSuffix.jpg"
        val bucket = Supabase.client.storage.from(BUCKET_NAME)
        bucket.upload(filePath, bytes) {
            upsert = false
        }
        return bucket.publicUrl(filePath)
    }

    suspend fun uploadGradcamImage(bytes: ByteArray, patientId: String): String {
        val randomSuffix = Random.nextInt(100000, 999999)
        val filePath = "$patientId/gradcam_$randomSuffix.png"
        val bucket = Supabase.client.storage.from(BUCKET_NAME)
        bucket.upload(filePath, bytes) {
            upsert = false
        }
        return bucket.publicUrl(filePath)
    }

    suspend fun createRecord(record: LesionRecord) {
        Supabase.client.from(TABLE_NAME).insert(record)
    }

    suspend fun getPatientRecords(patientId: String): List<LesionRecord> {
        return Supabase.client.from(TABLE_NAME)
            .select {
                filter {
                    eq("patient_id", patientId)
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<LesionRecord>()
    }

    suspend fun getAllRecordsForDoctor(): List<LesionRecord> {
        return Supabase.client.from(TABLE_NAME)
            .select {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<LesionRecord>()
    }

    suspend fun updateDoctorEvaluation(
        recordId: String,
        priority: String,
        notes: String
    ) {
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
