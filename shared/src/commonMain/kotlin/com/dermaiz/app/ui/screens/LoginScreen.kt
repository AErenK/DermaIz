package com.dermaiz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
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
import com.dermaiz.app.network.Supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun LoginScreen(
    onNavigateToPatient: () -> Unit,
    onNavigateToDoctor: () -> Unit,
    onNavigateToCompleteProfile: () -> Unit = {},
    onNavigateToRegister: () -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var isOAuthPending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var selectedRole by remember { mutableStateOf("patient") }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val sessionStatus by Supabase.client.auth.sessionStatus.collectAsState()

    LaunchedEffect(sessionStatus, isLoading) {
        if (!isLoading && sessionStatus is SessionStatus.Authenticated) {
            isOAuthPending = false
            var user = (sessionStatus as SessionStatus.Authenticated).session.user
                ?: Supabase.client.auth.currentUserOrNull()
            var role = try { user?.userMetadata?.get("role")?.jsonPrimitive?.content } catch (_: Exception) { null }
            var city = try { user?.userMetadata?.get("city")?.jsonPrimitive?.content } catch (_: Exception) { null }

            if (role.isNullOrBlank() || city.isNullOrBlank()) {
                user = try {
                    Supabase.client.auth.retrieveUserForCurrentSession(updateSession = true)
                } catch (_: Exception) {
                    user
                }
                role = try { user?.userMetadata?.get("role")?.jsonPrimitive?.content } catch (_: Exception) { null }
                city = try { user?.userMetadata?.get("city")?.jsonPrimitive?.content } catch (_: Exception) { null }
            }

            when {
                role.isNullOrBlank() || city.isNullOrBlank() -> onNavigateToCompleteProfile()
                role == "doctor" -> onNavigateToDoctor()
                else -> onNavigateToPatient()
            }
        }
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
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PrimaryNavy),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MedicalCrossIcon(tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Text("Dermaİz", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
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
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Klinik Teletriyaj Portalı", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                    Text("Dermatoloji ön değerlendirme ve vaka yönetimi", fontSize = 13.sp, color = OnSurfaceVariant)
                }

                GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            onClick = { focusManager.clearFocus(); errorMessage = null; infoMessage = null; selectedRole = "patient" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedRole == "patient") PrimaryNavy else Color.Transparent,
                                contentColor = if (selectedRole == "patient") Color.White else OnSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) { Text("Hasta Girişi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }

                        Button(
                            onClick = { focusManager.clearFocus(); errorMessage = null; infoMessage = null; selectedRole = "doctor" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedRole == "doctor") PrimaryNavy else Color.Transparent,
                                contentColor = if (selectedRole == "doctor") Color.White else OnSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) { Text("Hekim Girişi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = { identifier = it; errorMessage = null; infoMessage = null },
                            label = { Text(if (selectedRole == "patient") "E-Posta Adresi" else "Kurum E-Postası") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceBg, unfocusedContainerColor = SurfaceBg,
                                focusedBorderColor = SecondaryAzure, unfocusedBorderColor = BorderSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; errorMessage = null },
                            label = { Text("Şifre") },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    EyeToggleIcon(visible = passwordVisible, tint = OnSurfaceVariant, modifier = Modifier.size(20.dp))
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceBg, unfocusedContainerColor = SurfaceBg,
                                focusedBorderColor = SecondaryAzure, unfocusedBorderColor = BorderSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (infoMessage != null) {
                            Surface(color = SuccessBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(infoMessage!!, color = SuccessColor, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                            }
                        }
                        if (errorMessage != null) {
                            Surface(color = ErrorContainerBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(errorMessage!!, color = OnErrorContainer, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                            }
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus(); keyboardController?.hide()
                                scope.launch {
                                    val cleanEmail = identifier.trim()
                                    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                                        errorMessage = "Lütfen geçerli bir e-posta adresi giriniz."; return@launch
                                    }
                                    if (password.length < 6) {
                                        errorMessage = "Şifreniz en az 6 karakter olmalıdır."; return@launch
                                    }
                                    isLoading = true; errorMessage = null; infoMessage = null
                                    try {
                                        Supabase.client.auth.signInWith(Email) { email = cleanEmail; this.password = password }
                                        val userRole = try {
                                            Supabase.client.auth.currentUserOrNull()?.userMetadata?.get("role")?.jsonPrimitive?.content
                                        } catch (_: Exception) { null }
                                        if (userRole != null && userRole != selectedRole) {
                                            Supabase.client.auth.signOut()
                                            val expectedTab = if (userRole == "doctor") "Hekim Girişi" else "Hasta Girişi"
                                            errorMessage = "Bu hesap '$expectedTab' rolüne kayıtlı. Lütfen doğru sekmeyi seçin."
                                            return@launch
                                        }
                                        if (userRole == "doctor") onNavigateToDoctor() else onNavigateToPatient()
                                    } catch (e: Exception) {
                                        errorMessage = "Giriş hatası: ${e.message}"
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
                            if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                            else Text("Giriş Yap", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = BorderSubtle, modifier = Modifier.weight(1f))
                            Text("  veya  ", fontSize = 11.sp, color = OnSurfaceVariant)
                            HorizontalDivider(color = BorderSubtle, modifier = Modifier.weight(1f))
                        }

                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus(); keyboardController?.hide(); errorMessage = null
                                scope.launch {
                                    isOAuthPending = true
                                    try {
                                        Supabase.client.auth.signInWith(Google)
                                    } catch (e: Exception) {
                                        isOAuthPending = false
                                        errorMessage = "Google girişi başlatılamadı: ${e.message}"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceContainerLowest, contentColor = PrimaryNavy),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            enabled = !isLoading
                        ) {
                            Text("G  Google ile Devam Et", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Hesabınız yok mu?", fontSize = 13.sp, color = OnSurfaceVariant)
                    TextButton(onClick = onNavigateToRegister) {
                        Text("Yeni Hesap Oluştur", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SecondaryAzure)
                    }
                }
            }
        }
    }
}
