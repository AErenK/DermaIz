# Dermaİz — Cilt Lezyonu Ön Değerlendirme ve Klinik Teletriyaj Prototipi

**Dermaİz**, dermatolojik lezyon görüntülerinin yapay zekâ destekli ön analizini klinik anamnez ve risk faktörleriyle birleştirerek hasta–hekim arası ön triyaj sürecini destekleyen **Kotlin Multiplatform (Android & iOS)** tabanlı bir mobil teletriyaj prototipidir.

> **Akademik ve Klinik Bilgilendirme:** Dermaİz kesin tıbbi tanı koymaz. Sistem, yalnızca ön değerlendirme ve hekim randevu önceliklendirme desteği sunmak amacıyla geliştirilmiştir; kesin tanı dermatoloji uzmanı muayenesi ile konur.

---

## Temel Özellikler

- **Çift Platformlu Özgün Arayüz:**
  - **Android:** Compose Multiplatform & Material 3 tabanlı Liquid Glass arayüz, tam Aydınlık / Karanlık Mod desteği.
  - **iOS:** `IosDermaBridge` üzerinden ortak Kotlin iş mantığına bağlanan **Native SwiftUI** arayüz (`TabView`, `NavigationStack`, `.ultraThinMaterial` cam kartlar, SF Symbols, `PhotosPicker`, kamera entegrasyonu ve tam Aydınlık / Karanlık Mod desteği).
- **Hibrit Triyaj Motoru (`TriageEngine`):**
  - **1. Yaklaşım (Yalnızca Görüntü):** Derin öğrenme modelinin tahmin sınıfı ve güven skoruna göre ön önceliklendirme.
  - **2. Yaklaşım (Görüntü + Klinik Anamnez):** Vücut bölgesi, şikâyet süresi, kanama/sızıntı, kaşıntı/ağrı, ailede cilt kanseri öyküsü ve zaman içi değişim bilgileriyle birleştirilmiş kapsamlı triyaj puanlaması.
- **Açıklanabilir Yapay Zekâ (Grad-CAM) ve Görüntü Kalite Kontrolü:**
  - Modelin odaklandığı lezyon bölgelerini hekim panelinde ısı haritası (Grad-CAM) olarak görselleştirme ve yakınlaştırma.
  - Bulanık veya yetersiz aydınlatmalı görselleri ön elemeden geçiren kalite filtresi.
- **Rol Bazlı Kimlik Doğrulama ve Veri İzolasyonu:**
  - E-posta/şifre ve **Google OAuth** ile giriş, ilk girişte rol ve şehir tamamlama (`CompleteProfile`).
  - Şehir öncelikli hastane ve hekim seçimi; her hekimin yalnızca kendisine atanan vakaları görebildiği satır düzeyi güvenlik (Supabase RLS).
- **Hasta Dostu Sonuç Ekranı & Hekim Triyaj Paneli:**
  - Hastalar için tıbbi jargondan arındırılmış yalın Türkçe açıklamalar, ABCDE rehberi ve **MHRS** yönlendirmesi.
  - Hekimler için akıllı öncelik sıralaması, zaman içi (önceki vs. güncel fotoğraf) lezyon kıyaslama, klinik özet istatistikleri ve hekim kararı/notu kaydetme.

---

## Teknoloji Yığını

| Katman | Teknoloji |
| :--- | :--- |
| **Ortak Çekirdek (`shared`)** | Kotlin Multiplatform, Ktor Client, Kotlinx Serialization, Coroutines |
| **Android Arayüzü** | Jetpack Compose Multiplatform, Material 3 |
| **iOS Arayüzü (`iosApp`)** | Native SwiftUI, PhotosUI, UIKit Kamera Köprüsü |
| **Backend & Veritabanı** | Supabase (`Auth`, `Postgrest`, `Storage` + RLS Politikaları) |
| **Yapay Zekâ Servisi** | FastAPI, PyTorch (`EfficientNet-B0` — HAM10000, 7 sınıf), OpenCV, Grad-CAM |

### Model Performans Özeti (HAM10000)
- **Mimari:** EfficientNet-B0 (7 sınıf: `mel`, `bcc`, `akiec`, `bkl`, `df`, `nv`, `vasc`)
- **Test Doğruluğu:** `%80.46`
- **Macro Recall:** `0.7421`
- **Weighted F1-Score:** `0.8076`

---

## Proje Yapısı

```text
DermaIz/
├── shared/
│   └── src/
│       ├── commonMain/kotlin/com/dermaiz/app/
│       │   ├── domain/          # TriageEngine (1. ve 2. yaklaşım karar kuralları)
│       │   ├── model/           # LesionRecord, DoctorProfile veri modelleri
│       │   ├── network/         # Supabase istemcisi, LesionRepository, AnalysisApiClient
│       │   └── ui/screens/      # Android / ortak Compose ekranları ve DermaTheme
│       ├── androidMain/         # Android kamera başlatıcı ve platform kodları
│       └── iosMain/             # IosDermaBridge, derin bağlantı (deep link) ve iOS kamera köprüsü
├── iosApp/
│   └── iosApp/                  # Native SwiftUI ekranları (Auth, Patient, Doctor, DesignSystem)
└── androidApp/                  # Android uygulama giriş noktası
```

---

## Kurulum ve Çalıştırma

### 1. Android
Android Studio üzerinden `androidApp` konfigürasyonunu seçerek çalıştırabilir veya terminalden derleyebilirsiniz:
```bash
./gradlew :androidApp:assembleDebug
```

### 2. iOS (Xcode)
`iosApp/iosApp.xcodeproj` projesini Xcode'da açıp hedef cihazı seçerek derleyip çalıştırabilirsiniz (derleme aşamasında `Compile Kotlin Framework` betiği `:shared` modülünü otomatik olarak bağlar).

### 3. Yapay Zekâ Servisi (FastAPI + ngrok)
Backend dizininde FastAPI sunucusunu başlatın:
```bash
uvicorn main:app --host 0.0.0.0 --port 8000
```
Mobil cihazların farklı ağlardan da erişebilmesi için tüneli açın ve `AnalysisApiClient.kt` içindeki `baseUrl` alanını kendi tünel/sunucu adresinizle eşleştirin:
```bash
ngrok http --url=<sabit-domaininiz> 8000
```
