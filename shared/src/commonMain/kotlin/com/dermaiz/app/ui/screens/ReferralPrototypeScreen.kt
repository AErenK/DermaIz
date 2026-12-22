package com.dermaiz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.domain.TriageResult
import com.dermaiz.app.rememberClinicalActions

@Composable
fun ReferralPrototypeScreen(
    triageResult: TriageResult,
    onDone: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val clinicalActions = rememberClinicalActions()
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val priorityColor = when (triageResult.combinedPriority) {
        "Yüksek" -> ErrorColor
        "Orta" -> WarningColor
        else -> SuccessColor
    }
    val plainInfo = patientFriendlyClassInfo(triageResult.aiPrediction)

    DermaHeroSheetScaffold(
        title = "Ön Değerlendirme Sonucunuz",
        subtitle = "Önerilen öncelik: ${triageResult.combinedPriority} • ${triageResult.recommendedDepartment}",
        badgeText = "Triyaj Tamamlandı",
        onBack = onDone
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Önerilen Triyaj Önceliği",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceVariant
                    )
                    DermaPriorityPill(priority = triageResult.combinedPriority)
                }
                Text(
                    text = "Önerilen Bölüm: ${triageResult.recommendedDepartment}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = priorityColor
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

        // Hızlı Aksiyonlar: PDF Özet & 14 Günlük Takip Hatırlatıcısı
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val ok = clinicalActions.exportAndSharePdf(
                        title = plainInfo.title,
                        bodyLocation = triageResult.recommendedDepartment,
                        duration = "Güncel Başvuru",
                        priority = triageResult.combinedPriority,
                        statusText = "Ön Değerlendirme Tamamlandı",
                        explanation = "${plainInfo.plainExplanation}\n\n${plainInfo.whatToWatchFor}",
                        doctorName = "Seçilen Hekim / Triyaj Havuzu",
                        doctorNotes = triageResult.rationale
                    )
                    feedbackMessage = if (ok) {
                        "PDF ön değerlendirme özeti paylaşıma hazırlandı."
                    } else {
                        "PDF dışa aktarma bu cihazda desteklenmiyor."
                    }
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SecondaryAzure),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("PDF Özet Paylaş", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
            }

            OutlinedButton(
                onClick = {
                    val ok = clinicalActions.scheduleFollowUpReminder(
                        days = 14,
                        title = "Dermaİz 14 Günlük Kontrol",
                        note = "Önceki ön değerlendirme: ${plainInfo.title}. Lezyondaki boyut, renk veya şekil değişimini kontrol edin."
                    )
                    feedbackMessage = if (ok) {
                        "14 gün sonrası için takvim hatırlatıcısı açıldı."
                    } else {
                        "Takvim uygulaması açılamadı."
                    }
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = GlassSurfaceColor,
                    contentColor = PrimaryNavy
                ),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("14 Gün Hatırlat", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
            }
        }

        if (feedbackMessage != null) {
            Text(
                text = feedbackMessage!!,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = SecondaryAzure
            )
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
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SecondaryAzure),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("MHRS Randevu Portalına Git", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
                }
            }
        }

        // Tıbbi Uyarı
        Surface(
            color = ErrorContainerBg.copy(alpha = 0.72f),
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

        DermaGradientPillButton(
            text = "Ana Sayfaya Dön",
            onClick = onDone
        )
    }
}
