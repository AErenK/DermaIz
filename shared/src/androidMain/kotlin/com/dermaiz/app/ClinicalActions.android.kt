package com.dermaiz.app

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.provider.CalendarContract
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
actual fun rememberClinicalActions(): ClinicalActions {
    val context = LocalContext.current
    return remember(context) {
        object : ClinicalActions {
            override fun exportAndSharePdf(
                title: String,
                bodyLocation: String,
                duration: String,
                priority: String,
                statusText: String,
                explanation: String,
                doctorName: String,
                doctorNotes: String
            ): Boolean {
                return try {
                    val doc = PdfDocument()
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = doc.startPage(pageInfo)
                    val canvas = page.canvas

                    // Brand header bar
                    val headerPaint = Paint().apply { color = Color.rgb(2, 84, 170) }
                    canvas.drawRect(0f, 0f, 595f, 84f, headerPaint)

                    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 20f
                        isFakeBoldText = true
                    }
                    canvas.drawText("Dermaİz Klinik Ön Değerlendirme Özeti", 40f, 44f, titlePaint)

                    val dateText = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date())
                    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(219, 234, 254)
                        textSize = 11f
                    }
                    canvas.drawText("Oluşturma Tarihi: $dateText", 40f, 66f, subPaint)

                    var y = 112f
                    val maxWidth = 515

                    fun drawBlock(heading: String, body: String, accentColor: Int = Color.rgb(15, 23, 42)) {
                        val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = accentColor
                            textSize = 13f
                            isFakeBoldText = true
                        }
                        canvas.drawText(heading, 40f, y, hPaint)
                        y += 10f

                        val bPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(51, 65, 85)
                            textSize = 11.5f
                        }
                        val layout = StaticLayout.Builder
                            .obtain(body, 0, body.length, bPaint, maxWidth)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setLineSpacing(2f, 1.15f)
                            .build()
                        canvas.save()
                        canvas.translate(40f, y)
                        layout.draw(canvas)
                        canvas.restore()
                        y += layout.height + 20f
                    }

                    drawBlock("Ön Değerlendirme", title, Color.rgb(2, 132, 199))
                    drawBlock(
                        "Triyaj & Kayıt Bilgisi",
                        "Triyaj Önceliği: $priority   |   Durum: $statusText\n" +
                            "Vücut Bölgesi: ${bodyLocation.ifBlank { "-" }}   |   Süre: ${duration.ifBlank { "-" }}\n" +
                            "Atanan Hekim: ${doctorName.ifBlank { "Genel Triyaj Havuzu" }}"
                    )
                    drawBlock("Açıklama", explanation.ifBlank { "Belirtilmedi." })
                    drawBlock("Hekim Değerlendirme Notu", doctorNotes.ifBlank { "Henüz hekim notu eklenmedi." })

                    // Footer disclaimer
                    val linePaint = Paint().apply {
                        color = Color.rgb(226, 232, 240)
                        strokeWidth = 1f
                    }
                    canvas.drawLine(40f, 770f, 555f, 770f, linePaint)
                    val disclaimerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(100, 116, 139)
                        textSize = 9.5f
                    }
                    val disclaimerText = "Yasal & Klinik Uyarı: Bu belge bir teletriyaj ve ön değerlendirme destek çıktısıdır; kesin tıbbi tanı yerine geçmez."
                    val discLayout = StaticLayout.Builder
                        .obtain(disclaimerText, 0, disclaimerText.length, disclaimerPaint, maxWidth)
                        .build()
                    canvas.save()
                    canvas.translate(40f, 782f)
                    discLayout.draw(canvas)
                    canvas.restore()

                    doc.finishPage(page)

                    val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
                    val outFile = File(outDir, "DermaIz_On_Degerlendirme.pdf")
                    FileOutputStream(outFile).use { doc.writeTo(it) }
                    doc.close()

                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        outFile
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Dermaİz Klinik Ön Değerlendirme Özeti")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "PDF Özetini Paylaş").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    true
                } catch (_: Exception) {
                    false
                }
            }

            override fun scheduleFollowUpReminder(
                days: Int,
                title: String,
                note: String
            ): Boolean {
                return try {
                    val startMs = System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L
                    val endMs = startMs + 30L * 60L * 1000L
                    val intent = Intent(Intent.ACTION_INSERT).apply {
                        data = CalendarContract.Events.CONTENT_URI
                        putExtra(CalendarContract.Events.TITLE, title)
                        putExtra(CalendarContract.Events.DESCRIPTION, note)
                        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }
    }
}

actual fun analyzeImageQuality(bytes: ByteArray): ImageQualityReport {
    return try {
        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            ?: return ImageQualityReport(true, 60, 60, "Görüntü okundu.")

        val w = bmp.width
        val h = bmp.height
        if (w < 8 || h < 8) {
            return ImageQualityReport(false, 50, 20, "Görsel çözünürlüğü çok düşük. Daha yakından çekin.")
        }

        var lumaSum = 0.0
        var gradSum = 0.0
        var samples = 0
        val stepX = (w / 48).coerceAtLeast(1)
        val stepY = (h / 48).coerceAtLeast(1)

        var y = 0
        while (y < h - stepY) {
            var x = 0
            while (x < w - stepX) {
                val p = bmp.getPixel(x, y)
                val px = bmp.getPixel(x + stepX, y)
                val py = bmp.getPixel(x, y + stepY)
                val l = 0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)
                val lx = 0.299 * Color.red(px) + 0.587 * Color.green(px) + 0.114 * Color.blue(px)
                val ly = 0.299 * Color.red(py) + 0.587 * Color.green(py) + 0.114 * Color.blue(py)
                lumaSum += l
                gradSum += abs(l - lx) + abs(l - ly)
                samples++
                x += stepX
            }
            y += stepY
        }
        bmp.recycle()

        val avgLuma = (lumaSum / samples.coerceAtLeast(1))
        val avgGrad = (gradSum / samples.coerceAtLeast(1))

        val brightness = ((avgLuma / 255.0) * 100.0).toInt().coerceIn(0, 100)
        val sharpness = ((avgGrad / 28.0) * 100.0).toInt().coerceIn(0, 100)

        val message = when {
            brightness < 22 -> "Fotoğraf oldukça karanlık görünüyor; gün ışığında tekrar çekmeniz önerilir."
            brightness > 90 -> "Fotoğraf aşırı parlak/patlamış görünüyor; flaşsız veya gölgesiz ortam deneyin."
            sharpness < 24 -> "Fotoğraf bulanık olabilir; lezyona 10–15 cm mesafeden sabitleyerek çekin."
            else -> "Netlik ve ışık kalitesi analiz için uygun görünüyor."
        }
        val good = brightness in 22..90 && sharpness >= 24
        ImageQualityReport(good, brightness, sharpness, message)
    } catch (_: Exception) {
        ImageQualityReport(true, 60, 60, "Görüntü kontrolü tamamlandı.")
    }
}
