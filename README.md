# Dermaİz — Cilt Lezyonu Ön Değerlendirme ve Klinik Teletriyaj Prototipi

**Dermaİz**, dermatolojik lezyon görüntülerinin yapay zekâ destekli ön analizini klinik anamnez ve risk faktörleriyle birleştirerek hasta–hekim arası ön triyaj sürecini destekleyen **Kotlin Multiplatform (Android & iOS)** tabanlı bir mobil teletriyaj prototipidir.

> **Akademik ve Klinik Bilgilendirme:** Dermaİz kesin tıbbi tanı koymaz. Sistem, yalnızca ön değerlendirme ve hekim randevu önceliklendirme desteği sunmak amacıyla geliştirilmiştir; kesin tanı dermatoloji uzmanı muayenesi ile konur.

## Temel Özellikler

- **Çift Platformlu Özgün Arayüz:**
  - **Android (`composeApp`):** Compose Multiplatform & Material 3 tabanlı Liquid Glass arayüz, tam Aydınlık / Karanlık Mod desteği.
  - **iOS (`iosApp`):** `IosDermaBridge` üzerinden ortak Kotlin iş mantığına bağlanan **Native SwiftUI** arayüz (`TabView`, `NavigationStack`, `.ultraThinMaterial` cam kartlar, SF Symbols, `PhotosPicker`, kamera entegrasyonu ve tam Aydınlık / Karanlık Mod desteği).
- **Hibrit Triyaj Motoru (`TriageEngine`):**
  - **1. Yaklaşım (Yalnızca Görüntü):** Derin öğrenme modelinin tahmin sınıfı ve güven skoruna göre ön önceliklendirme.
  - **2. Yaklaşım (Görüntü + Klinik Anamnez):** Vücut bölgesi, şikâyet süresi, kanama/sızıntı, kaşıntı/ağrı, ailede cilt kanseri öyküsü ve zaman içi değişim bilgileriyle birleştirilmiş kapsamlı triyaj puanlaması.
- **Açıklanabilir Yapay Zekâ (Grad-CAM) ve Görüntü Kalite Kontrolü:**
  - Modelin odaklandığı lezyon bölgelerini hekim panelinde ısı haritası (Grad-CAM) olarak görselleştirme ve yakınlaştırma.
  - Bulanık veya yetersiz aydınlatmalı görselleri ön elemeden geçiren OpenCV tabanlı kalite filtresi.
- **Rol Bazlı Kimlik Doğrulama ve Veri İzolasyonu:**
  - E-posta/şifre ve **Google OAuth** ile giriş, ilk girişte rol ve şehir tamamlama (`CompleteProfile`).
  - Şehir öncelikli hastane ve hekim seçimi; her hekimin yalnızca kendisine atanan vakaları görebildiği satır düzeyi güvenlik (Supabase RLS).
- **Hasta Dostu Sonuç Ekranı & Hekim Triyaj Paneli:**
  - Hastalar için yalın Türkçe açıklamalar, ABCDE rehberi ve **MHRS** yönlendirmesi.
  - Hekimler için akıllı öncelik sıralaması, zaman içi lezyon kıyaslama, klinik özet istatistikleri ve hekim kararı/notu kaydetme.
- **Web Arayüzü (`web/`):**
  - Proje tanıtım ve web istemci arayüzü (`index.html`, `styles.css`, `app.js`, `vercel.json`).

## Teknoloji Yığını

| Katman | Teknoloji |
| :--- | :--- |
| **Ortak Çekirdek (`shared`)** | Kotlin Multiplatform, Ktor Client, Kotlinx Serialization, Coroutines |
| **Android Arayüzü (`composeApp`)** | Jetpack Compose Multiplatform, Material 3 |
| **iOS Arayüzü (`iosApp`)** | Native SwiftUI, PhotosUI, UIKit Kamera Köprüsü |
| **Web (`web`)** | HTML, CSS, JavaScript (Vercel yapılandırması) |
| **Backend & Veritabanı** | Supabase (`Auth`, `Postgrest`, `Storage` + RLS Politikaları) |
| **Yapay Zekâ Servisi** | FastAPI, PyTorch (`ConvNeXt-Tiny`, 19 sınıf Hibrit v5 — `dermaiz-ai-backend`), OpenCV, Grad-CAM |
| **Testler** | Kotlin CommonTest (`TriageEngineTest`), Maestro E2E (`android` & `ios`) |

