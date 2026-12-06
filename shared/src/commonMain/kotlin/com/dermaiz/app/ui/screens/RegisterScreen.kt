package com.dermaiz.app.ui.screens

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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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

    // Hasta alanları
    var ageText by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf("Belirtmek istemiyorum") }
    var acceptedTerms by remember { mutableStateOf(false) }

    // Hekim alanları
    var selectedTitle by remember { mutableStateOf("Uzm. Dr.") }
    var selectedSpecialty by remember { mutableStateOf("Dermatoloji") }
    var hospitalName by remember { mutableStateOf("") }
    var licenseNo by remember { mutableStateOf("") }

    // Ortak hesap alanları
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(onClick = onNavigateBackToLogin) {
                                Text("← Giriş", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
                            }
                            Text(
                                text = "Yeni Hesap Kaydı",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryNavy
                            )
                        }
                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f), thickness = 1.dp)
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
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Dermaİz Hesabı Oluştur",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy
                    )
                    Text(
                        text = if (selectedRole == "patient") {
                            "Size özel ön değerlendirme ve şehir bazlı hekim eşleştirmesi için bilgilerinizi girin."
                        } else {
                            "Triyaj havuzunda hastalar tarafından seçilebilmek için kurum bilgilerinizi doğrulayın."
                        },
                        fontSize = 12.sp,
                        color = OnSurfaceVariant
                    )
                }

                // Kayıt Rol Seçimi
                GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                errorMessage = null
                                selectedRole = "patient"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedRole == "patient") PrimaryNavy else Color.Transparent,
                                contentColor = if (selectedRole == "patient") Color.White else OnSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text("Hasta Kaydı", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                errorMessage = null
                                selectedRole = "doctor"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedRole == "doctor") PrimaryNavy else Color.Transparent,
                                contentColor = if (selectedRole == "doctor") Color.White else OnSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text("Hekim Kaydı", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // 1. Kişisel / Mesleki Bilgiler Kartı
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (selectedRole == "patient") "1. Kişisel Bilgiler" else "1. Hekim & Kurum Bilgileri",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )

                        if (selectedRole == "doctor") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Akademik / Mesleki Unvan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    doctorTitles.forEach { t ->
                                        val selected = selectedTitle == t
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedTitle = t },
                                            label = { Text(t, fontSize = 11.sp) },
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

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Ad Soyad", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    fullName = it
                                    errorMessage = null
                                },
                                placeholder = {
                                    Text(
                                        if (selectedRole == "patient") "Örn: Ahmet Eren Konur" else "Örn: Ayşe Kaya",
                                        color = OutlineColor,
                                        fontSize = 14.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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

                        CityPickerField(
                            selectedCity = selectedCity,
                            onCitySelected = { selectedCity = it },
                            label = if (selectedRole == "doctor") "Görev Yaptığınız Şehir" else "Bulunduğunuz Şehir"
                        )

                        if (selectedRole == "patient") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Yaş", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                OutlinedTextField(
                                    value = ageText,
                                    onValueChange = { input ->
                                        ageText = input.filter { it.isDigit() }.take(3)
                                        errorMessage = null
                                    },
                                    placeholder = { Text("Örn: 24", color = OutlineColor, fontSize = 14.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Cinsiyet", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    genderOptions.forEach { g ->
                                        val selected = selectedGender == g
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedGender = g },
                                            label = { Text(g, fontSize = 11.sp) },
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
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Uzmanlık Alanı", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    specialties.forEach { sp ->
                                        val selected = selectedSpecialty == sp
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedSpecialty = sp },
                                            label = { Text(sp, fontSize = 11.sp) },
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

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Hastane / Kurum Adı", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                OutlinedTextField(
                                    value = hospitalName,
                                    onValueChange = {
                                        hospitalName = it
                                        errorMessage = null
                                    },
                                    placeholder = { Text("Örn: Burdur Devlet Hastanesi", color = OutlineColor, fontSize = 14.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Diploma / ÇKYS Tescil No", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                OutlinedTextField(
                                    value = licenseNo,
                                    onValueChange = { input ->
                                        licenseNo = input.filter { it.isDigit() }.take(10)
                                        errorMessage = null
                                    },
                                    placeholder = { Text("Örn: 123456", color = OutlineColor, fontSize = 14.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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
                    }
                }

                // 2. Hesap Güvenliği Kartı
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "2. Hesap Güvenliği",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = "E-Posta Adresi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                            OutlinedTextField(
                                value = email,
                                onValueChange = {
                                    email = it
                                    errorMessage = null
                                },
                                placeholder = {
                                    Text(
                                        if (selectedRole == "patient") "ornek@mail.com" else "hekim@hastane.gov.tr",
                                        color = OutlineColor,
                                        fontSize = 14.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = "Şifre (En az 6 karakter)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    errorMessage = null
                                },
                                placeholder = { Text("••••••••", color = OutlineColor, fontSize = 14.sp) },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        EyeToggleIcon(
                                            visible = passwordVisible,
                                            tint = OnSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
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

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = "Şifre Tekrarı", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    errorMessage = null
                                },
                                placeholder = { Text("••••••••", color = OutlineColor, fontSize = 14.sp) },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = acceptedTerms,
                                onCheckedChange = {
                                    acceptedTerms = it
                                    errorMessage = null
                                },
                                colors = CheckboxDefaults.colors(checkedColor = PrimaryNavy)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Dermaİz'in kesin tıbbi tanı koymadığını, ön değerlendirme ve triyaj destek sistemi olduğunu okudum.",
                                fontSize = 11.sp,
                                color = OnSurfaceVariant
                            )
                        }

                        if (errorMessage != null) {
                            Surface(
                                color = ErrorContainerBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = errorMessage!!, color = OnErrorContainer, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                            }
                        }
                        if (successMessage != null) {
                            Surface(
                                color = SuccessBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = successMessage!!, color = SuccessColor, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                            }
                        }

                        Button(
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
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                            } else {
                                Text(text = "Kayıt Ol", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }

                TextButton(onClick = onNavigateBackToLogin) {
                    Text(text = "Zaten hesabınız var mı? Giriş yapın", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SecondaryAzure)
                }
            }
        }
    }
}
