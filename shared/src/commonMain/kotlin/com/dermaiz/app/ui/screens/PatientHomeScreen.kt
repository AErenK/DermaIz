package com.dermaiz.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun PatientHomeScreen(
    onNavigateToAnalysis: () -> Unit,
    onLogout: () -> Unit
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var records by remember { mutableStateOf<List<LesionRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isLoading = true
        loadError = null
        try {
            val userId = Supabase.client.auth.currentUserOrNull()?.id
            if (userId != null) {
                records = LesionRepository.getPatientRecords(userId)
            }
        } catch (e: Exception) {
            loadError = "Kayıtlar yüklenemedi: ${e.message}"
        } finally {
            isLoading = false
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryNavy),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("D", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Text(
                            text = "Dermaİz",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                    }

                    TextButton(onClick = {
                        scope.launch {
                            try {
                                Supabase.client.auth.signOut()
                            } catch (_: Exception) {
                            }
                            onLogout()
                        }
                    }) {
                        Text("Çıkış", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ErrorColor)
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
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Hoşgeldin Kartı
            Surface(
                color = PrimaryNavy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Hoş Geldiniz,", fontSize = 14.sp, color = SurfaceContainerHigh)
                    Text("Nasıl Yardımcı Olabiliriz?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            // Yeni Analiz Başlat
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Yeni Cilt Analizi", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)

                Surface(
                    color = SurfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(SurfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("📸", fontSize = 28.sp)
                        }

                        Text(
                            text = "Şüpheli lezyonun net bir fotoğrafını yükleyerek ön değerlendirme ve hekim triyajı başlatın.",
                            fontSize = 13.sp,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = onNavigateToAnalysis,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SecondaryAzure),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Yeni Fotoğraf Yükle / Çek", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            // Geçmiş Analizler Listesi
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Geçmiş Analizlerim", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = SecondaryAzure)
                        }
                    }

                    loadError != null -> {
                        Surface(
                            color = ErrorContainerBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = loadError!!,
                                color = OnErrorContainer,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    records.isEmpty() -> {
                        Surface(
                            color = SurfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("📁", fontSize = 32.sp)
                                Text("Henüz bir analiz bulunmuyor.", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                Text(
                                    "İlk lezyonunuzu yükleyerek takibe başlayabilirsiniz.",
                                    fontSize = 12.sp,
                                    color = OnSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    else -> {
                        records.forEach { record ->
                            Surface(
                                color = SurfaceContainerLowest,
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Süre: ${record.duration}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryNavy
                                        )
                                        val isReviewed = record.status == "reviewed"
                                        Surface(
                                            color = if (isReviewed) Color(0xFFDCFCE7) else SurfaceContainerHigh,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (isReviewed) "Hekim İnceledi" else "Değerlendirme Bekliyor",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isReviewed) Color(0xFF166534) else SecondaryAzure,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Değişim: ${record.changes}",
                                        fontSize = 13.sp,
                                        color = OnSurfaceVariant
                                    )

                                    if (record.hasBleeding) {
                                        Text(
                                            text = "Kanama / sızıntı bildirildi",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ErrorColor
                                        )
                                    }

                                    if (record.doctorPriority != null) {
                                        Text(
                                            text = "Hekim Önceliği: ${record.doctorPriority}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SecondaryAzure
                                        )
                                    }
                                    if (!record.doctorNotes.isNullOrBlank()) {
                                        Text(
                                            text = "Hekim Notu: ${record.doctorNotes}",
                                            fontSize = 12.sp,
                                            color = PrimaryNavy
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
