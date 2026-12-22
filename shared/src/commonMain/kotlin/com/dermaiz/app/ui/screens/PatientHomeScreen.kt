package com.dermaiz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.AnalysisApiClient
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import com.dermaiz.app.toImageBitmap
import dermaiz.shared.generated.resources.Res
import dermaiz.shared.generated.resources.dermaiz_logo
import org.jetbrains.compose.resources.painterResource
import io.github.jan.supabase.auth.auth
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

private val patientImageHttpClient by lazy { HttpClient() }

@Composable
private fun PatientThumbnail(url: String, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(url) {
        bitmap = try {
            val bytes: ByteArray = patientImageHttpClient.get(url).body()
            bytes.toImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = "Lezyon önizleme",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CameraScanIcon(tint = OutlineColor, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun LiquidGlassPatientBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = GlassPillColor,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, GlassBorderBrush),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassNavTabItem(
                    label = "Ana Sayfa",
                    selected = selectedTab == 0,
                    onClick = { onSelectTab(0) },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    NavHomeIcon(tint = tint, modifier = Modifier.size(20.dp))
                }
                GlassNavTabItem(
                    label = "Hekimler",
                    selected = selectedTab == 1,
                    onClick = { onSelectTab(1) },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    NavHospitalIcon(tint = tint, modifier = Modifier.size(20.dp))
                }
                GlassNavTabItem(
                    label = "Analizlerim",
                    selected = selectedTab == 2,
                    onClick = { onSelectTab(2) },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    NavListIcon(tint = tint, modifier = Modifier.size(20.dp))
                }
                GlassNavTabItem(
                    label = "Profil",
                    selected = selectedTab == 3,
                    onClick = { onSelectTab(3) },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    UserBadgeIcon(tint = tint, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun GlassNavTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit
) {
    val tint = if (selected) SecondaryAzure else OnSurfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) SurfaceContainerHigh.copy(alpha = 0.85f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        icon(tint)
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientHomeScreen(
    onNavigateToAnalysis: (DoctorProfile?) -> Unit,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) }
    var historyFilter by remember { mutableStateOf("Tümü") }

    var records by remember { mutableStateOf<List<LesionRecord>>(emptyList()) }
    var doctors by remember { mutableStateOf<List<DoctorProfile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val currentUser = Supabase.client.auth.currentUserOrNull()
    val userEmail = currentUser?.email ?: "Hasta Hesabı"
    val patientFullName = remember {
        try {
            currentUser?.userMetadata?.get("full_name")?.jsonPrimitive?.content.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
    val patientAge = remember {
        try {
            currentUser?.userMetadata?.get("age")?.jsonPrimitive?.content.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
    val patientGender = remember {
        try {
            currentUser?.userMetadata?.get("gender")?.jsonPrimitive?.content.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
    var patientCity by remember {
        mutableStateOf(
            try {
                currentUser?.userMetadata?.get("city")?.jsonPrimitive?.content.orEmpty().ifBlank { "Burdur" }
            } catch (_: Exception) {
                "Burdur"
            }
        )
    }
    var cityFilter by remember(patientCity) { mutableStateOf(patientCity) }
    var doctorSearch by remember { mutableStateOf("") }
    var citySaveMessage by remember { mutableStateOf<String?>(null) }
    var isSavingCity by remember { mutableStateOf(false) }

    suspend fun loadData() {
        isLoading = true
        loadError = null
        try {
            val userId = currentUser?.id
            if (userId != null) {
                records = LesionRepository.getPatientRecords(userId)
            }
            val allDocs = LesionRepository.getDoctors()
            doctors = allDocs.sortedByDescending { it.city.equals(patientCity, ignoreCase = true) }
        } catch (e: Exception) {
            loadError = "Veriler yüklenemedi: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    val pendingCount = records.count { it.status != "reviewed" }
    val reviewedCount = records.count { it.status == "reviewed" }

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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(Res.drawable.dermaiz_logo),
                                    contentDescription = "Dermaİz logosu",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Text(
                                    text = when (selectedTab) {
                                        0 -> "Dermaİz"
                                        1 -> "Hastane & Hekimler"
                                        2 -> "Analiz Geçmişim"
                                        else -> "Profil & Konum"
                                    },
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy
                                )
                            }
                            if (selectedTab != 3) {
                                TextButton(
                                    onClick = { scope.launch { loadData() } },
                                    enabled = !isLoading
                                ) {
                                    Text("Yenile", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
                                }
                            }
                        }
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f), thickness = 1.dp)
                    }
                }
            },
            bottomBar = {
                LiquidGlassPatientBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (selectedTab) {
                    // TAB 0: ANA SAYFA
                    0 -> {
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(24.dp),
                            shadowElevation = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0254AA), Color(0xFF0284C7), Color(0xFF0EA5E9))
                                        )
                                    )
                                    .padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "KLİNİK ÖN DEĞERLENDİRME • $patientCity",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = SurfaceContainerHigh
                                )
                                Text(
                                    text = if (patientFullName.isNotBlank()) "Hoş Geldiniz, $patientFullName" else "Cilt Lezyonu Takip & Triyaj",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Bulunduğunuz şehirdeki dermatoloji hekimleri öncelikli olarak listelenir.",
                                    fontSize = 12.sp,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatCard("Toplam", records.size.toString(), PrimaryNavy, Modifier.weight(1f))
                            SummaryStatCard("Bekleyen", pendingCount.toString(), SecondaryAzure, Modifier.weight(1f))
                            SummaryStatCard("İncelenen", reviewedCount.toString(), SuccessColor, Modifier.weight(1f))
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CameraScanIcon(tint = SecondaryAzure, modifier = Modifier.size(28.dp))
                                }

                                Text(
                                    text = "Yeni Cilt Analizi Başlat",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy
                                )

                                Text(
                                    text = "Şüpheli lezyonun net bir fotoğrafını çekip seçeceğiniz dermatoloji hekimine iletin.",
                                    fontSize = 13.sp,
                                    color = OnSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                DermaGradientPillButton(
                                    text = "Fotoğraf Yükle ve Başla",
                                    onClick = { onNavigateToAnalysis(null) }
                                )
                            }
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "ABCDE Cilt Kontrol Rehberi",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy
                                )
                                Text("A (Asimetri): Ben iki yarıya bölündüğünde simetrik olmaması", fontSize = 12.sp, color = OnSurfaceVariant)
                                Text("B (Sınır): Girintili çıkıntılı veya belirsiz kenar yapısı", fontSize = 12.sp, color = OnSurfaceVariant)
                                Text("C (Renk): Birden fazla renk tonu (siyah, kahverengi, kırmızı)", fontSize = 12.sp, color = OnSurfaceVariant)
                                Text("D (Çap): 6 mm'den büyük veya hızlı büyüyen lezyonlar", fontSize = 12.sp, color = OnSurfaceVariant)
                                Text("E (Değişim): Zaman içinde şekil, renk veya kanama gelişimi", fontSize = 12.sp, color = OnSurfaceVariant)
                            }
                        }

                        if (records.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Son Kaydınız", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                TextButton(onClick = { selectedTab = 2 }) {
                                    Text("Tümünü Gör →", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
                                }
                            }
                            PatientRecordCard(records.first(), records)
                        }
                    }

                    // TAB 1: HASTANE & HEKİMLER (ŞEHİR ÖNCELİKLİ)
                    1 -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Şehrinize Göre Hekim & Hastane Bul",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy
                                )
                                Text(
                                    text = "Kayıtlı şehriniz ($patientCity) öncelikli olarak seçilidir; diğer şehirleri de filtreleyebilirsiniz.",
                                    fontSize = 12.sp,
                                    color = OnSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = doctorSearch,
                                    onValueChange = { doctorSearch = it },
                                    placeholder = { Text("Hekim adı veya hastane ara...", color = OutlineColor, fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = SurfaceBg,
                                        unfocusedContainerColor = SurfaceBg,
                                        focusedBorderColor = SecondaryAzure,
                                        unfocusedBorderColor = BorderSubtle
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                val availableCities = remember(doctors, patientCity) {
                                    buildList {
                                        add(patientCity)
                                        add("Tümü")
                                        doctors.map { it.city }.distinct().forEach { c ->
                                            if (c.isNotBlank() && !contains(c)) add(c)
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    availableCities.forEach { cityOpt ->
                                        val selected = cityFilter == cityOpt
                                        FilterChip(
                                            selected = selected,
                                            onClick = { cityFilter = cityOpt },
                                            label = { Text(cityOpt, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ButtonNavy,
                                                selectedLabelColor = Color.White,
                                                containerColor = SurfaceBg,
                                                labelColor = PrimaryNavy
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = BorderSubtle,
                                                selectedBorderColor = PrimaryNavy
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        val q = doctorSearch.trim().lowercase()
                        val filteredDoctors = doctors.filter { doc ->
                            val matchesCity = cityFilter == "Tümü" || doc.city.equals(cityFilter, ignoreCase = true)
                            val matchesSearch = q.isEmpty() ||
                                doc.fullName.lowercase().contains(q) ||
                                doc.hospitalName.lowercase().contains(q) ||
                                doc.city.lowercase().contains(q)
                            matchesCity && matchesSearch
                        }

                        if (filteredDoctors.isEmpty()) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Bu şehirde henüz kayıtlı hekim yok",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryNavy
                                    )
                                    Text(
                                        text = "'Tümü' filtresini seçebilir veya Genel Triyaj Havuzu üzerinden analiz başlatabilirsiniz.",
                                        fontSize = 12.sp,
                                        color = OnSurfaceVariant
                                    )
                                    Button(
                                        onClick = { onNavigateToAnalysis(null) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryAzure),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Genel Havuz ile Analiz Başlat", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        } else {
                            filteredDoctors.forEach { doc ->
                                val isLocal = doc.city.equals(patientCity, ignoreCase = true)
                                GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = doc.fullName,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryNavy,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isLocal) {
                                                Surface(color = SuccessBg, shape = RoundedCornerShape(6.dp)) {
                                                    Text(
                                                        text = "Şehrinizde",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SuccessColor,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${doc.hospitalName} • ${doc.city}",
                                            fontSize = 13.sp,
                                            color = OnSurfaceVariant
                                        )
                                        Text(
                                            text = "Uzmanlık: ${doc.specialty}",
                                            fontSize = 12.sp,
                                            color = SecondaryAzure,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Button(
                                            onClick = { onNavigateToAnalysis(doc) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = ButtonNavy),
                                            modifier = Modifier.fillMaxWidth().height(42.dp)
                                        ) {
                                            Text("Bu Hekime Analiz Gönder", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: ANALİZLERİM
                    2 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Tümü", "Bekleyen", "İncelenen").forEach { filter ->
                                val selected = historyFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { historyFilter = filter },
                                    label = { Text(filter, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ButtonNavy,
                                        selectedLabelColor = Color.White,
                                        containerColor = GlassSurfaceColor,
                                        labelColor = PrimaryNavy
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BorderSubtle,
                                        selectedBorderColor = PrimaryNavy
                                    )
                                )
                            }
                        }

                        val filteredRecords = when (historyFilter) {
                            "Bekleyen" -> records.filter { it.status != "reviewed" }
                            "İncelenen" -> records.filter { it.status == "reviewed" }
                            else -> records
                        }

                        when {
                            isLoading -> {
                                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = SecondaryAzure)
                                }
                            }
                            loadError != null -> {
                                Surface(
                                    color = ErrorContainerBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = loadError!!, color = OnErrorContainer, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                                }
                            }
                            filteredRecords.isEmpty() -> {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FolderHistoryIcon(tint = OutlineColor, modifier = Modifier.size(36.dp))
                                        Text("Kayıt bulunamadı", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                        Text(
                                            "Ana sayfadan yeni bir cilt analizi başlatabilirsiniz.",
                                            fontSize = 12.sp,
                                            color = OnSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            else -> {
                                filteredRecords.forEach { record ->
                                    PatientRecordCard(record, records)
                                }
                            }
                        }
                    }

                    // TAB 3: PROFİL & KONUM AYARI
                    3 -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    UserBadgeIcon(tint = SecondaryAzure, modifier = Modifier.size(26.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = patientFullName.ifBlank { userEmail },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryNavy
                                    )
                                    Text(text = userEmail, fontSize = 12.sp, color = OnSurfaceVariant)
                                    val demo = buildList {
                                        add(patientCity)
                                        if (patientAge.isNotBlank()) add("$patientAge yaş")
                                        if (patientGender.isNotBlank()) add(patientGender)
                                    }.joinToString(" • ")
                                    Text(text = demo, fontSize = 11.sp, color = SecondaryAzure, fontWeight = FontWeight.Medium)
                                }
                            }
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Şehir / Konum Tercihi", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                Text(
                                    "Seçtiğiniz şehirdeki hastaneler ve dermatoloji hekimleri öncelikli olarak gösterilir.",
                                    fontSize = 12.sp,
                                    color = OnSurfaceVariant
                                )
                                CityPickerField(
                                    selectedCity = patientCity,
                                    onCitySelected = {
                                        patientCity = it
                                        cityFilter = it
                                        citySaveMessage = null
                                    },
                                    label = "Bulunduğunuz Şehir"
                                )
                                if (citySaveMessage != null) {
                                    Text(text = citySaveMessage!!, fontSize = 12.sp, color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isSavingCity = true
                                            citySaveMessage = null
                                            try {
                                                Supabase.client.auth.updateUser {
                                                    data = buildJsonObject {
                                                        put("city", patientCity)
                                                    }
                                                }
                                                doctors = doctors.sortedByDescending { it.city.equals(patientCity, ignoreCase = true) }
                                                citySaveMessage = "Şehir tercihiniz güncellendi ($patientCity)."
                                            } catch (e: Exception) {
                                                citySaveMessage = "Güncellenemedi: ${e.message}"
                                            } finally {
                                                isSavingCity = false
                                            }
                                        }
                                    },
                                    enabled = !isSavingCity,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SecondaryAzure),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Text(
                                        text = if (isSavingCity) "Kaydediliyor..." else "Şehir Bilgisini Kaydet",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Dermatolojik & Sağlık Özgeçmişi
                        var skinType by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("skin_type")?.jsonPrimitive?.content.orEmpty().ifBlank { "Tip III (Orta / Buğday)" } }
                                catch (_: Exception) { "Tip III (Orta / Buğday)" }
                            )
                        }
                        var sunExposure by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("sun_exposure")?.jsonPrimitive?.content.orEmpty().ifBlank { "Orta" } }
                                catch (_: Exception) { "Orta" }
                            )
                        }
                        var usesSunscreen by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("uses_sunscreen")?.jsonPrimitive?.content == "true" }
                                catch (_: Exception) { false }
                            )
                        }
                        var familySkinCancer by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("family_skin_cancer")?.jsonPrimitive?.content == "true" }
                                catch (_: Exception) { false }
                            )
                        }
                        var previousLesionRemoval by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("previous_lesion_removal")?.jsonPrimitive?.content == "true" }
                                catch (_: Exception) { false }
                            )
                        }
                        var bloodType by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("blood_type")?.jsonPrimitive?.content.orEmpty().ifBlank { "Belirtilmedi" } }
                                catch (_: Exception) { "Belirtilmedi" }
                            )
                        }
                        var emergencyContact by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("emergency_contact")?.jsonPrimitive?.content.orEmpty() }
                                catch (_: Exception) { "" }
                            )
                        }
                        var chronicConditions by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("chronic_conditions")?.jsonPrimitive?.content.orEmpty() }
                                catch (_: Exception) { "" }
                            )
                        }
                        var allergiesMeds by remember {
                            mutableStateOf(
                                try { currentUser?.userMetadata?.get("allergies_meds")?.jsonPrimitive?.content.orEmpty() }
                                catch (_: Exception) { "" }
                            )
                        }
                        var healthSaveMsg by remember { mutableStateOf<String?>(null) }
                        var isSavingHealth by remember { mutableStateOf(false) }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Dermatolojik & Sağlık Profili", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                Text("Fitzpatrick Cilt Tipi", fontSize = 12.sp, color = OnSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("Tip I", "Tip II", "Tip III (Orta / Buğday)", "Tip IV", "Tip V", "Tip VI").forEach { st ->
                                        val selected = skinType == st
                                        FilterChip(
                                            selected = selected,
                                            onClick = { skinType = st },
                                            label = { Text(st, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SecondaryAzure,
                                                selectedLabelColor = Color.White,
                                                containerColor = SurfaceBg,
                                                labelColor = PrimaryNavy
                                            )
                                        )
                                    }
                                }
                                Text("Güneş Maruziyeti", fontSize = 12.sp, color = OnSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Düşük", "Orta", "Yüksek").forEach { lvl ->
                                        val selected = sunExposure == lvl
                                        FilterChip(
                                            selected = selected,
                                            onClick = { sunExposure = lvl },
                                            label = { Text(lvl, fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ButtonNavy,
                                                selectedLabelColor = Color.White,
                                                containerColor = SurfaceBg,
                                                labelColor = PrimaryNavy
                                            )
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Düzenli güneş koruyucu kullanımı", fontSize = 13.sp, color = PrimaryNavy)
                                    Switch(checked = usesSunscreen, onCheckedChange = { usesSunscreen = it })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Ailede cilt kanseri öyküsü", fontSize = 13.sp, color = PrimaryNavy)
                                    Switch(checked = familySkinCancer, onCheckedChange = { familySkinCancer = it })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Geçmiş ben / lezyon operasyonu", fontSize = 13.sp, color = PrimaryNavy)
                                    Switch(checked = previousLesionRemoval, onCheckedChange = { previousLesionRemoval = it })
                                }
                                OutlinedTextField(
                                    value = chronicConditions,
                                    onValueChange = { chronicConditions = it },
                                    label = { Text("Bilinen Cilt Rahatsızlığı (ör. Akne, Egzama)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Kan Grubu", fontSize = 12.sp, color = OnSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("Belirtilmedi", "A Rh+", "A Rh-", "B Rh+", "AB Rh+", "0 Rh+", "0 Rh-").forEach { bt ->
                                        val selected = bloodType == bt
                                        FilterChip(
                                            selected = selected,
                                            onClick = { bloodType = bt },
                                            label = { Text(bt, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SecondaryAzure,
                                                selectedLabelColor = Color.White,
                                                containerColor = SurfaceBg,
                                                labelColor = PrimaryNavy
                                            )
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = allergiesMeds,
                                    onValueChange = { allergiesMeds = it },
                                    label = { Text("Alerji / Düzenli İlaçlar") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = emergencyContact,
                                    onValueChange = { emergencyContact = it },
                                    label = { Text("Acil Durum İletişim (Ad / Telefon)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val riskPoints = (when (sunExposure) { "Yüksek" -> 2; "Orta" -> 1; else -> 0 }) +
                                    (if (usesSunscreen) 0 else 1) +
                                    (if (familySkinCancer) 2 else 0) +
                                    (if (previousLesionRemoval) 2 else 0) +
                                    (if (skinType.contains("Tip I")) 1 else 0)
                                val riskLabel = when {
                                    riskPoints >= 5 -> "Yüksek Farkındalık" to ErrorColor
                                    riskPoints >= 3 -> "Orta Farkındalık" to WarningColor
                                    else -> "Düşük Farkındalık" to SuccessColor
                                }
                                Surface(
                                    color = riskLabel.second.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Cilt Risk Farkındalık: ${riskLabel.first}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = riskLabel.second)
                                        Text("$riskPoints / 8", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = riskLabel.second)
                                    }
                                }
                                if (healthSaveMsg != null) {
                                    Text(healthSaveMsg!!, fontSize = 12.sp, color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isSavingHealth = true
                                            healthSaveMsg = null
                                            try {
                                                Supabase.client.auth.updateUser {
                                                    data = buildJsonObject {
                                                        put("skin_type", skinType)
                                                        put("sun_exposure", sunExposure)
                                                        put("uses_sunscreen", usesSunscreen.toString())
                                                        put("family_skin_cancer", familySkinCancer.toString())
                                                        put("previous_lesion_removal", previousLesionRemoval.toString())
                                                        put("blood_type", bloodType)
                                                        put("chronic_conditions", chronicConditions.trim())
                                                        put("allergies_meds", allergiesMeds.trim())
                                                        put("emergency_contact", emergencyContact.trim())
                                                    }
                                                }
                                                healthSaveMsg = "Sağlık profiliniz güncellendi."
                                            } catch (e: Exception) {
                                                healthSaveMsg = "Kaydedilemedi: ${e.message}"
                                            } finally {
                                                isSavingHealth = false
                                            }
                                        }
                                    },
                                    enabled = !isSavingHealth,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ButtonNavy),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Text(if (isSavingHealth) "Kaydediliyor..." else "Sağlık Profilini Kaydet", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                }
                            }
                        }

                        // Görünüm & Detaylı Ayarlar
                        val themeModeState = LocalDermaThemeMode.current
                        var serverStatus by remember { mutableStateOf<String?>(null) }
                        var isCheckingServer by remember { mutableStateOf(false) }
                        var showKvkkDialog by remember { mutableStateOf(false) }

                        if (showKvkkDialog) {
                            Dialog(onDismissRequest = { showKvkkDialog = false }) {
                                GlassCard(cornerRadius = 20.dp) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("KVKK & Akademik Bilgilendirme", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                        Text(
                                            "1. Klinik Sorumluluk: Dermaİz bir ön değerlendirme ve teletriyaj destek prototipidir. Kesin tıbbi tanı koymaz; hekim muayenesi yerine geçmez.",
                                            fontSize = 12.sp,
                                            color = OnSurfaceVariant
                                        )
                                        Text(
                                            "2. Veri Gizliliği: Fotoğraflar ve klinik belirtiler yalnızca seçtiğiniz dermatoloji hekiminin incelemesi için şifreli bağlantı ile iletilir.",
                                            fontSize = 12.sp,
                                            color = OnSurfaceVariant
                                        )
                                        TextButton(onClick = { showKvkkDialog = false }, modifier = Modifier.align(Alignment.End)) {
                                            Text("Anladım", color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Görünüm & Detaylı Ayarlar", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                Text("Tema Modu (Sisteme göre veya manuel)", fontSize = 12.sp, color = OnSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DermaThemeMode.entries.forEach { mode ->
                                        val selected = themeModeState.value == mode
                                        FilterChip(
                                            selected = selected,
                                            onClick = { themeModeState.value = mode },
                                            label = { Text(mode.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SecondaryAzure,
                                                selectedLabelColor = Color.White,
                                                containerColor = SurfaceBg,
                                                labelColor = PrimaryNavy
                                            )
                                        )
                                    }
                                }
                                HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                                Text("Toplam Analiz: ${records.size} • İncelenen: $reviewedCount", fontSize = 12.sp, color = OnSurfaceVariant)
                                Text("AI Altyapısı: ConvNeXt-Tiny (288×288 • Hibrit v5 • 19 Sınıf) • T=1.5 + TTA + Grad-CAM", fontSize = 12.sp, color = OnSurfaceVariant)
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            isCheckingServer = true
                                            serverStatus = null
                                            try {
                                                val resp = patientImageHttpClient.get("${AnalysisApiClient.baseUrl}/docs")
                                                serverStatus = "AI Sunucu bağlantısı başarılı (HTTP ${resp.status.value})."
                                            } catch (e: Exception) {
                                                serverStatus = "Sunucuya erişilemedi: ${e.message}"
                                            } finally {
                                                isCheckingServer = false
                                            }
                                        }
                                    },
                                    enabled = !isCheckingServer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isCheckingServer) "Kontrol Ediliyor..." else "AI Sunucu Bağlantısını Test Et", fontSize = 12.sp, color = SecondaryAzure)
                                }
                                if (serverStatus != null) {
                                    Text(serverStatus!!, fontSize = 12.sp, color = SecondaryAzure)
                                }
                                TextButton(onClick = { showKvkkDialog = true }) {
                                    Text("KVKK & Akademik Bilgilendirme Metni", fontSize = 12.sp, color = SecondaryAzure)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        Supabase.client.auth.signOut()
                                    } catch (_: Exception) {
                                    }
                                    onLogout()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorColor),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("Oturumu Kapat", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }

                        var showDeleteAccountDialog by remember { mutableStateOf(false) }
                        var isDeletingAccount by remember { mutableStateOf(false) }
                        var deleteAccountError by remember { mutableStateOf<String?>(null) }

                        if (deleteAccountError != null) {
                            Text(
                                text = deleteAccountError!!,
                                color = ErrorColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                deleteAccountError = null
                                showDeleteAccountDialog = true
                            },
                            enabled = !isDeletingAccount,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ErrorColor.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = if (isDeletingAccount) "Hesap Siliniyor..." else "Hesabımı ve Tüm Verilerimi Kalıcı Sil",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ErrorColor
                            )
                        }

                        if (showDeleteAccountDialog) {
                            AlertDialog(
                                onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
                                title = { Text("Hesabı Kalıcı Olarak Sil") },
                                text = { Text("Bu işlem geri alınamaz. Supabase üzerindeki hesabınız, lezyon fotoğraflarınız ve analiz kayıtlarınız kalıcı olarak silinecektir.") },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            val uid = currentUser?.id ?: return@TextButton
                                            scope.launch {
                                                isDeletingAccount = true
                                                deleteAccountError = null
                                                try {
                                                    LesionRepository.deleteUserAccountAndData(uid)
                                                    showDeleteAccountDialog = false
                                                    onLogout()
                                                } catch (e: Exception) {
                                                    showDeleteAccountDialog = false
                                                    deleteAccountError = "Hesap silinemedi: ${e.message}"
                                                } finally {
                                                    isDeletingAccount = false
                                                }
                                            }
                                        },
                                        enabled = !isDeletingAccount
                                    ) {
                                        Text("Kalıcı Sil", color = ErrorColor, fontWeight = FontWeight.Bold)
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = { showDeleteAccountDialog = false },
                                        enabled = !isDeletingAccount
                                    ) {
                                        Text("Vazgeç")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(cornerRadius = 14.dp, modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accentColor)
            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = OnSurfaceVariant)
        }
    }
}

