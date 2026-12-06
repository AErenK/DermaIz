package com.dermaiz.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun DoctorEvaluationScreen(
    onLogout: () -> Unit = {},
    onPrioritySelected: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var records by remember { mutableStateOf<List<LesionRecord>>(emptyList()) }
    var selectedRecord by remember { mutableStateOf<LesionRecord?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var selectedPriority by remember { mutableStateOf("Orta") }
    var doctorNotes by remember { mutableStateOf("") }

    suspend fun loadRecords() {
        isLoading = true
        statusMessage = null
        try {
            records = LesionRepository.getAllRecordsForDoctor()
            if (selectedRecord == null && records.isNotEmpty()) {
                val first = records.first()
                selectedRecord = first
                selectedPriority = first.doctorPriority ?: first.systemPriority
                doctorNotes = first.doctorNotes.orEmpty()
            }
        } catch (e: Exception) {
            statusMessage = "Kayıtlar alınamadı: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadRecords()
    }

    Scaffold(
        topBar = {
            Surface(
                color = SurfaceBg.copy(alpha = 0.9f),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Hekim Triyaj Paneli",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy
                    )
                    TextButton(onClick = {
                        scope.launch {
                            try {
                                Supabase.client.auth.signOut()
                            } catch (_: Exception) {
                            }
                            onLogout()
                        }
                    }) {
                        Text("Çıkış", color = ErrorColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        containerColor = SurfaceBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = SecondaryAzure)
                    }
                }

                records.isEmpty() -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Bekleyen Vaka Yok", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Hastalar yeni lezyon kaydı gönderdiğinde burada listelenecektir.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                else -> {
                    Text(
                        text = "Gelen Vakalar (${records.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    records.forEach { record ->
                        val isSelected = selectedRecord?.id == record.id
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) SurfaceContainerHigh else SurfaceContainerLowest
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clickable {
                                    selectedRecord = record
                                    selectedPriority = record.doctorPriority ?: record.systemPriority
                                    doctorNotes = record.doctorNotes.orEmpty()
                                    statusMessage = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = record.patientEmail ?: "Hasta",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = PrimaryNavy
                                    )
                                    Text(
                                        text = "Süre: ${record.duration}",
                                        fontSize = 12.sp,
                                        color = OnSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (record.status == "reviewed") "İncelendi" else "Bekliyor",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (record.status == "reviewed") Color(0xFF166534) else SecondaryAzure
                                )
                            }
                        }
                    }

                    selectedRecord?.let { current ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Seçili Vaka Detayı",
                            style = MaterialTheme.typography.titleLarge,
                            color = PrimaryNavy,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Hasta: ${current.patientEmail ?: current.patientId}", fontWeight = FontWeight.SemiBold)
                                Text("Şikâyet Süresi: ${current.duration}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Kanama: ${if (current.hasBleeding) "Var" else "Yok"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (current.hasBleeding) ErrorColor else PrimaryNavy
                                )
                                Text("Değişim: ${current.changes}", style = MaterialTheme.typography.bodyMedium)
                                Text("Görsel URL: ${current.imageUrl}", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (current.aiPrediction != null) {
                                        "Yapay Zeka Önerisi: ${current.aiPrediction} (%${((current.aiConfidence ?: 0.0) * 100).toInt()})"
                                    } else {
                                        "Yapay Zeka Analizi: Henüz bağlanmadı (Sistem Önerisi: ${current.systemPriority})"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SecondaryAzure
                                )
                            }
                        }

                        Text(
                            text = "Triyaj Öncelik Belirleme",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = "Sistemin önerdiği önceliği değiştirebilir veya onaylayabilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Düşük", "Orta", "Yüksek").forEach { priority ->
                                FilterChip(
                                    selected = selectedPriority == priority,
                                    onClick = { selectedPriority = priority },
                                    label = { Text(priority) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = doctorNotes,
                            onValueChange = { doctorNotes = it },
                            label = { Text("Doktor Değerlendirme Notu") },
                            modifier = Modifier.fillMaxWidth().height(120.dp).padding(bottom = 16.dp),
                            maxLines = 4
                        )

                        if (statusMessage != null) {
                            Text(
                                text = statusMessage!!,
                                color = SecondaryAzure,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }

                        Button(
                            onClick = {
                                val id = current.id ?: return@Button
                                scope.launch {
                                    isSaving = true
                                    statusMessage = null
                                    try {
                                        LesionRepository.updateDoctorEvaluation(
                                            recordId = id,
                                            priority = selectedPriority,
                                            notes = doctorNotes.trim()
                                        )
                                        statusMessage = "Değerlendirme kaydedildi."
                                        records = LesionRepository.getAllRecordsForDoctor()
                                        selectedRecord = records.find { it.id == id }
                                        onPrioritySelected(selectedPriority)
                                    } catch (e: Exception) {
                                        statusMessage = "Kaydetme hatası: ${e.message}"
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            enabled = !isSaving && current.id != null,
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                            } else {
                                Text("Değerlendirmeyi Kaydet")
                            }
                        }
                    }
                }
            }
        }
    }
}