## Model Performans Özeti

| Model | Veri Seti | Test Doğruluğu | Macro F1 | Melanom (`mel`) F1 |
| :--- | :--- | :---: | :---: | :---: |
| Baseline (`EfficientNet-B0`) | HAM10000 (`n=1494`) | %80.46 | 0.6970 | 0.5196 |
| Hibrit v1 (`EfficientNet-B0`) | HAM10000 + PAD-UFES-20 (`n=1859`) | %79.72 | 0.7128 | 0.5519 |
| Hibrit v2 (`EfficientNet-B2`, 7 Sınıf) | HAM10000 + PAD-UFES-20 (`n=1859`) | %81.76 | 0.7219 | **0.6266** |
| Hibrit v3 (`EfficientNet-B2`, 13 Sınıf) | HAM10000 + PAD-UFES-20 + Skin22 (`n=3328`) | %81.85 | 0.7936 | 0.6161 |
| **Hibrit v5 (`ConvNeXt-Tiny`, 19 Sınıf)** | HAM10000 + PAD-UFES-20 + Skin22 (`n=3328`) | **%83.68** | 0.7868 | 0.6145 |

- **Temperature Scaling (`T=1.5`) Kalibrasyonu:** HAM10000 test setinde ECE değeri `0.0857` → `0.0285` seviyesine düşürülmüştür.
- **Triyaj Kıyaslaması (`25` Senaryo):** Yaklaşım 1 (`%36.0`, `16` düşük öncelik hatası) vs. Yaklaşım 2 (`%96.0`, `0` düşük öncelik hatası) — McNemar $\chi^2 = 11.53$, $p = 0.000275$.

## Proje Yapısı

```text
DermaIz/
├── .github/workflows/           # GitHub Actions CI (birim testleri)
├── shared/
│   └── src/
│       ├── commonMain/kotlin/com/dermaiz/app/
│       │   ├── domain/          # TriageEngine (1. ve 2. yaklaşım karar kuralları)
│       │   ├── model/           # LesionRecord, DoctorProfile veri modelleri
│       │   ├── network/         # Supabase istemcisi, LesionRepository, AnalysisApiClient
│       │   └── ui/screens/      # Ortak Compose ekranları ve DermaTheme
│       ├── commonTest/kotlin/com/dermaiz/app/
│       │   └── domain/          # TriageEngineTest birim testleri
│       ├── androidMain/         # Android kamera başlatıcı ve platform kodları
│       └── iosMain/             # IosDermaBridge, deep link ve iOS kamera köprüsü
├── composeApp/                  # Android uygulama giriş noktası
├── web/                         # Web arayüzü ve Vercel yapılandırması
└── maestro/
    ├── android/                 # Android E2E test akışları
    ├── ios/                     # iOS E2E test akışları
    ├── scripts/                 # Test hesabı kurulum ve toplu çalıştırma betikleri
    └── README.md
```

## Kurulum ve Çalıştırma

### 1. Android
Android Studio üzerinden `composeApp` konfigürasyonunu seçerek çalıştırabilir veya terminalden derleyebilirsiniz:
```bash
./gradlew :composeApp:assembleDebug
```

### 2. iOS (Xcode)
`iosApp/iosApp.xcodeproj` projesini Xcode'da açıp hedef cihazı seçerek derleyip çalıştırabilirsiniz (derleme aşamasında `Compile Kotlin Framework` betiği `:shared` modülünü otomatik olarak bağlar).

### 3. Yapay Zekâ Servisi (FastAPI + ngrok)
Backend dizininde (`dermaiz-ai-backend`) FastAPI sunucusunu başlatın:
```bash
uvicorn main:app --host 0.0.0.0 --port 8000
```
Mobil cihazların farklı ağlardan da erişebilmesi için tüneli açın ve `AnalysisApiClient.kt` içindeki `baseUrl` alanını kendi tünel/sunucu adresinizle eşleştirin:
```bash
ngrok http --url=<sabit-domaininiz> 8000
```

## Testler

### Birim Testleri (`TriageEngineTest`)
```bash
./gradlew :shared:testAndroidHostTest
```

### Maestro E2E Testleri
```bash
# Tüm test hesaplarını hazırla ve Android + iOS akışlarını çalıştır
bash maestro/scripts/run_all.sh

# Tek bir akış çalıştır
maestro --platform android test maestro/android/login_flow.yaml
maestro --platform ios test maestro/ios/login_flow.yaml
```
