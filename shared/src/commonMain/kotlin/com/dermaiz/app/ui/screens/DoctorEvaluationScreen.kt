package com.dermaiz.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import com.dermaiz.app.toImageBitmap
import io.github.jan.supabase.auth.auth
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.launch

private val imageHttpClient by lazy { HttpClient() }

@Composable
private fun RemoteLesionImage(
    url: String?,
    label: String,
    emptyText: String,
    modifier: Modifier = Modifier,
    onImageClick: (ImageBitmap) -> Unit = {}
) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    var isLoading by remember(url) { mutableStateOf(url != null) }
    var hasError by remember(url) { mutableStateOf(false) }

    LaunchedEffect(url) {
        if (url.isNullOrBlank()) {
            bitmap = null
            isLoading = false
            hasError = false
            return@LaunchedEffect
        }
        isLoading = true
        hasError = false
        try {
            val bytes: ByteArray = imageHttpClient.get(url).body()
            val decoded = bytes.toImageBitmap()
            bitmap = decoded
            hasError = decoded == null
        } catch (_: Exception) {
            bitmap = null
            hasError = true
        } finally {
            isLoading = false
        }
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryNavy,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceContainerHigh)
                .then(
                    if (bitmap != null) {
                        Modifier.clickable { bitmap?.let(onImageClick) }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                url.isNullOrBlank() -> {
                    Text(
                        text = emptyText,
                        fontSize = 11.sp,
                        color = OnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                isLoading -> {
                    CircularProgressIndicator(
                        color = SecondaryAzure,
                        modifier = Modifier.size(24.dp)
                    )
                }
                hasError || bitmap == null -> {
                    Text(
                        text = "Görsel yüklenemedi",
                        fontSize = 11.sp,
                        color = ErrorColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                else -> {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun DoctorEvaluationScreen(
    onLogout: () -> Unit = {},
    onPrioritySelected: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var records by remember { mutableStateOf<List<LesionRecord>>(emptyList()) }
    var selectedRecord by remember { mutableStateOf<LesionRecord?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var selectedPriority by remember { mutableStateOf("Orta") }
    var doctorNotes by remember { mutableStateOf("") }
    var zoomedImage by remember { mutableStateOf<Pair<String, ImageBitmap>?>(null) }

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

    zoomedImage?.let { (title, bmp) ->
        Dialog(onDismissRequest = { zoomedImage = null }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Image(
                        bitmap = bmp,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = { zoomedImage = null }) {
                        Text("Kapat")
                    }
                }
            }
        }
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
                        .statusBarsPadding()
                        .height(56.dp)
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
                        focusManager.clearFocus()
                        keyboardController?.hide()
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
                .navigationBarsPadding()
                .imePadding()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    })
                }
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
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Hasta: ${current.patientEmail ?: current.patientId}", fontWeight = FontWeight.SemiBold)
                                Text("Şikâyet Süresi: ${current.duration}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Kanama: ${if (current.hasBleeding) "Var" else "Yok"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (current.hasBleeding) ErrorColor else PrimaryNavy
                                )
                                Text("Değişim: ${current.changes}", style = MaterialTheme.typography.bodyMedium)

                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RemoteLesionImage(
                                        url = current.imageUrl,
                                        label = "Orijinal Lezyon",
                                        emptyText = "Görsel yok",
                                        modifier = Modifier.weight(1f),
                                        onImageClick = { bmp -> zoomedImage = "Orijinal Lezyon" to bmp }
                                    )
                                    RemoteLesionImage(
                                        url = current.gradcamUrl,
                                        label = "Grad-CAM Isı Haritası",
                                        emptyText = "Bu kayıt için Grad-CAM yok",
                                        modifier = Modifier.weight(1f),
                                        onImageClick = { bmp -> zoomedImage = "Grad-CAM Isı Haritası" to bmp }
                                    )
                                }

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
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        selectedPriority = priority
                                    },
                                    label = { Text(priority) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = doctorNotes,
                            onValueChange = { doctorNotes = it },
                            label = { Text("Doktor Değerlendirme Notu") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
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
                                focusManager.clearFocus()
                                keyboardController?.hide()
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
