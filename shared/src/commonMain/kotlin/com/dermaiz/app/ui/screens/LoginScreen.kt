package com.dermaiz.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
    var isLoading by remember { mutableStateOf(false) }
    var isOAuthPending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var selectedRole by remember { mutableStateOf("patient") }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = LocalIsDarkTheme.current

    val sessionStatus by Supabase.client.auth.sessionStatus.collectAsState()

    val infinite = rememberInfiniteTransition(label = "loginHalo")
    val haloScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )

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

    val fieldContainerColor = if (isDark) Color.White.copy(alpha = 0.065f) else Color.White.copy(alpha = 0.92f)
    val fieldBorderColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.09f)

    GlassBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    })
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 22.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Brand Emblem & Wordmark
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .padding(top = 20.dp)
                        .dermaAppear(delayMillis = 40)
                ) {
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .graphicsLayer {
                                    scaleX = haloScale
                                    scaleY = haloScale
                                }
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF38BDF8).copy(alpha = if (isDark) 0.34f else 0.28f),
                                            Color.Transparent
                                        )
                                    ),
                                    shape = CircleShape
                                )
                        )

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                width = 1.2.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.10f))
                                )
                            ),
                            shadowElevation = 18.dp,
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0EA5E9), Color(0xFF0266C7))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                MedicalCrossIcon(tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }
                    }

                    // Model pill badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SecondaryAzure.copy(alpha = if (isDark) 0.14f else 0.10f),
                        border = BorderStroke(0.75.dp, SecondaryAzure.copy(alpha = 0.26f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(SecondaryAzure)
                            )
                            Text(
                                text = "13 Sınıf • Hibrit Ensemble AI",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.3.sp,
                                color = SecondaryAzure
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Dermaİz",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp,
                            color = PrimaryNavy
                        )
                        Text(
                            text = "Klinik Teletriyaj & Ön Değerlendirme",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = OnSurfaceVariant
                        )
                    }
                }

                // Liquid Glass Spring-Sliding Role Switcher
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f))
                        .padding(4.dp)
                        .dermaAppear(delayMillis = 120)
                ) {
                    val segmentWidth = maxWidth / 2
                    val thumbOffset by animateDpAsState(
                        targetValue = if (selectedRole == "patient") 0.dp else segmentWidth,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "roleThumb"
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White,
                        border = BorderStroke(
                            0.75.dp,
                            if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.06f)
                        ),
                        shadowElevation = if (isDark) 6.dp else 3.dp,
                        modifier = Modifier
                            .offset(x = thumbOffset)
                            .width(segmentWidth)
                            .fillMaxHeight()
                    ) {}

                    Row(modifier = Modifier.fillMaxSize()) {
                        val patientActive = selectedRole == "patient"
                        val doctorActive = selectedRole == "doctor"
                        val patientText by animateColorAsState(
                            if (patientActive) (if (isDark) Color.White else PrimaryNavy) else OnSurfaceVariant,
                            label = "pColor"
                        )
                        val doctorText by animateColorAsState(
                            if (doctorActive) (if (isDark) Color.White else PrimaryNavy) else OnSurfaceVariant,
                            label = "dColor"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    focusManager.clearFocus()
                                    errorMessage = null
                                    infoMessage = null
                                    selectedRole = "patient"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Hasta Girişi",
                                fontSize = 13.5.sp,
                                fontWeight = if (patientActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = patientText
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    focusManager.clearFocus()
                                    errorMessage = null
                                    infoMessage = null
                                    selectedRole = "doctor"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Hekim Girişi",
                                fontSize = 13.5.sp,
                                fontWeight = if (doctorActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = doctorText
                            )
                        }
                    }
                }

                // Frosted Glass Auth Card
                GlassCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .dermaAppear(delayMillis = 200)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(15.dp)
                    ) {
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = { identifier = it; errorMessage = null; infoMessage = null },
                            placeholder = {
                                Text(
                                    if (selectedRole == "patient") "E-Posta Adresi" else "Kurum E-Postası",
                                    color = OnSurfaceVariant.copy(alpha = 0.65f),
                                    fontSize = 14.sp
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            shape = RoundedCornerShape(15.dp),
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
                            placeholder = {
                                Text("Şifre", color = OnSurfaceVariant.copy(alpha = 0.65f), fontSize = 14.sp)
                            },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    EyeToggleIcon(visible = passwordVisible, tint = SecondaryAzure, modifier = Modifier.size(20.dp))
                                }
                            },
                            shape = RoundedCornerShape(15.dp),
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

                        AnimatedVisibility(
                            visible = infoMessage != null,
                            enter = fadeIn() + slideInVertically(),
                            exit = fadeOut()
                        ) {
                            Surface(color = SuccessBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(infoMessage.orEmpty(), color = SuccessColor, fontSize = 12.sp, modifier = Modifier.padding(11.dp))
                            }
                        }

                        AnimatedVisibility(
                            visible = errorMessage != null,
                            enter = fadeIn() + slideInVertically(),
                            exit = fadeOut()
                        ) {
                            Surface(
                                color = ErrorContainerBg.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.75.dp, ErrorColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(errorMessage.orEmpty(), color = OnErrorContainer, fontSize = 12.sp, modifier = Modifier.padding(11.dp))
                            }
                        }

                        // Primary Gradient Sign-In Button with Spring Scale
                        val loginInteraction = remember { MutableInteractionSource() }
                        val loginPressed by loginInteraction.collectIsPressedAsState()
                        val loginScale by animateFloatAsState(
                            targetValue = if (loginPressed) 0.965f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "loginScale"
                        )

                        Surface(
                            onClick = {
                                if (isLoading) return@Surface
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                scope.launch {
                                    val cleanEmail = identifier.trim()
                                    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                                        errorMessage = "Lütfen geçerli bir e-posta adresi giriniz."
                                        return@launch
                                    }
                                    if (password.length < 6) {
                                        errorMessage = "Şifreniz en az 6 karakter olmalıdır."
                                        return@launch
                                    }
                                    isLoading = true
                                    errorMessage = null
                                    infoMessage = null
                                    try {
                                        Supabase.client.auth.signInWith(Email) {
                                            email = cleanEmail
                                            this.password = password
                                        }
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
                            interactionSource = loginInteraction,
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .graphicsLayer {
                                    scaleX = loginScale
                                    scaleY = loginScale
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0EA5E9), Color(0xFF0270CC))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                                } else {
                                    Text("Giriş Yap", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f), modifier = Modifier.weight(1f))
                            Text("  veya  ", fontSize = 11.5.sp, color = OnSurfaceVariant)
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f), modifier = Modifier.weight(1f))
                        }

                        // Frosted Google Sign-In Button
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                errorMessage = null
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
                            shape = RoundedCornerShape(15.dp),
                            border = BorderStroke(1.dp, fieldBorderColor),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.85f),
                                contentColor = PrimaryNavy
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            enabled = !isLoading
                        ) {
                            Text("G", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = SecondaryAzure)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Google ile Devam Et", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Register prompt
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.dermaAppear(delayMillis = 280)
                ) {
                    Text("Hesabınız yok mu?", fontSize = 13.5.sp, color = OnSurfaceVariant)
                    TextButton(onClick = onNavigateToRegister) {
                        Text("Yeni Hesap Oluştur", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
                    }
                }

                // Clinical trust footer
                Text(
                    text = "Güvenli Oturum • Kesin tıbbi tanı yerine geçmez",
                    fontSize = 11.sp,
                    color = OnSurfaceVariant.copy(alpha = 0.78f),
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .dermaAppear(delayMillis = 340)
                )
            }
        }
    }
}
