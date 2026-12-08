package com.dermaiz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.model.LesionRecord
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymptomFormScreen(
    preselectedDoctor: DoctorProfile? = null,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onBack: () -> Unit = {},
    onSubmit: (
        duration: String,
        bodyLocation: String,
        hasBleeding: Boolean,
        hasItching: Boolean,
        familyHistory: Boolean,
        selectedDoctor: DoctorProfile?,
        changes: String
    ) -> Unit
) {
    val bodyLocations = listOf("Baş / Yüz", "Boyun", "Gövde / Sırt", "Kol / El", "Bacak / Ayak", "Diğer")
    val durationPresets = listOf("1 aydan az", "1–6 ay", "6–12 ay", "1 yıldan fazla")
    val symptomOptions = listOf(
        "Boyut artışı / büyüme",
        "Renk koyulaşması / değişimi",
        "Şekil asimetrisi / kabuklanma",
        "Sınır düzensizliği",
        "Belirgin değişim yok"
    )

    val patientCity = remember {
        try {
            Supabase.client.auth.currentUserOrNull()
                ?.userMetadata?.get("city")?.jsonPrimitive?.content.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    var doctors by remember { mutableStateOf<List<DoctorProfile>>(emptyList()) }
    var selectedDoctor by remember(preselectedDoctor) { mutableStateOf(preselectedDoctor) }
    var cityFilter by remember(patientCity) { mutableStateOf(if (patientCity.isNotBlank()) patientCity else "Tümü") }
    var doctorSearch by remember { mutableStateOf("") }

    var previousRecords by remember { mutableStateOf<List<LesionRecord>>(emptyList()) }
    var isFollowUp by remember { mutableStateOf(false) }
    var selectedFollowUp by remember { mutableStateOf<LesionRecord?>(null) }

    var selectedLocation by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableStateOf("") }
    var hasBleeding by remember { mutableStateOf(false) }
    var hasItching by remember { mutableStateOf(false) }
    var familyHistory by remember { mutableStateOf(false) }
    var selectedSymptoms by remember { mutableStateOf(setOf<String>()) }
    var extraNotes by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val all = LesionRepository.getDoctors()
        val sorted = if (patientCity.isNotBlank()) {
            all.sortedByDescending { it.city.equals(patientCity, ignoreCase = true) }
        } else {
            all
        }
        doctors = sorted
        if (selectedDoctor == null && sorted.isNotEmpty()) {
            selectedDoctor = sorted.first()
        }
        val uid = Supabase.client.auth.currentUserOrNull()?.id
        if (uid != null) {
            previousRecords = try { LesionRepository.getPatientRecords(uid) } catch (_: Exception) { emptyList() }
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val combinedChanges = remember(selectedSymptoms, extraNotes, isFollowUp, selectedFollowUp) {
        val parts = selectedSymptoms.toMutableList()
        val trimmedNote = extraNotes.trim()
        if (trimmedNote.isNotEmpty()) parts.add(trimmedNote)
        val base = parts.joinToString(", ").ifBlank { "Belirti belirtilmedi" }
        val refId = selectedFollowUp?.id
        if (isFollowUp && !refId.isNullOrBlank()) "$base [TakipRef:$refId]" else base
    }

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
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onBack()
                                },
                                enabled = !isSubmitting
                            ) {
                                Text("← Fotoğraf Seçimine Dön", color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.7f), thickness = 1.dp)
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
                    .imePadding()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        })
                    }
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Klinik Anamnez & Hekim Seçimi",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy
                    )
                    Text(
                        text = "Lezyon bilgilerinizi doldurun ve kaydın iletileceği hastane/hekimi seçin.",
                        fontSize = 13.sp,
                        color = OnSurfaceVariant
                    )
                }

                // -1. Başvuru Türü (Yeni Şikâyet / Önceki Kaydın Takibi)
                if (previousRecords.isNotEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Başvuru Türü",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryNavy
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(false to "Yeni Şikâyet", true to "Önceki Kaydın Takibi").forEach { (flag, label) ->
                                    val selected = isFollowUp == flag
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            isFollowUp = flag
                                            if (flag && selectedFollowUp == null) {
                                                val first = previousRecords.firstOrNull()
                                                selectedFollowUp = first
                                                val loc = first?.bodyLocation
                                                if (!loc.isNullOrBlank() && bodyLocations.contains(loc)) {
                                                    selectedLocation = loc
                                                }
                                            }
                                        },
                                        label = { Text(label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SecondaryAzure,
                                            selectedLabelColor = Color.White,
                                            containerColor = SurfaceBg,
                                            labelColor = PrimaryNavy
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = BorderSubtle,
                                            selectedBorderColor = SecondaryAzure
                                        )
                                    )
                                }
                            }
                            if (isFollowUp) {
                                Text(
                                    text = "Hangi önceki şikâyetinizin güncel halini gönderiyorsunuz?",
                                    fontSize = 12.sp,
                                    color = OnSurfaceVariant
                                )
                                previousRecords.forEach { rec ->
                                    val isChosen = selectedFollowUp?.id == rec.id
                                    DoctorChoiceRow(
                                        title = lesionClassDisplayName(rec.aiPrediction),
                                        subtitle = "${rec.bodyLocation ?: "Bölge belirtilmedi"} • Süre: ${rec.duration}",
                                        badgeText = rec.systemPriority,
                                        selected = isChosen,
                                        onClick = {
                                            selectedFollowUp = rec
                                            val loc = rec.bodyLocation
                                            if (!loc.isNullOrBlank() && bodyLocations.contains(loc)) {
                                                selectedLocation = loc
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 0. Şehir Öncelikli Hastane ve Hekim Seçimi
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Hastane ve Hekim Seçimi",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        Text(
                            text = if (patientCity.isNotBlank()) {
                                "$patientCity şehrindeki hekimler öncelikli gösterilir. Kaydınız yalnızca seçtiğiniz hekime iletilir."
                            } else {
                                "Kaydınız yalnızca seçtiğiniz hekime gizli olarak iletilir."
                            },
                            fontSize = 12.sp,
                            color = OnSurfaceVariant
                        )

                        if (doctors.isNotEmpty()) {
                            OutlinedTextField(
                                value = doctorSearch,
                                onValueChange = { doctorSearch = it },
                                placeholder = { Text("Hekim veya hastane ara...", color = OutlineColor, fontSize = 13.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }),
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
                                    add("Tümü")
                                    if (patientCity.isNotBlank()) add(patientCity)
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
                                        label = { Text(cityOpt, fontSize = 11.sp) },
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

                        val q = doctorSearch.trim().lowercase()
                        val visibleDoctors = doctors.filter { doc ->
                            val matchesCity = cityFilter == "Tümü" || doc.city.equals(cityFilter, ignoreCase = true)
                            val matchesSearch = q.isEmpty() ||
                                doc.fullName.lowercase().contains(q) ||
                                doc.hospitalName.lowercase().contains(q) ||
                                doc.city.lowercase().contains(q)
                            matchesCity && matchesSearch
                        }

                        visibleDoctors.forEach { doc ->
                            val isLocal = patientCity.isNotBlank() && doc.city.equals(patientCity, ignoreCase = true)
                            DoctorChoiceRow(
                                title = doc.fullName,
                                subtitle = "${doc.hospitalName} • ${doc.city}",
                                badgeText = if (isLocal) "Şehrinizde" else null,
                                selected = selectedDoctor?.userId == doc.userId,
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    selectedDoctor = doc
                                }
                            )
                        }

                        if (doctors.isEmpty()) {
                            Text(
                                text = "Sistemde henüz kayıtlı hekim bulunamadı. Hekim hesabından Profil sekmesini doldurun.",
                                fontSize = 12.sp,
                                color = ErrorColor
                            )
                        } else if (visibleDoctors.isEmpty()) {
                            Text(
                                text = "Bu şehir/arama için kayıtlı hekim bulunamadı; 'Tümü' filtresini seçebilirsiniz.",
                                fontSize = 12.sp,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                }

                // 1. Vücut Bölgesi
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Lezyon Vücudun Hangi Bölgesinde?",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            bodyLocations.forEach { loc ->
                                val selected = selectedLocation == loc
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        selectedLocation = loc
                                    },
                                    enabled = !isSubmitting,
                                    label = { Text(loc, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SecondaryAzure,
                                        selectedLabelColor = Color.White,
                                        containerColor = SurfaceBg,
                                        labelColor = PrimaryNavy
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BorderSubtle,
                                        selectedBorderColor = SecondaryAzure
                                    )
                                )
                            }
                        }
                    }
                }

                // 2. Şikayet Süresi
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Lezyonu Ne Zamandır Fark Ediyorsunuz?",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            durationPresets.forEach { preset ->
                                val selected = selectedDuration == preset
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        selectedDuration = preset
                                    },
                                    enabled = !isSubmitting,
                                    label = { Text(preset, fontSize = 12.sp) },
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
                        OutlinedTextField(
                            value = selectedDuration,
                            onValueChange = { selectedDuration = it },
                            placeholder = { Text("Veya özel süre yazın (örn: 3 ay)", color = OutlineColor, fontSize = 13.sp) },
                            enabled = !isSubmitting,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceBg,
                                unfocusedContainerColor = SurfaceBg,
                                focusedBorderColor = SecondaryAzure,
                                unfocusedBorderColor = BorderSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 3. Klinik Risk Faktörleri
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "Klinik Risk Faktörleri",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 6.dp)
                        )
                        RiskCheckboxRow(
                            checked = hasBleeding,
                            onCheckedChange = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                hasBleeding = it
                            },
                            enabled = !isSubmitting,
                            title = "Kanama veya sızıntı var",
                            subtitle = "Kendiliğinden kanama ya da kabuk altı akıntı",
                            checkedColor = ErrorColor
                        )
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                        RiskCheckboxRow(
                            checked = hasItching,
                            onCheckedChange = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                hasItching = it
                            },
                            enabled = !isSubmitting,
                            title = "Kaşıntı, yanma veya ağrı var",
                            subtitle = "Lezyon bölgesinde hassasiyet",
                            checkedColor = SecondaryAzure
                        )
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                        RiskCheckboxRow(
                            checked = familyHistory,
                            onCheckedChange = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                familyHistory = it
                            },
                            enabled = !isSubmitting,
                            title = "Ailede cilt kanseri öyküsü mevcut",
                            subtitle = "Birinci derece yakınlarda melanom/deri kanseri",
                            checkedColor = WarningColor
                        )
                    }
                }

                // 4. Değişim Durumu
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Zaman İçinde Gözlenen Değişimler",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            symptomOptions.forEach { option ->
                                val selected = option in selectedSymptoms
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        selectedSymptoms = if (option == "Belirgin değişim yok") {
                                            if (selected) emptySet() else setOf(option)
                                        } else {
                                            val cleaned = selectedSymptoms - "Belirgin değişim yok"
                                            if (selected) cleaned - option else cleaned + option
                                        }
                                    },
                                    enabled = !isSubmitting,
                                    label = { Text(option, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SecondaryAzure,
                                        selectedLabelColor = Color.White,
                                        containerColor = SurfaceBg,
                                        labelColor = PrimaryNavy
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BorderSubtle,
                                        selectedBorderColor = SecondaryAzure
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = extraNotes,
                            onValueChange = { extraNotes = it },
                            placeholder = { Text("Ek açıklama (isteğe bağlı)", color = OutlineColor, fontSize = 13.sp) },
                            enabled = !isSubmitting,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceBg,
                                unfocusedContainerColor = SurfaceBg,
                                focusedBorderColor = SecondaryAzure,
                                unfocusedBorderColor = BorderSubtle
                            ),
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            maxLines = 3
                        )
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        color = ErrorContainerBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = OnErrorContainer,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onSubmit(
                            selectedDuration.trim(),
                            selectedLocation.ifBlank { "Belirtilmedi" },
                            hasBleeding,
                            hasItching,
                            familyHistory,
                            selectedDoctor,
                            combinedChanges.ifBlank { "Belirti belirtilmedi" }
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ButtonNavy),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    enabled = !isSubmitting && selectedDuration.isNotBlank() && combinedChanges.isNotBlank() && (selectedDoctor != null || doctors.isEmpty())
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text("Analizi Başlat ve Gönder", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun DoctorChoiceRow(
    title: String,
    subtitle: String,
    badgeText: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) SurfaceContainerHigh.copy(alpha = 0.85f) else SurfaceBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) SecondaryAzure else BorderSubtle),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = SecondaryAzure)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                    if (badgeText != null) {
                        Surface(color = SuccessBg, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SuccessColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(text = subtitle, fontSize = 11.sp, color = OnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RiskCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean,
    title: String,
    subtitle: String,
    checkedColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = CheckboxDefaults.colors(checkedColor = checkedColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
            Text(text = subtitle, fontSize = 11.sp, color = OnSurfaceVariant)
        }
    }
}
