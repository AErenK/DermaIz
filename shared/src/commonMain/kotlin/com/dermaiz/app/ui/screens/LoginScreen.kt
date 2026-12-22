package com.dermaiz.app.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import dermaiz.shared.generated.resources.Res
import dermaiz.shared.generated.resources.dermaiz_logo
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.compose.resources.painterResource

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
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetStatus by remember { mutableStateOf<String?>(null) }
    var isResetting by remember { mutableStateOf(false) }

    var selectedRole by remember { mutableStateOf("patient") }
    var sheetAppeared by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = LocalIsDarkTheme.current

    val sessionStatus by Supabase.client.auth.sessionStatus.collectAsState()

    // Ambient Hero Animations
    val infinite = rememberInfiniteTransition(label = "loginHeroAnim")
    val orbDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDrift"
    )
    val logoFloatY by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoFloatY"
    )

    val sheetOffsetY by animateFloatAsState(
        targetValue = if (sheetAppeared) 0f else 84f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sheetOffsetY"
    )
    val sheetAlpha by animateFloatAsState(
        targetValue = if (sheetAppeared) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "sheetAlpha"
    )

    LaunchedEffect(Unit) {
        sheetAppeared = true
    }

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

    val sheetBg = if (isDark) Color(0xFF0F172A) else Color.White
    val fieldContainerColor = if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFF4F6FA)
    val fieldBorderColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.05f)
    val switcherBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
    val heroColors = if (isDark) {
        listOf(Color(0xFF05122A), Color(0xFF092A58), Color(0xFF0C4A6E))
    } else {
        listOf(Color(0xFF0254AA), Color(0xFF0284C7), Color(0xFF0EA5E9))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(heroColors))
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                })
            }
    ) {
        // Animated Decorative Hero Orbs & Rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = if (isDark) 0.06f else 0.12f),
                radius = size.width * 0.34f,
                center = Offset(
                    x = size.width * (0.86f + 0.05f * orbDrift),
                    y = size.height * (0.08f + 0.03f * orbDrift)
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.15f),
                radius = size.width * 0.24f,
                center = Offset(
                    x = size.width * (0.90f - 0.04f * orbDrift),
                    y = size.height * (0.20f - 0.025f * orbDrift)
                ),
                style = Stroke(width = 3f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * (0.16f + 0.03f * orbDrift)),
                    radius = size.width * 0.35f
                ),
                radius = size.width * 0.35f,
                center = Offset(size.width * 0.18f, size.height * (0.16f + 0.03f * orbDrift))
            )
        }

        // Solid bottom fill matching sheet so overscroll never flashes blue
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(220.dp)
                .background(sheetBg)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            val minViewportHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .heightIn(min = minViewportHeight),
                verticalArrangement = Arrangement.Bottom
            ) {
                // Top Brand Hero
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 20.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Brand Row + AI Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer { translationY = logoFloatY.dp.toPx() }
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.dermaiz_logo),
                                contentDescription = "Dermaİz logosu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Dermaİz",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                                color = Color.White
                            )
                            Text(
                                text = "Klinik Teletriyaj",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.80f)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF7DD3FC))
                                )
                                Text(
                                    text = "19 Sınıf • v5 AI",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Dynamic Role-based Headline
                    AnimatedContent(
                        targetState = selectedRole,
                        transitionSpec = {
                            (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 5 })
                                .togetherWith(fadeOut(tween(160)))
                        },
                        label = "heroHeadline"
                    ) { role ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (role == "patient") {
                                    "Cilt sağlığınız için\nakıllı ön değerlendirme."
                                } else {
                                    "Klinik triyaj ve vaka\nyönetimine hızla ulaşın."
                                },
                                fontSize = 25.sp,
                                lineHeight = 31.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                color = Color.White
                            )
                            Text(
                                text = if (role == "patient") {
                                    "Fotoğraf yükleyin, saniyeler içinde risk analizi alın."
                                } else {
                                    "Öncelikli vakaları inceleyin ve değerlendirme paylaşın."
                                },
                                fontSize = 13.5.sp,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }
                    }
                }

                // Overlapping Modern Bottom Sheet
                Surface(
                    shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
                    color = sheetBg,
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = sheetOffsetY
                            alpha = sheetAlpha
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp)
                            .padding(top = 26.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Centered Title & Register Link
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Giriş Yap",
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                color = if (isDark) Color.White else PrimaryNavy
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Hesabınız yok mu?",
                                    fontSize = 13.5.sp,
                                    color = OnSurfaceVariant
                                )
                                Text(
                                    text = "Yeni Hesap Oluştur",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SecondaryAzure,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onNavigateToRegister)
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Animated Pill Role Switcher with Icons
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
                                label = "roleThumb"
                            )

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White,
                                shadowElevation = if (isDark) 6.dp else 3.dp,
                                modifier = Modifier
                                    .offset(x = thumbOffset)
                                    .width(segmentWidth)
                                    .fillMaxHeight()
                            ) {}

                            Row(modifier = Modifier.fillMaxSize()) {
                                val patientActive = selectedRole == "patient"
                                val doctorActive = selectedRole == "doctor"
                                val patientColor by animateColorAsState(
                                    if (patientActive) (if (isDark) Color.White else PrimaryNavy) else OnSurfaceVariant,
                                    label = "pColor"
                                )
                                val doctorColor by animateColorAsState(
                                    if (doctorActive) (if (isDark) Color.White else PrimaryNavy) else OnSurfaceVariant,
                                    label = "dColor"
                                )

                                Row(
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
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LoginPersonIcon(tint = patientColor, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Hasta Girişi",
                                        fontSize = 13.5.sp,
                                        fontWeight = if (patientActive) FontWeight.SemiBold else FontWeight.Medium,
                                        color = patientColor
                                    )
                                }

                                Row(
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
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LoginStethoscopeIcon(tint = doctorColor, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Hekim Girişi",
                                        fontSize = 13.5.sp,
                                        fontWeight = if (doctorActive) FontWeight.SemiBold else FontWeight.Medium,
                                        color = doctorColor
                                    )
                                }
                            }
                        }

                        // Input Fields
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                leadingIcon = {
                                    LoginMailIcon(
                                        tint = OnSurfaceVariant.copy(alpha = 0.78f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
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
                                placeholder = {
                                    Text("Şifre", color = OnSurfaceVariant.copy(alpha = 0.65f), fontSize = 14.sp)
                                },
                                leadingIcon = {
                                    LoginLockIcon(
                                        tint = OnSurfaceVariant.copy(alpha = 0.78f),
                                        modifier = Modifier.size(18.dp)
                                    )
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

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(
                                onClick = {
                                    resetEmail = identifier
                                    resetStatus = null
                                    showForgotDialog = true
                                }
                            ) {
                                Text("Şifremi Unuttum?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
                            }
                        }

                                                // Primary Pill Gradient Sign-In Button with Spring Scale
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
                            shape = RoundedCornerShape(27.dp),
                            color = Color.Transparent,
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Giriş Yap", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        LoginArrowRightIcon(tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f), modifier = Modifier.weight(1f))
                            Text("  veya  ", fontSize = 11.5.sp, color = OnSurfaceVariant)
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f), modifier = Modifier.weight(1f))
                        }

                        // Pill Google Sign-In Button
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
                            shape = RoundedCornerShape(25.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isDark) Color.White.copy(alpha = 0.07f) else Color.White,
                                contentColor = PrimaryNavy
                            ),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            enabled = !isLoading
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(SecondaryAzure),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("G", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Google ile Devam Et", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }

                        // Clinical trust footer
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            LoginShieldCheckIcon(
                                tint = SecondaryAzure.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Güvenli Oturum • Kesin tıbbi tanı yerine geçmez",
                                fontSize = 11.sp,
                                color = OnSurfaceVariant.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { if (!isResetting) showForgotDialog = false },
            title = { Text("Şifre Sıfırlama") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Kayıtlı e-posta adresinizi girin; şifre sıfırlama bağlantısını gönderelim.",
                        fontSize = 13.sp,
                        color = OnSurfaceVariant
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        placeholder = { Text("E-Posta Adresi") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (resetStatus != null) {
                        Text(
                            text = resetStatus!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (resetStatus!!.contains("gönderildi")) SuccessColor else ErrorColor
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isResetting,
                    onClick = {
                        val clean = resetEmail.trim()
                        if (!clean.contains("@") || !clean.contains(".")) {
                            resetStatus = "Lütfen geçerli bir e-posta adresi girin."
                            return@TextButton
                        }
                        scope.launch {
                            isResetting = true
                            resetStatus = null
                            try {
                                Supabase.client.auth.resetPasswordForEmail(clean)
                                resetStatus = "Şifre sıfırlama bağlantısı $clean adresine gönderildi."
                            } catch (e: Exception) {
                                resetStatus = "Hata: ${e.message}"
                            } finally {
                                isResetting = false
                            }
                        }
                    }
                ) {
                    Text(if (isResetting) "Gönderiliyor..." else "Bağlantı Gönder", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !isResetting, onClick = { showForgotDialog = false }) {
                    Text("Kapat")
                }
            }
        )
    }
}

@Composable
private fun LoginPersonIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = tint, radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.30f))
        val path = Path().apply {
            moveTo(w * 0.16f, h * 0.88f)
            cubicTo(w * 0.16f, h * 0.56f, w * 0.84f, h * 0.56f, w * 0.84f, h * 0.88f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
private fun LoginStethoscopeIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.11f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val cup = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.24f, h * 0.42f)
            cubicTo(w * 0.24f, h * 0.68f, w * 0.64f, h * 0.68f, w * 0.64f, h * 0.42f)
            lineTo(w * 0.64f, h * 0.18f)
        }
        drawPath(cup, color = tint, style = stroke)
        val tube = Path().apply {
            moveTo(w * 0.44f, h * 0.62f)
            lineTo(w * 0.44f, h * 0.76f)
            cubicTo(w * 0.44f, h * 0.90f, w * 0.78f, h * 0.90f, w * 0.78f, h * 0.70f)
            lineTo(w * 0.78f, h * 0.58f)
        }
        drawPath(tube, color = tint, style = stroke)
        drawCircle(color = tint, radius = w * 0.10f, center = Offset(w * 0.78f, h * 0.50f), style = stroke)
    }
}

