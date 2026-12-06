package com.dermaiz.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.domain.TriageResult

@Composable
fun ReferralPrototypeScreen(
    triageResult: TriageResult,
    onDone: () -> Unit
) {
    val priorityColor = when (triageResult.combinedPriority) {
        "Yüksek" -> ErrorColor
        "Orta" -> Color(0xFFD97706)
        else -> Color(0xFF16A34A)
    }

    Scaffold(containerColor = SurfaceBg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Ön Değerlendirme ve Yönlendirme",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryNavy
            )

            Surface(
                color = SurfaceContainerLowest,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Önerilen Triyaj Önceliği: ${triageResult.combinedPriority}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = priorityColor
                    )
                    Text(
                        text = "Önerilen Bölüm: ${triageResult.recommendedDepartment}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryNavy
                    )
                    Text(
                        text = triageResult.urgencyAdvice,
                        fontSize = 13.sp,
                        color = OnSurfaceVariant
                    )
                    HorizontalDivider()
                    Text(
                        text = "1. Yaklaşım (Yalnızca Görüntü): ${triageResult.imageOnlyPriority}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryNavy
                    )
                    Text(
                        text = "2. Yaklaşım (Görüntü + Belirti): ${triageResult.combinedPriority}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SecondaryAzure
                    )
                    if (triageResult.rationale.isNotBlank()) {
                        HorizontalDivider()
                        Text(
                            text = "Değerlendirme Gerekçesi: ${triageResult.rationale}",
                            fontSize = 12.sp,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }

            // MHRS / Neyim Var? Prototip Akış Kartı
            Surface(
                color = SurfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "MHRS / Neyim Var? Yönlendirme Prototipi",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy
                    )
                    Text(
                        text = "Bu prototip sürümde resmî MHRS veya Neyim Var? sistemleriyle otomatik randevu oluşturulmaz. " +
                            "Kaydınız hekim triyaj havuzuna iletilmiştir; dilerseniz MHRS üzerinden ${triageResult.recommendedDepartment} randevusu alabilirsiniz.",
                        fontSize = 12.sp,
                        color = OnSurfaceVariant
                    )
                }
            }

            // Tıbbi Uyarı
            Surface(
                color = ErrorContainerBg.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Not: Dermaİz kesin tıbbi teşhis koymaz ve hekim muayenesinin yerine geçmez. Düşük olasılık sonucu sağlık kuruluşuna başvuruyu engellemez.",
                    fontSize = 12.sp,
                    color = OnErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Button(
                onClick = onDone,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Ana Sayfaya Dön", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
