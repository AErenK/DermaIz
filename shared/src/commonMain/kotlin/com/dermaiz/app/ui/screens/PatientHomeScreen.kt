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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import com.dermaiz.app.toImageBitmap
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
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PrimaryNavy),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MedicalCrossIcon(tint = Color.White, modifier = Modifier.size(16.dp))
                                }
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
                            color = PrimaryNavy,
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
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

                                Button(
                                    onClick = { onNavigateToAnalysis(null) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SecondaryAzure),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Fotoğraf Yükle ve Başla", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                }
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
                            PatientRecordCard(records.first())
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
                                                selectedContainerColor = PrimaryNavy,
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
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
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
                                        selectedContainerColor = PrimaryNavy,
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
                                    PatientRecordCard(record)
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

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Hesap Özeti", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                Text("Toplam Gönderilen Analiz: ${records.size}", fontSize = 13.sp, color = OnSurfaceVariant)
                                Text("Hekim Tarafından İncelenen: $reviewedCount", fontSize = 13.sp, color = OnSurfaceVariant)
                                HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                                Text("Tıbbi Uyarı", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                Text(
                                    "Dermaİz bir ön değerlendirme ve teletriyaj destek prototipidir. Kesin tıbbi tanı koymaz; hekim muayenesi yerine geçmez.",
                                    fontSize = 12.sp,
                                    color = OnSurfaceVariant
                                )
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
private fun PatientRecordCard(record: LesionRecord) {
    val isReviewed = record.status == "reviewed"
    val plainTitle = patientFriendlyClassInfo(record.aiPrediction).title
    GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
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
