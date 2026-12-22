package com.dermaiz.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompleteProfileScreen(
    onNavigateToPatient: () -> Unit,
    onNavigateToDoctor: () -> Unit,
    onLogout: () -> Unit
) {
    val currentUser = Supabase.client.auth.currentUserOrNull()
    val meta = currentUser?.userMetadata

    fun metaStr(key: String): String = try {
        meta?.get(key)?.jsonPrimitive?.content.orEmpty()
    } catch (_: Exception) {
        ""
    }

    val googleName = remember {
        metaStr("full_name").ifBlank { metaStr("name") }
    }

    val doctorTitles = listOf("Uzm. Dr.", "Dr. Öğr. Üyesi", "Doç. Dr.", "Prof. Dr.", "Asistan Dr.")
    val specialties = listOf("Dermatoloji", "Aile Hekimliği", "Plastik Cerrahi")
    val genderOptions = listOf("Kadın", "Erkek", "Belirtmek istemiyorum")

    var selectedRole by remember { mutableStateOf(metaStr("role").ifBlank { "patient" }) }
    var fullName by remember { mutableStateOf(googleName) }
    var selectedCity by remember { mutableStateOf(metaStr("city").ifBlank { "Burdur" }) }
    var ageText by remember { mutableStateOf(metaStr("age")) }
    var selectedGender by remember { mutableStateOf(metaStr("gender").ifBlank { "Belirtmek istemiyorum" }) }
    var selectedTitle by remember { mutableStateOf("Uzm. Dr.") }
    var selectedSpecialty by remember { mutableStateOf(metaStr("specialty").ifBlank { "Dermatoloji" }) }
    var hospitalName by remember { mutableStateOf(metaStr("hospital_name")) }
    var licenseNo by remember { mutableStateOf(metaStr("license_no")) }
    var acceptedTerms by remember { mutableStateOf(false) }

    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = LocalIsDarkTheme.current

    val fieldContainerColor = if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFF4F6FA)
    val fieldBorderColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.05f)
    val switcherBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)

    DermaHeroSheetScaffold(
        title = "Profili Tamamla",
        subtitle = "Google hesabınız doğrulandı (${currentUser?.email.orEmpty()}). Devam etmek için rol ve şehir bilgilerinizi seçin.",
        badgeText = "Son Adım",
        trailingAction = {
            Surface(
                onClick = {
                    scope.launch {
                        try {
                            Supabase.client.auth.signOut()
                        } catch (_: Exception) {
                        }
                        onLogout()
                    }
                },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.18f)
            ) {
                Text(
                    text = "Çıkış",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(switcherBg)
                .padding(4.dp)
        ) {
            val segmentWidth = maxWidth / 2
            val thumbOffset by animateDpAsState(
                targetValue = if (selectedRole == "patient") 0.dp else segmentWidth,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "cpRoleThumb"
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White,
                shadowElevation = if (isDark) 6.dp else 3.dp,
                modifier = Modifier.offset(x = thumbOffset).width(segmentWidth).fillMaxHeight()
            ) {}
            Row(modifier = Modifier.fillMaxSize()) {
                val pActive = selectedRole == "patient"
                val dActive = selectedRole == "doctor"
                val pColor by animateColorAsState(if (pActive) (if (isDark) Color.White else PrimaryNavy) else OnSurfaceVariant, label = "cp1")
                val dColor by animateColorAsState(if (dActive) (if (isDark) Color.White else PrimaryNavy) else OnSurfaceVariant, label = "cp2")

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(999.dp))
                        .clickable { selectedRole = "patient" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Hasta Hesabı", fontSize = 13.5.sp, fontWeight = if (pActive) FontWeight.SemiBold else FontWeight.Medium, color = pColor)
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(999.dp))
                        .clickable { selectedRole = "doctor" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Hekim Hesabı", fontSize = 13.5.sp, fontWeight = if (dActive) FontWeight.SemiBold else FontWeight.Medium, color = dColor)
                }
            }
        }

        if (selectedRole == "doctor") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                doctorTitles.forEach { t ->
                    val selected = selectedTitle == t
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTitle = t },
                        label = { Text(t, fontSize = 11.5.sp) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SecondaryAzure,
                            selectedLabelColor = Color.White,
                            containerColor = fieldContainerColor,
                            labelColor = PrimaryNavy
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = fieldBorderColor,
                            selectedBorderColor = SecondaryAzure
                        )
                    )
                }
            }
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it; errorMessage = null },
            placeholder = { Text("Ad Soyad", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = fieldContainerColor,
                unfocusedContainerColor = fieldContainerColor,
                focusedBorderColor = SecondaryAzure,
                unfocusedBorderColor = fieldBorderColor,
                focusedTextColor = PrimaryNavy,
                unfocusedTextColor = PrimaryNavy
            ),
            modifier = Modifier.fillMaxWidth()
        )

        CityPickerField(
            selectedCity = selectedCity,
            onCitySelected = { selectedCity = it },
            label = if (selectedRole == "doctor") "Görev Yaptığınız Şehir" else "Bulunduğunuz Şehir"
        )

        if (selectedRole == "patient") {
            OutlinedTextField(
                value = ageText,
                onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
                placeholder = { Text("Yaş", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = fieldContainerColor,
                    unfocusedContainerColor = fieldContainerColor,
                    focusedBorderColor = SecondaryAzure,
                    unfocusedBorderColor = fieldBorderColor,
                    focusedTextColor = PrimaryNavy,
                    unfocusedTextColor = PrimaryNavy
                ),
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                genderOptions.forEach { g ->
                    val selected = selectedGender == g
                    FilterChip(
                        selected = selected,
                        onClick = { selectedGender = g },
                        label = { Text(g, fontSize = 11.5.sp) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SecondaryAzure,
                            selectedLabelColor = Color.White,
                            containerColor = fieldContainerColor,
                            labelColor = PrimaryNavy
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = fieldBorderColor,
                            selectedBorderColor = SecondaryAzure
                        )
                    )
                }
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                specialties.forEach { sp ->
                    val selected = selectedSpecialty == sp
                    FilterChip(
                        selected = selected,
                        onClick = { selectedSpecialty = sp },
                        label = { Text(sp, fontSize = 11.5.sp) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SecondaryAzure,
                            selectedLabelColor = Color.White,
                            containerColor = fieldContainerColor,
                            labelColor = PrimaryNavy
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = fieldBorderColor,
                            selectedBorderColor = SecondaryAzure
                        )
                    )
                }
            }

            OutlinedTextField(
                value = hospitalName,
                onValueChange = { hospitalName = it },
                placeholder = { Text("Hastane / Kurum Adı", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = fieldContainerColor,
                    unfocusedContainerColor = fieldContainerColor,
                    focusedBorderColor = SecondaryAzure,
                    unfocusedBorderColor = fieldBorderColor,
                    focusedTextColor = PrimaryNavy,
                    unfocusedTextColor = PrimaryNavy
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = licenseNo,
                onValueChange = { licenseNo = it.filter { c -> c.isDigit() }.take(10) },
                placeholder = { Text("Diploma / ÇKYS Tescil No", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = fieldContainerColor,
                    unfocusedContainerColor = fieldContainerColor,
                    focusedBorderColor = SecondaryAzure,
                    unfocusedBorderColor = fieldBorderColor,
                    focusedTextColor = PrimaryNavy,
                    unfocusedTextColor = PrimaryNavy
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Checkbox(
                checked = acceptedTerms,
                onCheckedChange = { acceptedTerms = it },
                colors = CheckboxDefaults.colors(checkedColor = SecondaryAzure)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Dermaİz'in kesin tanı koymadığını, ön triyaj destek sistemi olduğunu onaylıyorum.",
                fontSize = 11.5.sp,
                color = OnSurfaceVariant
            )
        }

        if (errorMessage != null) {
            Surface(
                color = ErrorContainerBg.copy(alpha = 0.9f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, ErrorColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = errorMessage!!, color = OnErrorContainer, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }

        DermaGradientPillButton(
            text = "Kaydı Tamamla ve Devam Et",
            isLoading = isSaving,
            onClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                val cleanName = fullName.trim()
                if (cleanName.length < 3) {
                    errorMessage = "Lütfen ad ve soyadınızı giriniz."
                    return@DermaGradientPillButton
                }
                if (selectedRole == "patient") {
                    val ageVal = ageText.toIntOrNull()
                    if (ageVal == null || ageVal < 1 || ageVal > 120) {
                        errorMessage = "Lütfen geçerli bir yaş giriniz."
                        return@DermaGradientPillButton
                    }
                } else {
                    if (hospitalName.isBlank() || licenseNo.length < 5) {
                        errorMessage = "Hastane adı ve en az 5 haneli tescil numarası zorunludur."
                        return@DermaGradientPillButton
                    }
                }
                if (!acceptedTerms) {
                    errorMessage = "Devam etmek için bilgilendirme onayını işaretleyin."
                    return@DermaGradientPillButton
                }

                scope.launch {
                    isSaving = true
                    errorMessage = null
                    val titledName = "$selectedTitle $cleanName"
                    try {
                        Supabase.client.auth.updateUser {
                            data = buildJsonObject {
                                put("role", selectedRole)
                                put("city", selectedCity)
                                put("full_name", if (selectedRole == "doctor") titledName else cleanName)
                                if (selectedRole == "patient") {
                                    put("age", ageText.trim())
                                    put("gender", selectedGender)
                                } else {
                                    put("hospital_name", hospitalName.trim())
                                    put("specialty", selectedSpecialty)
                                    put("license_no", licenseNo.trim())
                                }
                            }
                        }
                        val uid = currentUser?.id
                        if (selectedRole == "doctor" && uid != null) {
                            LesionRepository.upsertDoctorProfile(
                                DoctorProfile(
                                    userId = uid,
                                    fullName = titledName,
                                    hospitalName = hospitalName.trim(),
                                    city = selectedCity,
                                    specialty = selectedSpecialty
                                )
                            )
                        }
                        if (selectedRole == "doctor") onNavigateToDoctor() else onNavigateToPatient()
                    } catch (e: Exception) {
                        errorMessage = "Profil kaydedilemedi: ${e.message}"
                    } finally {
                        isSaving = false
                    }
                }
            }
        )
    }
}
