package com.dermaiz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.domain.TriageResult

@Composable
fun ReferralPrototypeScreen(
    triageResult: TriageResult,
    onDone: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val priorityColor = when (triageResult.combinedPriority) {
        "Yüksek" -> ErrorColor
        "Orta" -> WarningColor
        else -> SuccessColor
    }
    val plainInfo = patientFriendlyClassInfo(triageResult.aiPrediction)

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
                                .padding(horizontal = 20.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ön Değerlendirme Sonucunuz",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryNavy
                            )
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Halk Diliyle Açıklayıcı Kart
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "GÖRÜNTÜNÜZ NE ANLAMA GELİYOR?",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = SecondaryAzure
                        )
                        Text(
                            text = plainInfo.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        Text(
                            text = plainInfo.plainExplanation,
                            fontSize = 13.sp,
                            color = PrimaryNavy
                        )
                        Surface(
                            color = SurfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ne yapmalısınız? ${plainInfo.whatToWatchFor}",
                                fontSize = 12.sp,
                                color = OnSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Triyaj Önceliği ve Yaklaşım Karşılaştırması
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Önerilen Triyaj Önceliği: ${triageResult.combinedPriority}",
                            fontSize = 17.sp,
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

                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))

                        Text(
                            text = "Triyaj Yaklaşımı Karşılaştırması",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("1. Yaklaşım (Yalnızca Görüntü):", fontSize = 12.sp, color = PrimaryNavy)
                            Text(triageResult.imageOnlyPriority, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("2. Yaklaşım (Görüntü + Belirti):", fontSize = 12.sp, color = SecondaryAzure)
                            Text(triageResult.combinedPriority, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SecondaryAzure)
                        }

                        if (triageResult.rationale.isNotBlank()) {
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                            Text(
                                text = "Değerlendirme Gerekçesi: ${triageResult.rationale}",
                                fontSize = 12.sp,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                }

                // MHRS / Neyim Var? Prototip Akış Kartı
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "MHRS / Neyim Var? Yönlendirme Prototipi",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        Text(
                            text = "Bu prototip sürümde resmî MHRS veya Neyim Var? sistemleriyle otomatik randevu oluşturulmaz. " +
                                "Kaydınız seçtiğiniz hekime / triyaj havuzuna iletilmiştir; dilerseniz MHRS üzerinden ${triageResult.recommendedDepartment} randevusu alabilirsiniz.",
                            fontSize = 12.sp,
                            color = OnSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                try {
                                    uriHandler.openUri("https://www.mhrs.gov.tr")
                                } catch (_: Exception) {
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SecondaryAzure),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("MHRS Randevu Portalına Git", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
                        }
                    }
                }

                // Tıbbi Uyarı
                Surface(
                    color = ErrorContainerBg.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp),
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Ana Sayfaya Dön", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
