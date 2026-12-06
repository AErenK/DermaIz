package com.dermaiz.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import com.dermaiz.app.rememberCameraLauncher
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerType
import kotlinx.coroutines.launch

@Composable
fun ImageSelectionScreen(
    onBack: () -> Unit = {},
    onImageSelected: (ByteArray) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var cameraError by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberFilePickerLauncher(
        type = PickerType.Image,
        title = "Lezyon Fotoğrafı Seç"
    ) { file ->
        file?.let { selectedFile ->
            coroutineScope.launch {
                val bytes = selectedFile.readBytes()
                onImageSelected(bytes)
            }
        }
    }

    val cameraLauncher = rememberCameraLauncher { bytes ->
        if (bytes != null && bytes.isNotEmpty()) {
            cameraError = null
            onImageSelected(bytes)
        } else {
            cameraError = "Kamera açılamadı veya çekim iptal edildi. Fiziksel cihazda Info.plist kamera iznini kontrol edin."
        }
    }

    GlassBackdrop {
        Scaffold(
            topBar = {
                Surface(color = GlassPillColor, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .height(56.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onBack) {
                                Text("← Ana Sayfa", color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f), thickness = 1.dp)
                    }
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Lezyon Fotoğrafı Yükle",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy
                    )
                    Text(
                        text = "Doğru ön değerlendirme için net ve iyi aydınlatılmış bir görsel seçin veya çekin.",
                        fontSize = 13.sp,
                        color = OnSurfaceVariant
                    )
                }

                // Çekim Kalitesi Rehberi
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                CameraScanIcon(tint = SecondaryAzure, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(
                                    text = "Çekim Kalitesi Rehberi",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy
                                )
                                Text(
                                    text = "Otomatik netlik ve ışık kontrolü uygulanır",
                                    fontSize = 12.sp,
                                    color = OnSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f), thickness = 1.dp)

                        GuideBullet("1. Doğal gün ışığı veya homojen aydınlatma kullanın.")
                        GuideBullet("2. Kamerayı lezyona 10–15 cm mesafeden odaklayın.")
                        GuideBullet("3. Gölge, parlamalar ve hareket bulanıklığından kaçının.")
                    }
                }

                Button(
                    onClick = {
                        cameraError = null
                        cameraLauncher()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Kamera ile Çek", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }

                OutlinedButton(
                    onClick = {
                        cameraError = null
                        galleryLauncher.launch()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = GlassSurfaceColor,
                        contentColor = PrimaryNavy
                    ),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Galeriden Fotoğraf Seç", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }

                if (cameraError != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = cameraError!!,
                            fontSize = 12.sp,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideBullet(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        color = PrimaryNavy
    )
}
