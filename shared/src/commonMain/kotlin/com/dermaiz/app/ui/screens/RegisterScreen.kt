package com.dermaiz.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dermaiz.app.model.DoctorProfile
import com.dermaiz.app.network.LesionRepository
import com.dermaiz.app.network.Supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen(
    onNavigateBackToLogin: () -> Unit
) {
    val doctorTitles = listOf("Uzm. Dr.", "Dr. Öğr. Üyesi", "Doç. Dr.", "Prof. Dr.", "Asistan Dr.")
    val specialties = listOf("Dermatoloji", "Aile Hekimliği", "Plastik Cerrahi")
    val genderOptions = listOf("Kadın", "Erkek", "Belirtmek istemiyorum")

    var selectedRole by remember { mutableStateOf("patient") }
    var fullName by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf("Burdur") }

    var ageText by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf("Belirtmek istemiyorum") }
    var acceptedTerms by remember { mutableStateOf(false) }

    var selectedTitle by remember { mutableStateOf("Uzm. Dr.") }
    var selectedSpecialty by remember { mutableStateOf("Dermatoloji") }
    var hospitalName by remember { mutableStateOf("") }
    var licenseNo by remember { mutableStateOf("") }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = LocalIsDarkTheme.current

    val fieldContainerColor = if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFF4F6FA)
    val fieldBorderColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.05f)
    val switcherBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)

    DermaHeroSheetScaffold(
        title = "Hesap Oluştur",
        subtitle = if (selectedRole == "patient") {
            "Hızlı ön değerlendirme ve şehir bazlı hekim eşleştirmesi için bilgilerinizi girin."
        } else {
            "Triyaj havuzunda hastalar tarafından seçilebilmek için kurum bilgilerinizi ekleyin."
        },
        badgeText = "Yeni Kayıt",
        onBack = onNavigateBackToLogin
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Zaten hesabınız var mı? ", fontSize = 13.5.sp, color = OnSurfaceVariant)
            Text(
                text = "Giriş yapın",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SecondaryAzure,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onNavigateBackToLogin)
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            )
        }

        // Animated Pill Role Switcher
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
                label = "regRoleThumb"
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
                val pColor by animateColorAsState(if (pActive) (if (isDark) Color.White else PrimaryNavy) else OnSurfaceVariant, label = "rp")
                val dColor by animateColorAsState(if (dActive) (if (isDark) Color.White else PrimaryNavy) else OnSurfaceVariant, label = "rd")

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(999.dp))
                        .clickable { focusManager.clearFocus(); errorMessage = null; selectedRole = "patient" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Hasta Kaydı", fontSize = 13.5.sp, fontWeight = if (pActive) FontWeight.SemiBold else FontWeight.Medium, color = pColor)
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(999.dp))
                        .clickable { focusManager.clearFocus(); errorMessage = null; selectedRole = "doctor" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Hekim Kaydı", fontSize = 13.5.sp, fontWeight = if (dActive) FontWeight.SemiBold else FontWeight.Medium, color = dColor)
                }
            }
        }

        // Section 1: Personal / Doctor Info
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (selectedRole == "patient") "1. Kişisel Bilgiler" else "1. Hekim & Kurum Bilgileri",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryNavy
            )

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
                placeholder = { Text(if (selectedRole == "patient") "Ad Soyad (Örn: Ahmet Eren Konur)" else "Ad Soyad (Örn: Ayşe Kaya)", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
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
                    onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3); errorMessage = null },
                    placeholder = { Text("Yaş (Örn: 24)", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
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
                    onValueChange = { hospitalName = it; errorMessage = null },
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
                    onValueChange = { licenseNo = it.filter { c -> c.isDigit() }.take(10); errorMessage = null },
                    placeholder = { Text("Diploma / ÇKYS Tescil No", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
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
            }
        }

        // Section 2: Security
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "2. Hesap Güvenliği",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryNavy
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it; errorMessage = null },
                placeholder = { Text(if (selectedRole == "patient") "E-Posta Adresi" else "Kurum E-Postası", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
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
                value = password,
                onValueChange = { password = it; errorMessage = null },
                placeholder = { Text("Şifre (En az 6 karakter)", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        EyeToggleIcon(visible = passwordVisible, tint = SecondaryAzure, modifier = Modifier.size(20.dp))
                    }
                },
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
                value = confirmPassword,
                onValueChange = { confirmPassword = it; errorMessage = null },
                placeholder = { Text("Şifre Tekrarı", fontSize = 14.sp, color = OnSurfaceVariant.copy(alpha = 0.65f)) },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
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
                onCheckedChange = { acceptedTerms = it; errorMessage = null },
                colors = CheckboxDefaults.colors(checkedColor = SecondaryAzure)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Dermaİz'in kesin tıbbi tanı koymadığını, ön değerlendirme ve triyaj destek sistemi olduğunu okudum.",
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
        if (successMessage != null) {
            Surface(color = SuccessBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(text = successMessage!!, color = SuccessColor, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }

        DermaGradientPillButton(
            text = "Kayıt Ol",
            isLoading = isLoading,
            onClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                scope.launch {
                    val cleanName = fullName.trim()
                    val cleanEmail = email.trim()

                    if (cleanName.length < 3) {
                        errorMessage = "Lütfen ad ve soyadınızı giriniz."
                        return@launch
                    }
                    if (selectedRole == "patient") {
                        val ageVal = ageText.toIntOrNull()
                        if (ageVal == null || ageVal < 1 || ageVal > 120) {
                            errorMessage = "Lütfen geçerli bir yaş giriniz (1–120)."
                            return@launch
                        }
                    } else {
                        if (hospitalName.isBlank()) {
                            errorMessage = "Lütfen görev yaptığınız hastane/kurum adını giriniz."
                            return@launch
                        }
                        if (licenseNo.length < 5) {
                            errorMessage = "Lütfen en az 5 haneli tescil / ÇKYS numarası giriniz."
                            return@launch
                        }
                    }
                    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                        errorMessage = "Lütfen geçerli bir e-posta adresi giriniz."
                        return@launch
                    }
                    if (password.length < 6) {
                        errorMessage = "Şifre en az 6 karakter olmalıdır."
                        return@launch
                    }
                    if (password != confirmPassword) {
                        errorMessage = "Şifreler eşleşmiyor."
                        return@launch
                    }
                    if (!acceptedTerms) {
                        errorMessage = "Devam etmek için bilgilendirme onayını işaretleyin."
                        return@launch
                    }

                    isLoading = true
                    errorMessage = null
                    successMessage = null
                    val titledDoctorName = "$selectedTitle $cleanName"
                    try {
                        Supabase.client.auth.signUpWith(Email) {
                            this.email = cleanEmail
                            this.password = password
                            this.data = buildJsonObject {
                                put("role", selectedRole)
                                put("city", selectedCity)
                                put("full_name", if (selectedRole == "doctor") titledDoctorName else cleanName)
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
                        if (selectedRole == "doctor") {
                            val newUid = Supabase.client.auth.currentUserOrNull()?.id
                            if (newUid != null) {
                                try {
                                    LesionRepository.upsertDoctorProfile(
                                        DoctorProfile(
                                            userId = newUid,
                                            fullName = titledDoctorName,
                                            hospitalName = hospitalName.trim(),
                                            city = selectedCity,
                                            specialty = selectedSpecialty
                                        )
                                    )
                                } catch (_: Exception) {
                                }
                            }
                        }
                        successMessage = "Kayıt başarılı! Giriş sayfasına dönebilirsiniz."
                    } catch (e: Exception) {
                        val msg = e.message.orEmpty()
                        errorMessage = when {
                            msg.contains("rate limit", ignoreCase = true) ->
                                "E-posta gönderim limiti aşıldı. Supabase Auth ayarlarından 'Confirm email' seçeneğini kapatın."
                            msg.contains("already registered", ignoreCase = true) ->
                                "Bu e-posta adresi zaten kayıtlı."
                            else -> "Kayıt başarısız: $msg"
                        }
                    } finally {
                        isLoading = false
                    }
                }
            }
        )
    }
}
