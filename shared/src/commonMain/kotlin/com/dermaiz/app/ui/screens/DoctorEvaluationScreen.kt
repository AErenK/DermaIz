package com.dermaiz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import com.dermaiz.app.rememberClinicalActions
import com.dermaiz.app.toImageBitmap
import dermaiz.shared.generated.resources.Res
import dermaiz.shared.generated.resources.dermaiz_logo
import org.jetbrains.compose.resources.painterResource
import io.github.jan.supabase.auth.auth
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive

private val imageHttpClient by lazy { HttpClient() }

private fun priorityWeight(priority: String): Int = when (priority) {
    "Yüksek" -> 0
    "Orta" -> 1
    else -> 2
}

@Composable
private fun RemoteLesionImage(
    url: String?,
    label: String,
    emptyText: String,
    modifier: Modifier = Modifier,
    onImageClick: (ImageBitmap) -> Unit = {}
) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    var isLoading by remember(url) { mutableStateOf(url != null) }
    var hasError by remember(url) { mutableStateOf(false) }

    LaunchedEffect(url) {
        if (url.isNullOrBlank()) {
            bitmap = null
            isLoading = false
            hasError = false
            return@LaunchedEffect
        }
        isLoading = true
        hasError = false
        try {
            val bytes: ByteArray = imageHttpClient.get(url).body()
            val decoded = bytes.toImageBitmap()
            bitmap = decoded
            hasError = decoded == null
        } catch (_: Exception) {
            bitmap = null
            hasError = true
        } finally {
            isLoading = false
        }
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryNavy,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceContainerLow)
                .then(
                    if (bitmap != null) {
                        Modifier.clickable { bitmap?.let(onImageClick) }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                url.isNullOrBlank() -> {
                    Text(
                        text = emptyText,
                        fontSize = 11.sp,
                        color = OnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                isLoading -> {
                    CircularProgressIndicator(
                        color = SecondaryAzure,
                        modifier = Modifier.size(24.dp)
                    )
                }
                hasError || bitmap == null -> {
                    Text(
                        text = "Görsel yüklenemedi",
                        fontSize = 11.sp,
                        color = ErrorColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                else -> {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassDoctorBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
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
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DoctorGlassNavTab("Vakalar", selectedTab == 0, { onSelectTab(0) }, Modifier.weight(1f)) { tint ->
                    NavListIcon(tint = tint, modifier = Modifier.size(20.dp))
                }
                DoctorGlassNavTab("Özet", selectedTab == 1, { onSelectTab(1) }, Modifier.weight(1f)) { tint ->
                    NavChartIcon(tint = tint, modifier = Modifier.size(20.dp))
                }
                DoctorGlassNavTab("Profil", selectedTab == 2, { onSelectTab(2) }, Modifier.weight(1f)) { tint ->
                    UserBadgeIcon(tint = tint, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun DoctorGlassNavTab(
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
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        icon(tint)
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoctorEvaluationScreen(
    onLogout: () -> Unit = {},
    onPrioritySelected: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedTab by remember { mutableStateOf(0) }
    var caseFilter by remember { mutableStateOf("Tümü") }
    var searchQuery by remember { mutableStateOf("") }

    var records by remember { mutableStateOf<List<LesionRecord>>(emptyList()) }
    var selectedRecord by remember { mutableStateOf<LesionRecord?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var selectedPriority by remember { mutableStateOf("Orta") }
    var doctorNotes by remember { mutableStateOf("") }
    var gradcamOpacity by remember { mutableStateOf(0.55f) }
    val clinicalActions = rememberClinicalActions()
    val quickNoteTemplates = listOf(
        "Klinik muayene önerilir",
        "14 gün sonra kontrol fotoğrafı",
        "İyi huylu görünüm, takip yeterli",
        "Dermoskopi / biyopsi önerilir"
    )
    var zoomedImage by remember { mutableStateOf<Pair<String, ImageBitmap>?>(null) }

    val currentUser = Supabase.client.auth.currentUserOrNull()
    val doctorId = currentUser?.id
    val doctorEmail = currentUser?.email ?: "Dermatoloji Hekimi"

    var doctorFullName by remember { mutableStateOf("") }
    var doctorHospital by remember { mutableStateOf("") }
    var doctorCity by remember { mutableStateOf("Burdur") }
    var profileMessage by remember { mutableStateOf<String?>(null) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }

    suspend fun loadRecords() {
        isLoading = true
        statusMessage = null
        try {
            val fetched = LesionRepository.getAllRecordsForDoctor(doctorId).sortedWith(
                compareBy<LesionRecord> { it.status == "reviewed" }
                    .thenBy { priorityWeight(it.doctorPriority ?: it.systemPriority) }
            )
            records = fetched
            if (selectedRecord == null && fetched.isNotEmpty()) {
                val first = fetched.first()
                selectedRecord = first
                selectedPriority = first.doctorPriority ?: first.systemPriority
                doctorNotes = first.doctorNotes.orEmpty()
            } else if (selectedRecord != null) {
                selectedRecord = fetched.find { it.id == selectedRecord?.id } ?: fetched.firstOrNull()
            }
        } catch (e: Exception) {
            statusMessage = "Kayıtlar alınamadı: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (doctorId != null) {
            val existingProfile = LesionRepository.getDoctorProfile(doctorId)
            if (existingProfile != null) {
                doctorFullName = existingProfile.fullName
                doctorHospital = existingProfile.hospitalName
                doctorCity = existingProfile.city
            } else {
                val metaName = try {
                    currentUser?.userMetadata?.get("full_name")?.jsonPrimitive?.content.orEmpty()
                } catch (_: Exception) {
                    ""
                }
                val metaHospital = try {
                    currentUser?.userMetadata?.get("hospital_name")?.jsonPrimitive?.content.orEmpty()
                } catch (_: Exception) {
                    ""
                }
                val metaCity = try {
                    currentUser?.userMetadata?.get("city")?.jsonPrimitive?.content.orEmpty().ifBlank { "Burdur" }
                } catch (_: Exception) {
                    "Burdur"
                }
                doctorFullName = metaName
                doctorHospital = metaHospital
                doctorCity = metaCity
                if (metaName.isNotBlank() && metaHospital.isNotBlank()) {
                    try {
                        LesionRepository.upsertDoctorProfile(
                            DoctorProfile(
                                userId = doctorId,
                                fullName = metaName,
                                hospitalName = metaHospital,
                                city = metaCity
                            )
                        )
                    } catch (_: Exception) {
                    }
                }
            }
        }
        loadRecords()
    }

    zoomedImage?.let { (title, bmp) ->
        Dialog(onDismissRequest = { zoomedImage = null }) {
            GlassCard(cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Image(
                        bitmap = bmp,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = { zoomedImage = null }) {
                        Text("Kapat", color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    val pendingCount = records.count { it.status != "reviewed" }
    val reviewedCount = records.count { it.status == "reviewed" }
    val highRiskCount = records.count { (it.doctorPriority ?: it.systemPriority) == "Yüksek" }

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
                                        0 -> "Hekim Triyaj Paneli"
                                        1 -> "Triyaj İstatistikleri"
                                        else -> "Hekim Profili"
                                    },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy
                                )
                            }
                            if (selectedTab != 2) {
                                TextButton(
                                    onClick = { scope.launch { loadRecords() } },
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
                LiquidGlassDoctorBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        selectedTab = it
                    }
                )
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        })
                    }
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.Start
            ) {
                when (selectedTab) {
                    // TAB 0: VAKALAR VE DEĞERLENDİRME
                    0 -> {
                        when {
                            isLoading -> {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = SecondaryAzure)
                                }
                            }

                            records.isEmpty() -> {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(20.dp)) {
                                        Text("Bekleyen Vaka Yok", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PrimaryNavy)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "Size atanan veya genel havuzdaki yeni lezyon kayıtları burada listelenecektir.",
                                            fontSize = 13.sp,
                                            color = OnSurfaceVariant
                                        )
                                    }
                                }
                            }

                            else -> {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Hasta e-postası veya bölge ara...", color = OutlineColor, fontSize = 13.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = GlassSurfaceColor,
                                        unfocusedContainerColor = GlassSurfaceColor,
                                        focusedBorderColor = SecondaryAzure,
                                        unfocusedBorderColor = BorderSubtle
                                    ),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Tümü", "Bekliyor", "İncelendi").forEach { filter ->
                                        val selected = caseFilter == filter
                                        FilterChip(
                                            selected = selected,
                                            onClick = { caseFilter = filter },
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

                                val query = searchQuery.trim().lowercase()
                                val filtered = records.filter { rec ->
                                    val matchesTab = when (caseFilter) {
                                        "Bekliyor" -> rec.status != "reviewed"
                                        "İncelendi" -> rec.status == "reviewed"
                                        else -> true
                                    }
                                    val matchesSearch = query.isEmpty() ||
                                        (rec.patientEmail?.lowercase()?.contains(query) == true) ||
                                        (rec.bodyLocation?.lowercase()?.contains(query) == true)
                                    matchesTab && matchesSearch
                                }

                                Text(
                                    text = "Triyaj Sırası (${filtered.size} vaka)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                filtered.forEach { record ->
                                    val isSelected = selectedRecord?.id == record.id
                                    val isReviewed = record.status == "reviewed"
                                    val effPriority = record.doctorPriority ?: record.systemPriority
                                    val prioColor = when (effPriority) {
                                        "Yüksek" -> ErrorColor
                                        "Orta" -> WarningColor
                                        else -> SuccessColor
                                    }
                                    val assignmentTag = if (record.doctorId == doctorId && doctorId != null) {
                                        "Size Özel"
                                    } else {
                                        "Genel Havuz"
                                    }
                                    Surface(
                                        color = if (isSelected) SurfaceContainerHigh.copy(alpha = 0.9f) else GlassSurfaceColor,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, if (isSelected) SecondaryAzure else BorderSubtle),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                            .clickable {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                                selectedRecord = record
                                                selectedPriority = record.doctorPriority ?: record.systemPriority
                                                doctorNotes = record.doctorNotes.orEmpty()
                                                statusMessage = null
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = record.patientEmail ?: "Hasta",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = PrimaryNavy
                                                )
                                                val locText = record.bodyLocation?.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                                                Text(
                                                    text = "${locText}Süre: ${record.duration}",
                                                    fontSize = 12.sp,
                                                    color = OnSurfaceVariant
                                                )
                                                Text(
                                                    text = "Öncelik: $effPriority • $assignmentTag",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = prioColor
                                                )
                                            }
                                            Surface(
                                                color = if (isReviewed) SuccessBg else SurfaceContainerLow,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (isReviewed) "İncelendi" else "Bekliyor",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isReviewed) SuccessColor else SecondaryAzure,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                selectedRecord?.let { current ->
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Seçili Vaka Detayı",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryNavy,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )

                                    GlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("Hasta: ${current.patientEmail ?: current.patientId}", fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                            if (!current.doctorName.isNullOrBlank()) {
                                                Text(
                                                    text = "Atanan: ${current.doctorName} (${current.hospitalName.orEmpty()})",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SecondaryAzure
                                                )
                                            }
                                            if (!current.bodyLocation.isNullOrBlank()) {
                                                Text("Vücut Bölgesi: ${current.bodyLocation}", fontSize = 13.sp, color = PrimaryNavy)
                                            }
                                            Text("Şikâyet Süresi: ${current.duration}", fontSize = 13.sp, color = OnSurfaceVariant)
                                            Text(
                                                text = "Kanama / Sızıntı: ${if (current.hasBleeding) "Var" else "Yok"}",
                                                fontSize = 13.sp,
                                                fontWeight = if (current.hasBleeding) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (current.hasBleeding) ErrorColor else PrimaryNavy
                                            )
                                            Text(
                                                text = "Kaşıntı / Ağrı: ${if (current.hasItching) "Var" else "Yok"} • Aile Öyküsü: ${if (current.familyHistory) "Var" else "Yok"}",
                                                fontSize = 12.sp,
                                                color = OnSurfaceVariant
                                            )
                                            val followUpMatch = Regex("""\[TakipRef:([^\]]+)\]""").find(current.changes)
                                            val followUpId = followUpMatch?.groupValues?.getOrNull(1)?.trim()
                                            val cleanChangesText = current.changes.replace(Regex("""\[TakipRef:[^\]]+\]"""), "").trim()
                                            if (followUpId != null) {
                                                Surface(
                                                    color = SecondaryAzure.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Önceki Kaydın Takibi",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SecondaryAzure,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text("Gözlenen Değişim: ${cleanChangesText.ifBlank { "Belirti belirtilmedi" }}", fontSize = 13.sp, color = OnSurfaceVariant)

                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                RemoteLesionImage(
                                                    url = current.imageUrl,
                                                    label = "Orijinal Lezyon",
                                                    emptyText = "Görsel yok",
                                                    modifier = Modifier.weight(1f),
                                                    onImageClick = { bmp -> zoomedImage = "Orijinal Lezyon" to bmp }
                                                )
                                                RemoteLesionImage(
                                                    url = current.gradcamUrl,
                                                    label = "Grad-CAM Isı Haritası",
                                                    emptyText = "Bu kayıt için Grad-CAM yok",
                                                    modifier = Modifier.weight(1f),
                                                    onImageClick = { bmp -> zoomedImage = "Grad-CAM Isı Haritası" to bmp }
                                                )
                                            }

                                            if (!current.gradcamUrl.isNullOrBlank() && !current.imageUrl.isNullOrBlank()) {
                                                GradCamBlendCard(
                                                    originalUrl = current.imageUrl,
                                                    gradcamUrl = current.gradcamUrl,
                                                    opacity = gradcamOpacity,
                                                    onOpacityChange = { gradcamOpacity = it }
                                                )
                                            }

                                            val previousRecord = if (followUpId != null) {
                                                records.firstOrNull { it.id == followUpId && it.id != current.id }
                                            } else {
                                                null
                                            }
                                            if (previousRecord != null) {
                                                HorizontalDivider(color = BorderSubtle.copy(alpha = 0.7f), thickness = 1.dp)
                                                Text(
                                                    text = "Zaman İçi Lezyon Takibi (Kaydırmalı Karşılaştırma)",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PrimaryNavy
                                                )
                                                var prevBmp by remember(previousRecord.imageUrl) { mutableStateOf<ImageBitmap?>(null) }
                                                var currBmp by remember(current.imageUrl) { mutableStateOf<ImageBitmap?>(null) }
                                                LaunchedEffect(previousRecord.imageUrl, current.imageUrl) {
                                                    try { prevBmp = imageHttpClient.get(previousRecord.imageUrl).body<ByteArray>().toImageBitmap() } catch (_: Exception) {}
                                                    try { currBmp = imageHttpClient.get(current.imageUrl).body<ByteArray>().toImageBitmap() } catch (_: Exception) {}
                                                }
                                                BeforeAfterComparisonSlider(
                                                    beforeBitmap = prevBmp,
                                                    afterBitmap = currBmp,
                                                    beforeLabel = "Önceki (${previousRecord.duration})",
                                                    afterLabel = "Güncel (${current.duration})"
                                                )
                                            }

                                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.7f), thickness = 1.dp)

                                            if (current.aiPrediction != null) {
                                                val conf = (current.aiConfidence ?: 0.0).toFloat().coerceIn(0f, 1f)
                                                Text(
                                                    text = "Yapay Zeka Ön Sınıflandırması",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = OnSurfaceVariant
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = lesionClassDisplayName(current.aiPrediction),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PrimaryNavy,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = "%${(conf * 100).toInt()}",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SecondaryAzure
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { conf },
                                                    color = SecondaryAzure,
                                                    trackColor = SurfaceContainerLow,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                )
                                                Text(
                                                    text = lesionClinicalSummary(current.aiPrediction),
                                                    fontSize = 12.sp,
                                                    color = OnSurfaceVariant
                                                )
                                            } else {
                                                Text(
                                                    text = "Yapay Zeka Analizi: Bağlanmadı (Sistem Önerisi: ${current.systemPriority})",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SecondaryAzure
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Hekim Triyaj Kararı",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryNavy,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    Text(
                                        text = "Sistemin önerdiği önceliği onaylayabilir veya değiştirebilirsiniz.",
                                        fontSize = 12.sp,
                                        color = OnSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("Düşük", "Orta", "Yüksek").forEach { priority ->
                                            val isChosen = selectedPriority == priority
                                            val activeColor = when (priority) {
                                                "Yüksek" -> ErrorColor
                                                "Orta" -> WarningColor
                                                else -> SuccessColor
                                            }
                                            FilterChip(
                                                selected = isChosen,
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                    selectedPriority = priority
                                                },
                                                label = { Text(priority, fontWeight = FontWeight.SemiBold) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = activeColor,
                                                    selectedLabelColor = Color.White,
                                                    containerColor = GlassSurfaceColor,
                                                    labelColor = PrimaryNavy
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isChosen,
                                                    borderColor = BorderSubtle,
                                                    selectedBorderColor = activeColor
                                                )
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Hızlı Not Şablonları",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OnSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                                    ) {
                                        quickNoteTemplates.forEach { tpl ->
                                            SuggestionChip(
                                                onClick = {
                                                    doctorNotes = if (doctorNotes.isBlank()) tpl
                                                    else if (doctorNotes.contains(tpl)) doctorNotes
                                                    else "${doctorNotes.trim()}. $tpl"
                                                },
                                                label = { Text(tpl, fontSize = 11.sp) },
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = doctorNotes,
                                        onValueChange = { doctorNotes = it },
                                        label = { Text("Doktor Değerlendirme Notu") },
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                            }
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = GlassSurfaceColor,
                                            unfocusedContainerColor = GlassSurfaceColor,
                                            focusedBorderColor = SecondaryAzure,
                                            unfocusedBorderColor = BorderSubtle
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(120.dp).padding(bottom = 14.dp),
                                        maxLines = 4
                                    )

                                    if (statusMessage != null) {
                                        Text(
                                            text = statusMessage!!,
                                            color = SecondaryAzure,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(bottom = 12.dp)
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            clinicalActions.exportAndSharePdf(
                                                title = lesionClassDisplayName(current.aiPrediction),
                                                bodyLocation = current.bodyLocation.orEmpty(),
                                                duration = current.duration,
                                                priority = selectedPriority,
                                                statusText = if (current.status == "reviewed") "İncelendi" else "Bekliyor",
                                                explanation = lesionClinicalSummary(current.aiPrediction),
                                                doctorName = doctorFullName.ifBlank { doctorEmail },
                                                doctorNotes = doctorNotes
                                            )
                                        },
                                        shape = RoundedCornerShape(27.dp),
                                        border = BorderStroke(1.dp, SecondaryAzure),
                                        modifier = Modifier.fillMaxWidth().height(46.dp).padding(bottom = 0.dp)
                                    ) {
                                        Text("Vaka Özetini PDF Olarak Paylaş", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))

                                    DermaGradientPillButton(
                                        text = "Değerlendirmeyi Kaydet",
                                        isLoading = isSaving,
                                        enabled = current.id != null,
                                        onClick = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            val id = current.id ?: return@DermaGradientPillButton
                                            scope.launch {
                                                isSaving = true
                                                statusMessage = null
                                                try {
                                                    LesionRepository.updateDoctorEvaluation(
                                                        recordId = id,
                                                        priority = selectedPriority,
                                                        notes = doctorNotes.trim()
                                                    )
                                                    statusMessage = "Değerlendirme kaydedildi."
                                                    loadRecords()
                                                    onPrioritySelected(selectedPriority)
                                                } catch (e: Exception) {
                                                    statusMessage = "Kaydetme hatası: ${e.message}"
                                                } finally {
                                                    isSaving = false
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // TAB 1: ÖZET / İSTATİSTİK
                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("Triyaj Havuzu Özeti", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                DoctorStatBox("Toplam Vaka", records.size.toString(), PrimaryNavy, Modifier.weight(1f))
                                DoctorStatBox("Bekleyen", pendingCount.toString(), SecondaryAzure, Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                DoctorStatBox("İncelenen", reviewedCount.toString(), SuccessColor, Modifier.weight(1f))
                                DoctorStatBox("Yüksek Öncelik", highRiskCount.toString(), ErrorColor, Modifier.weight(1f))
                            }

                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Öncelik Dağılımı", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                    listOf("Yüksek" to ErrorColor, "Orta" to WarningColor, "Düşük" to SuccessColor).forEach { (prio, color) ->
                                        val count = records.count { (it.doctorPriority ?: it.systemPriority) == prio }
                                        val ratio = if (records.isNotEmpty()) count.toFloat() / records.size else 0f
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(prio, fontSize = 13.sp, color = PrimaryNavy, fontWeight = FontWeight.Medium)
                                            Text("$count vaka", fontSize = 13.sp, color = OnSurfaceVariant)
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            color = color,
                                            trackColor = SurfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: HEKİM PROFİLİ VE HASTANE KAYDI
                    2 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                                            text = doctorFullName.ifBlank { doctorEmail },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryNavy
                                        )
                                        Text(
                                            text = if (doctorHospital.isNotBlank()) "$doctorHospital • $doctorCity" else "Hastane bilgisi ekleyin",
                                            fontSize = 12.sp,
                                            color = OnSurfaceVariant
                                        )
                                    }
                                }
                            }

                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Hekim & Kurum Bilgileri", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                    Text(
                                        text = "Seçtiğiniz şehirdeki hastalar sizi listede öncelikli olarak görür.",
                                        fontSize = 12.sp,
                                        color = OnSurfaceVariant
                                    )
                                    CityPickerField(
                                        selectedCity = doctorCity,
                                        onCitySelected = {
                                            doctorCity = it
                                            profileMessage = null
                                        },
                                        label = "Görev Yaptığınız Şehir"
                                    )
                                    OutlinedTextField(
                                        value = doctorFullName,
                                        onValueChange = {
                                            doctorFullName = it
                                            profileMessage = null
                                        },
                                        label = { Text("Ad Soyad (Unvanlı)") },
                                        placeholder = { Text("Örn: Uzm. Dr. Ayşe Kaya") },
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
                                    OutlinedTextField(
                                        value = doctorHospital,
                                        onValueChange = {
                                            doctorHospital = it
                                            profileMessage = null
                                        },
                                        label = { Text("Hastane / Kurum Adı") },
                                        placeholder = { Text("Örn: Burdur Devlet Hastanesi") },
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
                                    if (profileMessage != null) {
                                        Text(text = profileMessage!!, fontSize = 12.sp, color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                                    }
                                    Button(
                                        onClick = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            val uid = doctorId ?: return@Button
                                            if (doctorFullName.isBlank() || doctorHospital.isBlank()) {
                                                profileMessage = "Lütfen ad soyad ve hastane adını girin."
                                                return@Button
                                            }
                                            scope.launch {
                                                isSavingProfile = true
                                                profileMessage = null
                                                try {
                                                    LesionRepository.upsertDoctorProfile(
                                                        DoctorProfile(
                                                            userId = uid,
                                                            fullName = doctorFullName.trim(),
                                                            hospitalName = doctorHospital.trim(),
                                                            city = doctorCity
                                                        )
                                                    )
                                                    profileMessage = "Kurum bilgileri güncellendi ($doctorCity)."
                                                } catch (e: Exception) {
                                                    profileMessage = "Güncellenemedi: ${e.message}"
                                                } finally {
                                                    isSavingProfile = false
                                                }
                                            }
                                        },
                                        enabled = !isSavingProfile,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryAzure),
                                        modifier = Modifier.fillMaxWidth().height(46.dp)
                                    ) {
                                        Text(
                                            text = if (isSavingProfile) "Kaydediliyor..." else "Kurum Bilgilerini Kaydet",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            val themeModeState = LocalDermaThemeMode.current
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Görünüm & Ayarlar", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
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
                                }
                            }

                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Model & Klinik Karar Destek Altyapısı", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                    Text("• Mimari: ConvNeXt-Tiny (288×288 • Hibrit v5 • 19 Sınıf)", fontSize = 12.sp, color = OnSurfaceVariant)
                                    Text("• Kalibrasyon: Temperature Scaling (T=1.5) + 4-Yönlü TTA", fontSize = 12.sp, color = OnSurfaceVariant)
                                    Text("• Ön İşleme: OpenCV bulanıklık ve parlaklık filtresi", fontSize = 12.sp, color = OnSurfaceVariant)
                                    Text("• Açıklanabilirlik: Grad-CAM odak ısı haritası", fontSize = 12.sp, color = OnSurfaceVariant)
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
                                    text = { Text("Bu işlem geri alınamaz. Supabase üzerindeki hesabınız, profiliniz ve ilişkili verileriniz kalıcı olarak silinecektir.") },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                val uid = doctorId ?: return@TextButton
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
}

@Composable
private fun DoctorStatBox(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(cornerRadius = 14.dp, modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = accentColor)
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = OnSurfaceVariant)
        }
    }
}


@Composable
private fun GradCamBlendCard(
    originalUrl: String?,
    gradcamUrl: String?,
    opacity: Float,
    onOpacityChange: (Float) -> Unit
) {
    var origBmp by remember(originalUrl) { mutableStateOf<ImageBitmap?>(null) }
    var camBmp by remember(gradcamUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(originalUrl, gradcamUrl) {
        if (!originalUrl.isNullOrBlank()) {
            try {
                val bytes: ByteArray = imageHttpClient.get(originalUrl).body()
                origBmp = bytes.toImageBitmap()
            } catch (_: Exception) {}
        }
        if (!gradcamUrl.isNullOrBlank()) {
            try {
                val bytes: ByteArray = imageHttpClient.get(gradcamUrl).body()
                camBmp = bytes.toImageBitmap()
            } catch (_: Exception) {}
        }
    }

    if (origBmp != null && camBmp != null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceContainerLow.copy(alpha = 0.65f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Grad-CAM Bindirme & Opaklık",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryNavy
                )
                Text(
                    text = "%${(opacity * 100).toInt()}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SecondaryAzure
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Image(
                    bitmap = origBmp!!,
                    contentDescription = "Orijinal",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Image(
                    bitmap = camBmp!!,
                    contentDescription = "Grad-CAM Bindirme",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = opacity }
                )
            }
            Slider(
                value = opacity,
                onValueChange = onOpacityChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = SecondaryAzure,
                    activeTrackColor = SecondaryAzure
                )
            )
        }
    }
}
