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
                            Text(
                                text = "Profilinizi Tamamlayın",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryNavy
                            )
                            TextButton(onClick = {
                                scope.launch {
                                    try {
                                        Supabase.client.auth.signOut()
                                    } catch (_: Exception) {
                                    }
                                    onLogout()
                                }
                            }) {
                                Text("Çıkış", color = ErrorColor, fontWeight = FontWeight.SemiBold)
                            }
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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Google hesabınız doğrulandı (${currentUser?.email.orEmpty()}). Devam etmek için rolünüzü ve şehir bilgilerinizi seçin.",
                    fontSize = 13.sp,
                    color = OnSurfaceVariant
                )

                // Rol Seçimi
                GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { selectedRole = "patient" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedRole == "patient") PrimaryNavy else Color.Transparent,
                                contentColor = if (selectedRole == "patient") Color.White else OnSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text("Hasta Hesabı", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { selectedRole = "doctor" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedRole == "doctor") PrimaryNavy else Color.Transparent,
                                contentColor = if (selectedRole == "doctor") Color.White else OnSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text("Hekim Hesabı", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (selectedRole == "doctor") {
                            Text("Unvan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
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

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                errorMessage = null
                            },
                            label = { Text("Ad Soyad") },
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

                        CityPickerField(
                            selectedCity = selectedCity,
                            onCitySelected = { selectedCity = it },
                            label = if (selectedRole == "doctor") "Görev Yaptığınız Şehir" else "Bulunduğunuz Şehir"
                        )

                        if (selectedRole == "patient") {
                            OutlinedTextField(
                                value = ageText,
                                onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
                                label = { Text("Yaş") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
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

                            Text("Cinsiyet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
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
                        } else {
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

                            OutlinedTextField(
                                value = hospitalName,
                                onValueChange = { hospitalName = it },
                                label = { Text("Hastane / Kurum Adı") },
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

                            OutlinedTextField(
                                value = licenseNo,
                                onValueChange = { licenseNo = it.filter { c -> c.isDigit() }.take(10) },
                                label = { Text("Diploma / ÇKYS Tescil No") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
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
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = acceptedTerms,
                                onCheckedChange = { acceptedTerms = it },
                                colors = CheckboxDefaults.colors(checkedColor = PrimaryNavy)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Dermaİz'in kesin tanı koymadığını, ön triyaj destek sistemi olduğunu onaylıyorum.",
                                fontSize = 11.sp,
                                color = OnSurfaceVariant
                            )
                        }

                        if (errorMessage != null) {
                            Surface(color = ErrorContainerBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(text = errorMessage!!, color = OnErrorContainer, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                            }
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                val cleanName = fullName.trim()
                                if (cleanName.length < 3) {
                                    errorMessage = "Lütfen ad ve soyadınızı giriniz."
                                    return@Button
                                }
                                if (selectedRole == "patient") {
                                    val ageVal = ageText.toIntOrNull()
                                    if (ageVal == null || ageVal < 1 || ageVal > 120) {
                                        errorMessage = "Lütfen geçerli bir yaş giriniz."
                                        return@Button
                                    }
                                } else {
                                    if (hospitalName.isBlank() || licenseNo.length < 5) {
                                        errorMessage = "Hastane adı ve en az 5 haneli tescil numarası zorunludur."
                                        return@Button
                                    }
                                }
                                if (!acceptedTerms) {
                                    errorMessage = "Devam etmek için bilgilendirme onayını işaretleyin."
                                    return@Button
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
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Kaydı Tamamla ve Devam Et", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
