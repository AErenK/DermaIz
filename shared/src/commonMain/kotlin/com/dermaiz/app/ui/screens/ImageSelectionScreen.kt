package com.dermaiz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.ImageQualityReport
import com.dermaiz.app.analyzeImageQuality
import com.dermaiz.app.rememberCameraLauncher
import com.dermaiz.app.toImageBitmap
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
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }
    var qualityReport by remember { mutableStateOf<ImageQualityReport?>(null) }
    val pendingBitmap = remember(pendingBytes) { pendingBytes?.toImageBitmap() }

    val handlePickedBytes: (ByteArray) -> Unit = { bytes ->
        pendingBytes = bytes
        qualityReport = analyzeImageQuality(bytes)
        cameraError = null
    }

    val galleryLauncher = rememberFilePickerLauncher(
        type = PickerType.Image,
        title = "Lezyon Fotoğrafı Seç"
    ) { file ->
        file?.let { selectedFile ->
            coroutineScope.launch {
                handlePickedBytes(selectedFile.readBytes())
            }
        }
    }

    val cameraLauncher = rememberCameraLauncher { bytes ->
        if (bytes != null && bytes.isNotEmpty()) {
            handlePickedBytes(bytes)
        } else {
            cameraError = "Kamera açılamadı veya çekim iptal edildi. Kamera iznini kontrol edin."
        }
    }

    DermaHeroSheetScaffold(
        title = "Lezyon Fotoğrafı Yükle",
        subtitle = "Doğru ön değerlendirme için net ve iyi aydınlatılmış bir görsel seçin veya çekin.",
        badgeText = "Kalite Kontrollü Çekim",
        onBack = onBack
    ) {
        if (pendingBytes != null && pendingBitmap != null && qualityReport != null) {
            val report = qualityReport!!
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black.copy(alpha = 0.06f))
                    ) {
                        Image(
                            bitmap = pendingBitmap,
                            contentDescription = "Seçilen lezyon fotoğrafı",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = (if (report.isGood) SuccessColor else WarningColor).copy(alpha = 0.92f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                        ) {
                            Text(
                                text = if (report.isGood) "Kalite Uygun" else "Kalite Uyarısı",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Text(
                        text = report.summary,
                        fontSize = 12.5.sp,
                        color = if (report.isGood) SuccessColor else WarningColor,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QualityMetricBar(
                            label = "Işık Dengesi",
                            score = report.brightnessScore,
                            accent = if (report.brightnessScore in 22..90) SuccessColor else WarningColor,
                            modifier = Modifier.weight(1f)
                        )
                        QualityMetricBar(
                            label = "Netlik",
                            score = report.sharpnessScore,
                            accent = if (report.sharpnessScore >= 24) SecondaryAzure else WarningColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            DermaGradientPillButton(
                text = if (report.isGood) "Bu Fotoğrafla Devam Et" else "Yine de Devam Et",
                onClick = { onImageSelected(pendingBytes!!) }
            )

            OutlinedButton(
                onClick = {
                    pendingBytes = null
                    qualityReport = null
                },
                shape = RoundedCornerShape(27.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = GlassSurfaceColor,
                    contentColor = PrimaryNavy
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Farklı Fotoğraf Seç / Tekrar Çek", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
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

            DermaGradientPillButton(
                text = "Kamera ile Çek",
                onClick = {
                    cameraError = null
                    cameraLauncher()
                }
            )

            OutlinedButton(
                onClick = {
                    cameraError = null
                    galleryLauncher.launch()
                },
                shape = RoundedCornerShape(27.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = GlassSurfaceColor,
                    contentColor = PrimaryNavy
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Galeriden Fotoğraf Seç", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (cameraError != null) {
            Surface(
                color = ErrorContainerBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = cameraError!!,
                    fontSize = 12.sp,
                    color = OnErrorContainer,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun QualityMetricBar(
    label: String,
    score: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 11.sp, color = OnSurfaceVariant, fontWeight = FontWeight.Medium)
            Text("%$score", fontSize = 11.sp, color = PrimaryNavy, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(BorderSubtle.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((score / 100f).coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent)
            )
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