@Composable
private fun LoginMailIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.09f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.08f, h * 0.20f),
            size = Size(w * 0.84f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = stroke
        )
        val flap = Path().apply {
            moveTo(w * 0.12f, h * 0.26f)
            lineTo(w * 0.50f, h * 0.56f)
            lineTo(w * 0.88f, h * 0.26f)
        }
        drawPath(flap, color = tint, style = stroke)
    }
}

@Composable
private fun LoginLockIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.09f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.44f),
            size = Size(w * 0.64f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = stroke
        )
        val shackle = Path().apply {
            moveTo(w * 0.30f, h * 0.44f)
            lineTo(w * 0.30f, h * 0.30f)
            cubicTo(w * 0.30f, h * 0.12f, w * 0.70f, h * 0.12f, w * 0.70f, h * 0.30f)
            lineTo(w * 0.70f, h * 0.44f)
        }
        drawPath(shackle, color = tint, style = stroke)
    }
}

@Composable
private fun LoginArrowRightIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.14f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        drawLine(color = tint, start = Offset(w * 0.15f, h * 0.50f), end = Offset(w * 0.82f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
        val head = Path().apply {
            moveTo(w * 0.56f, h * 0.24f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.56f, h * 0.76f)
        }
        drawPath(head, color = tint, style = stroke)
    }
}

@Composable
private fun LoginShieldCheckIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.52f)
            cubicTo(w * 0.88f, h * 0.74f, w * 0.70f, h * 0.86f, w * 0.50f, h * 0.94f)
            cubicTo(w * 0.30f, h * 0.86f, w * 0.12f, h * 0.74f, w * 0.12f, h * 0.52f)
            lineTo(w * 0.12f, h * 0.24f)
            close()
        }
        drawPath(shield, color = tint)
        val check = Path().apply {
            moveTo(w * 0.32f, h * 0.50f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.70f, h * 0.38f)
        }
        drawPath(check, color = Color.White, style = Stroke(width = size.minDimension * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