@Composable
private fun PatientRecordCard(record: LesionRecord, allRecords: List<LesionRecord> = emptyList()) {
    val isReviewed = record.status == "reviewed"
    val info = patientFriendlyClassInfo(record.aiPrediction)
    val plainTitle = info.title
    var showDetailDialog by remember { mutableStateOf(false) }

    if (showDetailDialog) {
        val followUpId = Regex("""\[TakipRef:([^\]]+)\]""").find(record.changes)?.groupValues?.getOrNull(1)?.trim()
        val previous = if (followUpId != null) allRecords.firstOrNull { it.id == followUpId && it.id != record.id } else null
        Dialog(onDismissRequest = { showDetailDialog = false }) {
            GlassCard(cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Analiz Detayı", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "1. Kayıt" to true,
                            "2. AI Analiz" to (record.aiPrediction != null),
                            "3. Hekim" to isReviewed
                        ).forEach { (stepLabel, done) ->
                            Surface(
                                color = if (done) SuccessBg else SurfaceContainerLow,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (done) "✓ $stepLabel" else stepLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (done) SuccessColor else OnSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                    PatientThumbnail(url = record.imageUrl, modifier = Modifier.fillMaxWidth().height(180.dp))
                    Text(plainTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                    Text(info.plainExplanation, fontSize = 13.sp, color = OnSurfaceVariant)
                    Text(info.whatToWatchFor, fontSize = 12.sp, color = SecondaryAzure)
                    if (previous != null) {
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                        Text("Gelişim Zaman Çizelgesi", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                        var prevBmp by remember(previous.imageUrl) { mutableStateOf<ImageBitmap?>(null) }
                        var currBmp by remember(record.imageUrl) { mutableStateOf<ImageBitmap?>(null) }
                        LaunchedEffect(previous.imageUrl, record.imageUrl) {
                            try { prevBmp = patientImageHttpClient.get(previous.imageUrl).body<ByteArray>().toImageBitmap() } catch (_: Exception) {}
                            try { currBmp = patientImageHttpClient.get(record.imageUrl).body<ByteArray>().toImageBitmap() } catch (_: Exception) {}
                        }
                        BeforeAfterComparisonSlider(
                            beforeBitmap = prevBmp,
                            afterBitmap = currBmp,
                            beforeLabel = "Önceki (${previous.duration})",
                            afterLabel = "Güncel (${record.duration})"
                        )
                    }
                    if (!record.doctorNotes.isNullOrBlank()) {
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                        Text("Hekim Notu: ${record.doctorNotes}", fontSize = 13.sp, color = PrimaryNavy)
                    }
                    TextButton(onClick = { showDetailDialog = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Kapat", color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    GlassCard(cornerRadius = 16.dp, onClick = { showDetailDialog = true }, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PatientThumbnail(
                    url = record.imageUrl,
                    modifier = Modifier.size(60.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = record.bodyLocation?.takeIf { it.isNotBlank() } ?: "Cilt Analizi",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        Surface(
                            color = if (isReviewed) SuccessBg else SurfaceContainerHigh,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isReviewed) "Hekim İnceledi" else "Bekliyor",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isReviewed) SuccessColor else SecondaryAzure,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = plainTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryNavy
                    )
                    Text(
                        text = if (!record.doctorName.isNullOrBlank()) {
                            "${record.doctorName} • ${record.hospitalName.orEmpty()}"
                        } else {
                            "Genel Triyaj Havuzu"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SecondaryAzure
                    )
                    Text(
                        text = "Süre: ${record.duration} • Sistem Önceliği: ${record.systemPriority}",
                        fontSize = 12.sp,
                        color = OnSurfaceVariant
                    )
                }
            }

            if (record.hasBleeding || record.hasItching || record.familyHistory) {
                val flags = buildList {
                    if (record.hasBleeding) add("Kanama/sızıntı")
                    if (record.hasItching) add("Kaşıntı/ağrı")
                    if (record.familyHistory) add("Aile öyküsü")
                }.joinToString(" • ")
                Text(
                    text = flags,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (record.hasBleeding) ErrorColor else WarningColor
                )
            }

            if (record.doctorPriority != null || !record.doctorNotes.isNullOrBlank()) {
                HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f), thickness = 1.dp)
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
