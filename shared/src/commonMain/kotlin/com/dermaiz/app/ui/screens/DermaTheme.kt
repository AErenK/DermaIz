package com.dermaiz.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay

private val LightSurfaceBg = Color(0xFFF3F6FB)
private val LightPrimaryNavy = Color(0xFF0F172A)
private val LightSecondaryAzure = Color(0xFF0284C7)
private val LightSurfaceLowest = Color(0xFFFFFFFF)
private val LightSurfaceLow = Color(0xFFF1F5F9)
private val LightSurfaceHigh = Color(0xFFE0F2FE)
private val LightBorderSubtle = Color(0xFFE2E8F0)
private val LightOnSurfaceVariant = Color(0xFF475569)
private val LightOutlineColor = Color(0xFF94A3B8)
private val LightErrorContainerBg = Color(0xFFFEE2E2)
private val LightOnErrorContainer = Color(0xFF991B1B)
private val LightErrorColor = Color(0xFFDC2626)

enum class DermaThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu")
}

val LocalDermaThemeMode = compositionLocalOf { mutableStateOf(DermaThemeMode.SYSTEM) }
val LocalIsDarkTheme = compositionLocalOf { false }

val SurfaceBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF090F1A) else LightSurfaceBg

val PrimaryNavy: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFF1F5F9) else LightPrimaryNavy

val ButtonNavy: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF0284C7) else LightPrimaryNavy

val SecondaryAzure: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF38BDF8) else LightSecondaryAzure

val SurfaceContainerLowest: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF111827) else LightSurfaceLowest

val SurfaceContainerLow: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF1E293B) else LightSurfaceLow

val SurfaceContainerHigh: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF0C4A6E) else LightSurfaceHigh

val BorderSubtle: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF334155) else LightBorderSubtle

val OnSurfaceVariant: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFCBD5E1) else LightOnSurfaceVariant

val OutlineColor: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF64748B) else LightOutlineColor

val ErrorContainerBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF7F1D1D) else LightErrorContainerBg

val OnErrorContainer: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFFEE2E2) else LightOnErrorContainer

val ErrorColor: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFF87171) else LightErrorColor

val SuccessColor: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF4ADE80) else Color(0xFF15803D)

val SuccessBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF14532D) else Color(0xFFDCFCE7)

val WarningColor: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFFBBF24) else Color(0xFFB45309)

val WarningBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF78350F) else Color(0xFFFEF3C7)

val GlassSurfaceColor: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF111827).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.78f)

val GlassPillColor: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF1E293B).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.86f)

val GlassBorderBrush: Brush
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) {
        Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.05f))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f), Color(0xFFCBD5E1).copy(alpha = 0.55f))
        )
    }

val TURKISH_CITIES = listOf(
    "Adana", "Adıyaman", "Afyonkarahisar", "Ağrı", "Aksaray", "Amasya", "Ankara", "Antalya",
    "Ardahan", "Artvin", "Aydın", "Balıkesir", "Bartın", "Batman", "Bayburt", "Bilecik",
    "Bingöl", "Bitlis", "Bolu", "Burdur", "Bursa", "Çanakkale", "Çankırı", "Çorum",
    "Denizli", "Diyarbakır", "Düzce", "Edirne", "Elazığ", "Erzincan", "Erzurum", "Eskişehir",
    "Gaziantep", "Giresun", "Gümüşhane", "Hakkâri", "Hatay", "Iğdır", "Isparta", "İstanbul",
    "İzmir", "Kahramanmaraş", "Karabük", "Karaman", "Kars", "Kastamonu", "Kayseri", "Kilis",
    "Kırıkkale", "Kırklareli", "Kırşehir", "Kocaeli", "Konya", "Kütahya", "Malatya", "Manisa",
    "Mardin", "Mersin", "Muğla", "Muş", "Nevşehir", "Niğde", "Ordu", "Osmaniye",
    "Rize", "Sakarya", "Samsun", "Şanlıurfa", "Siirt", "Sinop", "Şırnak", "Sivas",
    "Tekirdağ", "Tokat", "Trabzon", "Tunceli", "Uşak", "Van", "Yalova", "Yozgat", "Zonguldak"
)

private val DermaLightColorScheme = lightColorScheme(
    primary = LightPrimaryNavy,
    onPrimary = Color.White,
    secondary = LightSecondaryAzure,
    onSecondary = Color.White,
    background = LightSurfaceBg,
    onBackground = LightPrimaryNavy,
    surface = LightSurfaceLowest,
    onSurface = LightPrimaryNavy,
    surfaceVariant = LightSurfaceLow,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutlineColor,
    error = LightErrorColor,
    onError = Color.White,
    errorContainer = LightErrorContainerBg,
    onErrorContainer = LightOnErrorContainer
)

private val DermaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF0F172A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = Color(0xFF090F1A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF64748B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

@Composable
fun DermaTheme(
    themeModeState: MutableState<DermaThemeMode> = remember { mutableStateOf(DermaThemeMode.SYSTEM) },
    content: @Composable () -> Unit
) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val isDark = when (themeModeState.value) {
        DermaThemeMode.SYSTEM -> systemDark
        DermaThemeMode.LIGHT -> false
        DermaThemeMode.DARK -> true
    }
    CompositionLocalProvider(
        LocalDermaThemeMode provides themeModeState,
        LocalIsDarkTheme provides isDark
    ) {
        MaterialTheme(
            colorScheme = if (isDark) DermaDarkColorScheme else DermaLightColorScheme,
            content = content
        )
    }
}

@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val infinite = rememberInfiniteTransition(label = "glassBackdrop")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDrift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF070B14), Color(0xFF0C1322), Color(0xFF0F182A))
                    } else {
                        listOf(Color(0xFFEEF4FC), Color(0xFFF6F8FC), Color(0xFFF1F5FB))
                    }
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topCenter = Offset(
                x = size.width * (0.84f + 0.06f * drift),
                y = size.height * (0.08f + 0.04f * drift)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF0EA5E9).copy(alpha = 0.24f) else Color(0xFF7DD3FC).copy(alpha = 0.36f),
                        Color.Transparent
                    ),
                    center = topCenter,
                    radius = size.width * (0.66f + 0.05f * drift)
                ),
                center = topCenter,
                radius = size.width * (0.66f + 0.05f * drift)
            )

            val bottomCenter = Offset(
                x = size.width * (0.14f - 0.05f * drift),
                y = size.height * (0.80f - 0.04f * drift)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF6366F1).copy(alpha = 0.20f) else Color(0xFFC7D2FE).copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = bottomCenter,
                    radius = size.width * (0.62f - 0.04f * drift)
                ),
                center = bottomCenter,
                radius = size.width * (0.62f - 0.04f * drift)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    tint: Color = GlassSurfaceColor,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.975f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "cardPressScale"
        )
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            color = tint,
            shape = shape,
            border = BorderStroke(1.dp, GlassBorderBrush),
            shadowElevation = if (isPressed) 2.dp else 8.dp,
            modifier = modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            content = content
        )
    } else {
        Surface(
            color = tint,
            shape = shape,
            border = BorderStroke(1.dp, GlassBorderBrush),
            shadowElevation = 6.dp,
            modifier = modifier,
            content = content
        )
    }
}

// ==========================================================================
// Reusable Compose Motion & Micro-Interaction Helpers
// ==========================================================================

fun Modifier.dermaAppear(delayMillis: Int = 0): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "appearAlpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 28f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "appearY"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.985f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "appearScale"
    )
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = offsetY
        this.scaleX = scale
        this.scaleY = scale
    }
}

fun Modifier.dermaShimmer(): Modifier = composed {
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val progress by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    this.drawWithContent {
        drawContent()
        val width = size.width
        val shimmerBrush = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.24f), Color.Transparent),
            start = Offset(width * (progress - 0.35f), 0f),
            end = Offset(width * (progress + 0.35f), size.height)
        )
        drawRect(brush = shimmerBrush)
    }
}

@Composable
fun DermaPriorityPill(
    priority: String,
    modifier: Modifier = Modifier
) {
    val isHigh = priority == "Yüksek"
    val isMedium = priority == "Orta"
    val fg = when {
        isHigh -> ErrorColor
        isMedium -> WarningColor
        else -> SuccessColor
    }
    val bg = fg.copy(alpha = 0.14f)

    val infinite = rememberInfiniteTransition(label = "priorityPulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isHigh) 1.38f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.75.dp, fg.copy(alpha = 0.26f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                        alpha = if (isHigh) (1.2f - (pulse - 1f)) else 1f
                    }
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = priority,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
fun CityPickerField(
    selectedCity: String,
    onCitySelected: (String) -> Unit,
    label: String = "Şehir",
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    val isDarkCity = LocalIsDarkTheme.current
    Surface(
        onClick = { showDialog = true },
        color = if (isDarkCity) Color.White.copy(alpha = 0.07f) else Color(0xFFF4F6FA),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isDarkCity) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.05f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = label, fontSize = 11.sp, color = OnSurfaceVariant)
                Text(
                    text = selectedCity.ifBlank { "Şehir seçiniz" },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryNavy
                )
            }
            Text("Değiştir", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SecondaryAzure)
        }
    }

    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            GlassCard(cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Şehir Seçin", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Şehir ara...", fontSize = 13.sp, color = OutlineColor) },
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
                    val filtered = remember(search) {
                        val q = search.trim().lowercase()
                        if (q.isEmpty()) TURKISH_CITIES
                        else TURKISH_CITIES.filter { it.lowercase().contains(q) }
                    }
                    LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                        items(filtered) { city ->
                            val isSelected = city == selectedCity
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) SurfaceContainerHigh else Color.Transparent)
                                    .clickable {
                                        onCitySelected(city)
                                        showDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = city,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = PrimaryNavy
                                )
                                if (isSelected) {
                                    Text("Seçili", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SecondaryAzure)
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = { showDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Kapat", color = SecondaryAzure, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

data class PatientClassExplanation(
    val title: String,
    val plainExplanation: String,
    val whatToWatchFor: String
)

fun patientFriendlyClassInfo(code: String?): PatientClassExplanation {
    return when (code?.lowercase()?.trim()) {
        "nv" -> PatientClassExplanation(
            title = "Sıradan Ben Benzeri Görünüm",
            plainExplanation = "Gönderdiğiniz görüntü, genellikle zararsız olan sıradan cilt benlerine benzemektedir. Sivilce veya iltihaplı bir yapı değil, pigmentli bir ben görünümüdür.",
            whatToWatchFor = "Çoğu zaman risk taşımaz; ancak son aylarda hızla büyüdüyse, rengi koyulaştıysa veya kanama yapıyorsa cildiye doktoruna gösterilmelidir."
        )
        "bkl" -> PatientClassExplanation(
            title = "İyi Huylu Cilt Lekesi / Kabuklu Oluşum",
            plainExplanation = "Görüntü, genellikle güneş lekesi veya zararsız yüzeysel cilt kalınlaşması (seboreik keratoz gibi) türündeki iyi huylu lekelere benzemektedir. Sivilce değildir.",
            whatToWatchFor = "Tek başına tehlikeli değildir; fakat kanama, ağrı veya şekil değişimi varsa hekim muayenesi ile netleştirilmesi gerekir."
        )
        "df" -> PatientClassExplanation(
            title = "İyi Huylu Küçük Cilt Sertliği",
            plainExplanation = "Görüntü, çoğu zaman küçük bir cilt tahrişi veya böcek ısırığı sonrası kalabilen zararsız, sertçe cilt kabarıklığına benzemektedir.",
            whatToWatchFor = "Genellikle tedavi gerektirmez; ancak büyür veya ağrı yaparsa dermatoloji kontrolü önerilir."
        )
        "vasc" -> PatientClassExplanation(
            title = "Damar Kaynaklı Kırmızı Cilt Lekesi",
            plainExplanation = "Görüntü, kılcal damarların cilt yüzeyinde toplanmasıyla oluşan kırmızı/mor renkli iyi huylu damar benlerine (anjiyom gibi) benzemektedir.",
            whatToWatchFor = "Çarpma sonucu kolayca kanıyorsa veya hızla büyüyorsa doktora görünmeniz iyi olur."
        )
        "akiec" -> PatientClassExplanation(
            title = "Güneş Hasarına Bağlı Pürüzlü Cilt Lekesi",
            plainExplanation = "Görüntü, uzun süre güneşe maruz kalan bölgelerde çıkan, pullu veya pürüzlü cilt lekelerine benzemektedir. İleride risk oluşturabileceği için erken kontrol önemlidir.",
            whatToWatchFor = "Yakın dönemde bir Dermatoloji (Cildiye) uzmanının değerlendirmesi önerilir."
        )
        "bcc" -> PatientClassExplanation(
            title = "Uzman İncelemesi Gerektiren Şüpheli Oluşum",
            plainExplanation = "Görüntü, iyileşmeyen küçük yara veya parlak kabarıklık şeklinde görülebilen ve mutlaka cildiye doktorunun incelemesi gereken bir cilt lezyonuna benzemektedir.",
            whatToWatchFor = "Bu bir kesin tanı değildir; ancak erken muayene çok önemli olduğu için gecikmeden Dermatoloji polikliniğine başvurmanız önerilir."
        )
        "mel" -> PatientClassExplanation(
            title = "Öncelikli Kontrol Gerektiren Riskli Ben / Leke Şüphesi",
            plainExplanation = "Görüntü, renk ve sınır yapısı açısından cildiye uzmanı tarafından öncelikli olarak görülmesi gereken riskli bir cilt lekesine benzemektedir.",
            whatToWatchFor = "Kesin tanı yalnızca doktor muayenesiyle konur; en kısa sürede Dermatoloji uzmanına muayene olmanız önerilir."
        )
        "acne" -> PatientClassExplanation(
            title = "Akne / Sivilce Benzeri Görünüm",
            plainExplanation = "Görüntü, kıl kökü ve yağ bezi kaynaklı iltihaplı sivilce veya komedon (akne) görünümüne benzemektedir.",
            whatToWatchFor = "Sıkma veya tahriş etmekten kaçının; yaygın, ağrılı veya iz bırakan aknelerde dermatoloji desteği alabilirsiniz."
        )
        "eczema" -> PatientClassExplanation(
            title = "Egzama / Tahriş Benzeri Cilt Bulgusu",
            plainExplanation = "Görüntü, kızarıklık, kuruluk veya kaşıntı ile seyreden egzama (dermatit) grubu yüzeysel cilt hassasiyetine benzemektedir.",
            whatToWatchFor = "Şiddetli kaşıntı, sulanma veya yayılma varsa uygun nemlendirici ve tedavi planı için hekim muayenesi önerilir."
        )
        "infectious" -> PatientClassExplanation(
            title = "Enfeksiyöz / Mantar Benzeri Cilt Bulgusu",
            plainExplanation = "Görüntü, mantar veya yüzeysel bakteri/virüs kaynaklı bulaşıcı olabilen bir cilt reaksiyonuna benzemektedir.",
            whatToWatchFor = "Ortak havlu/kişisel eşya kullanımından kaçının; doğru krem veya tedavi için cildiye muayenesi önemlidir."
        )
        "psoriasis" -> PatientClassExplanation(
            title = "Sedef / Pullu Plak Benzeri Cilt Görünümü",
            plainExplanation = "Görüntü, sınırları belirgin kızarıklık ve gümüşi/beyaz kepeklenme ile görülebilen sedef (psoriasis) benzeri plaklara benzemektedir.",
            whatToWatchFor = "Kronik ve tekrarlayıcı olabildiğinden, uzun süreli bakım planı için dermatoloji uzmanına danışmanız önerilir."
        )
        "warts" -> PatientClassExplanation(
            title = "Siğil (Verruka) Benzeri Cilt Oluşumu",
            plainExplanation = "Görüntü, genellikle iyi huylu olup viral kökenli olabilen pürüzlü yüzeyli siğil (verruka) görünümüne benzemektedir.",
            whatToWatchFor = "Koparmayın veya kesmeyin; yayılma ya da ağrı varsa dermatoloji polikliniğinde uygun yöntemle tedavi edilebilir."
        )
        "normal" -> PatientClassExplanation(
            title = "Belirgin Lezyon Saptanmayan Normal Cilt",
            plainExplanation = "Gönderdiğiniz görüntüde belirgin bir tümöral veya iltihaplı cilt lezyonu bulgusu ön plana çıkmamıştır.",
            whatToWatchFor = "Fotoğraf uzak/bulanık ise lezyonu daha yakından çekebilir veya şikâyetiniz sürüyorsa hekim görüşü alabilirsiniz."
        )
        "scc" -> PatientClassExplanation(
            title = "Öncelikli İnceleme Gerektiren Şüpheli Lezyon",
            plainExplanation = "Görüntü, güneşe maruz kalan bölgelerde görülebilen ve uzman hekim tarafından gecikmeden değerlendirilmesi gereken skuamöz hücreli karsinom benzeri bir oluşuma işaret edebilir.",
            whatToWatchFor = "Kesin tanı yalnızca doktor muayenesi ile konur; özellikle büyüme, sertleşme veya kanama varsa öncelikli olarak Dermatoloji polikliniğine başvurun."
        )
        "rosacea" -> PatientClassExplanation(
            title = "Rozasea (Gül Hastalığı) Benzeri Kızarıklık",
            plainExplanation = "Görüntü, genellikle yüz bölgesinde kızarıklık, kılcal damar belirginliği veya hassasiyetle seyreden rozasea benzeri bir tabloya benzemektedir.",
            whatToWatchFor = "Güneş, sıcak içecekler ve baharatlı gıdalar tetikleyebilir; uygun bakım ve tedavi için dermatoloji görüşü alabilirsiniz."
        )
        "bullous" -> PatientClassExplanation(
            title = "Su Toplamalı (Büllöz) Cilt Bulgusu",
            plainExplanation = "Görüntü, içi sıvı dolu kabarcıklar veya soyulma ile seyredebilen büllöz bir cilt reaksiyonuna benzemektedir.",
            whatToWatchFor = "Kabarcıkları patlatmayın; yaygınlaşma, ateş, ağrı veya ağız içi tutulum varsa vakit kaybetmeden hekime başvurun."
        )
        "drug_eruption" -> PatientClassExplanation(
            title = "İlaç Reaksiyonu Benzeri Döküntü",
            plainExplanation = "Görüntü, yakın zamanda başlanan bir ilaç sonrası ortaya çıkabilen yaygın kızarıklık veya döküntüye benzemektedir.",
            whatToWatchFor = "Doktorunuza danışmadan hayati ilaçları kesmeyin; ancak nefes darlığı, yüz şişmesi veya hızla yayılma varsa acil değerlendirme gerekir."
        )
        "bites" -> PatientClassExplanation(
            title = "Böcek Isırığı / Paraziter Tahriş Benzeri Bulgu",
            plainExplanation = "Görüntü, böcek ısırığı veya yüzeysel paraziter hassasiyet sonrası gelişen kızarık/kabartılı cilt tepkisine benzemektedir.",
            whatToWatchFor = "Kaşımaktan kaçının; şiddetli şişlik, yayılan kızarıklık, ateş veya iltihap olursa hekim muayenesi önerilir."
        )
        "vitiligo" -> PatientClassExplanation(
            title = "Renk Açılması / Pigment Kaybı (Vitiligo Benzeri)",
            plainExplanation = "Görüntü, ciltte renk hücrelerinin azalmasına bağlı açık renkli leke görünümüne (vitiligo benzeri) işaret etmektedir.",
            whatToWatchFor = "Genellikle bulaşıcı değildir; güneş koruması önemlidir. Yayılma veya doğrulama için dermatoloji kontrolü önerilir."
        )
        else -> PatientClassExplanation(
            title = "Belirtilerinize Göre Ön Değerlendirme",
            plainExplanation = "Yapay zekâ görüntü analizi bu kayıt için eklenemediğinden ön değerlendirme yalnızca bildirdiğiniz şikâyet ve risk faktörlerine göre yapılmıştır.",
            whatToWatchFor = "Kaydınız hekim triyaj havuzuna iletilmiştir; şikâyetiniz devam ederse Dermatoloji muayenesi önerilir."
        )
    }
}

fun lesionClassDisplayName(code: String?): String {
    return when (code?.lowercase()?.trim()) {
        "mel" -> "Melanom Şüphesi (mel)"
        "bcc" -> "Bazal Hücreli Karsinom (bcc)"
        "akiec" -> "Aktinik Keratoz / İEK (akiec)"
        "bkl" -> "Benign Keratoz Benzeri Lezyon (bkl)"
        "df" -> "Dermatofibrom (df)"
        "nv" -> "Melanositik Nevüs / Ben (nv)"
        "vasc" -> "Vasküler Lezyon (vasc)"
        "acne" -> "Akne / Sivilce (acne)"
        "eczema" -> "Egzama / Dermatit (eczema)"
        "infectious" -> "Enfeksiyöz / Mantar Lezyonu (infectious)"
        "psoriasis" -> "Psoriasis / Sedef (psoriasis)"
        "warts" -> "Verruka / Siğil (warts)"
        "normal" -> "Normal Cilt Görünümü (normal)"
        "scc" -> "Skuamöz Hücreli Karsinom Şüphesi (scc)"
        "rosacea" -> "Rozasea / Gül Hastalığı (rosacea)"
        "bullous" -> "Büllöz Cilt Lezyonu (bullous)"
        "drug_eruption" -> "İlaç Erüpsiyonu (drug_eruption)"
        "bites" -> "Böcek Isırığı / Paraziter (bites)"
        "vitiligo" -> "Vitiligo (vitiligo)"
        else -> code ?: "Belirsiz"
    }
}

fun lesionClinicalSummary(code: String?): String {
    return when (code?.lowercase()?.trim()) {
        "mel" -> "Melanositlerden gelişen yüksek riskli pigmentli lezyon şüphesi. Erken dermoskopik muayene ve biyopsi değerlendirmesi önerilir."
        "bcc" -> "En sık görülen malign deri tümörü şüphesi. Yavaş büyür; klinik doğrulama ve öncelikli dermatoloji değerlendirmesi gerekir."
        "akiec" -> "Güneş hasarına bağlı prekanseröz/intraepitelyal lezyon grubu. Takip ve tedavi planlaması için dermatoloji muayenesi önerilir."
        "bkl" -> "Genellikle iyi huylu seboreik keratoz veya solar lentigo grubu. Ani büyüme, renk değişimi veya kanama yoksa rutin takip edilir."
        "df" -> "Dermal yerleşimli, çoğunlukla iyi huylu sert nodüler lezyon. Klinik muayene ile doğrulanır."
        "nv" -> "İyi huylu melanositik ben grubu. ABCDE kriterleri açısından değişim göstermediği sürece düzenli gözlem yeterlidir."
        "vasc" -> "Anjiyom veya hemanjiyom gibi damarsal kökenli lezyon grubu. Kanama veya hızlı büyüme durumunda değerlendirilmelidir."
        "acne" -> "Pilosebase ünite kaynaklı inflamatuar/komedonal akne bulgusu. Şiddetine göre topikal veya sistemik dermatolojik tedavi planlanır."
        "eczema" -> "Kızarıklık, kuruluk ve kaşıntı ile karakterize dermatit/egzama grubu. Tetikleyicilerden kaçınma ve bariyer onarımı önemlidir."
        "infectious" -> "Mantar, bakteriyel veya viral yüzeysel deri enfeksiyonu şüphesi. Klinik muayene ile etken hedefli tedavi önerilir."
        "psoriasis" -> "Keskin sınırlı eritemli skuamlı plaklar ile seyreden kronik inflamatuar dermatoz şüphesi."
        "warts" -> "HPV ilişkili benign epidermal proliferasyon (verruka). Yayılım ve travmaya karşı klinik değerlendirme önerilir."
        "normal" -> "Belirgin patolojik cilt lezyonu izlenmeyen sağlıklı/normal cilt görünümü. Şikâyet devam ederse yakın plan çekim önerilir."
        "scc" -> "Güneş hasarı zemininde gelişebilen invaziv/prekanseröz epitelyal malignite şüphesi. Öncelikli dermatoloji muayenesi önerilir."
        "rosacea" -> "Yüz merkezli eritem, telenjiektazi ve papülopüstüler inflamasyonla seyreden kronik rozasea tablosu şüphesi."
        "bullous" -> "İntraepidermal veya subepidermal bül oluşumuyla karakterize dermatoz şüphesi. Yaygın tutulumda erken klinik değerlendirme gerekir."
        "drug_eruption" -> "Sistemik ilaç maruziyeti sonrası gelişen kutanöz advers ilaç reaksiyonu şüphesi. Mukozal/sistemik bulgu varlığında acil değerlendirme gerekir."
        "bites" -> "Artropod ısırığı veya paraziter reaksiyonla uyumlu akut eritematöz/papüler cilt bulgusu şüphesi."
        "vitiligo" -> "Melanosit kaybına bağlı iyi sınırlı depigmente maküllerle seyreden vitiligo şüphesi."
        else -> "Kesin tanı klinik ve dermoskopik hekim muayenesi ile konur."
    }
}

@Composable
fun MedicalCrossIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val armThickness = w * 0.28f
        val armLength = w * 0.72f
        val offset = (w - armLength) / 2f
        drawRoundRect(
            color = tint,
            topLeft = Offset((w - armThickness) / 2f, offset),
            size = Size(armThickness, armLength),
            cornerRadius = CornerRadius(armThickness * 0.25f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(offset, (h - armThickness) / 2f),
            size = Size(armLength, armThickness),
            cornerRadius = CornerRadius(armThickness * 0.25f)
        )
    }
}

@Composable
fun CameraScanIcon(
    tint: Color = SecondaryAzure,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.085f
        val w = size.width
        val h = size.height
        val c = w * 0.22f
        val m = w * 0.12f

        val corners = listOf(
            listOf(Offset(m, m + c), Offset(m, m), Offset(m + c, m)),
            listOf(Offset(w - m - c, m), Offset(w - m, m), Offset(w - m, m + c)),
            listOf(Offset(m, h - m - c), Offset(m, h - m), Offset(m + c, h - m)),
            listOf(Offset(w - m - c, h - m), Offset(w - m, h - m), Offset(w - m, h - m - c))
        )
        corners.forEach { pts ->
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                lineTo(pts[1].x, pts[1].y)
                lineTo(pts[2].x, pts[2].y)
            }
            drawPath(path, color = tint, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
        }

        drawCircle(
            color = tint,
            radius = size.minDimension * 0.19f,
            style = Stroke(width = strokeWidth)
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.06f
        )
    }
}

@Composable
fun FolderHistoryIcon(
    tint: Color = OutlineColor,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.08f, cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.28f)
            lineTo(w * 0.42f, h * 0.28f)
            lineTo(w * 0.50f, h * 0.36f)
            lineTo(w * 0.86f, h * 0.36f)
            lineTo(w * 0.86f, h * 0.78f)
            lineTo(w * 0.14f, h * 0.78f)
            close()
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun UserBadgeIcon(
    tint: Color = PrimaryNavy,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.09f, cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        drawCircle(
            color = tint,
            radius = w * 0.17f,
            center = Offset(w * 0.5f, h * 0.32f),
            style = stroke
        )
        val bodyPath = Path().apply {
            moveTo(w * 0.22f, h * 0.82f)
            quadraticTo(w * 0.5f, h * 0.54f, w * 0.78f, h * 0.82f)
        }
        drawPath(bodyPath, color = tint, style = stroke)
    }
}

@Composable
fun EyeToggleIcon(
    visible: Boolean,
    tint: Color = OnSurfaceVariant,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.09f, cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        val eyePath = Path().apply {
            moveTo(w * 0.1f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.15f, w * 0.9f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.85f, w * 0.1f, h * 0.5f)
        }
        drawPath(eyePath, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = w * 0.12f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = stroke
        )
        if (!visible) {
            drawLine(
                color = tint,
                start = Offset(w * 0.18f, h * 0.82f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = size.minDimension * 0.09f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun NavHomeIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.15f, h * 0.45f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.85f, h * 0.45f)
            lineTo(w * 0.85f, h * 0.84f)
            lineTo(w * 0.60f, h * 0.84f)
            lineTo(w * 0.60f, h * 0.58f)
            lineTo(w * 0.40f, h * 0.58f)
            lineTo(w * 0.40f, h * 0.84f)
            lineTo(w * 0.15f, h * 0.84f)
            close()
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun NavListIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.09f
        val w = size.width
        val h = size.height
        listOf(0.28f, 0.50f, 0.72f).forEach { y ->
            drawCircle(color = tint, radius = sw * 0.65f, center = Offset(w * 0.22f, h * y))
            drawLine(
                color = tint,
                start = Offset(w * 0.36f, h * y),
                end = Offset(w * 0.82f, h * y),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun NavChartIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.09f
        val w = size.width
        val h = size.height
        drawLine(color = tint, start = Offset(w * 0.24f, h * 0.80f), end = Offset(w * 0.24f, h * 0.52f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.50f, h * 0.80f), end = Offset(w * 0.50f, h * 0.24f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.76f, h * 0.80f), end = Offset(w * 0.76f, h * 0.40f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
    }
}

@Composable
fun NavHospitalIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.085f
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.18f),
            size = Size(w * 0.64f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.1f),
            style = Stroke(width = sw)
        )
        drawLine(color = tint, start = Offset(w * 0.50f, h * 0.34f), end = Offset(w * 0.50f, h * 0.64f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.35f, h * 0.49f), end = Offset(w * 0.65f, h * 0.49f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}


// ==========================================================================
// Unified Split-Hero & Overlapping Bottom Sheet Design System
// ==========================================================================

@Composable
fun DermaHeroSheetScaffold(
    title: String,
    subtitle: String,
    badgeText: String = "19 Sınıf • v5 AI",
    onBack: (() -> Unit)? = null,
    trailingAction: @Composable (() -> Unit)? = null,
    sheetContent: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val sheetBg = if (isDark) Color(0xFF0F172A) else Color.White
    val heroColors = if (isDark) {
        listOf(Color(0xFF05122A), Color(0xFF092A58), Color(0xFF0C4A6E))
    } else {
        listOf(Color(0xFF0254AA), Color(0xFF0284C7), Color(0xFF0EA5E9))
    }

    var sheetAppeared by remember { mutableStateOf(false) }
    val infinite = rememberInfiniteTransition(label = "dermaHeroAnim")
    val orbDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDrift"
    )
    val sheetOffsetY by animateFloatAsState(
        targetValue = if (sheetAppeared) 0f else 72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sheetOffsetY"
    )
    val sheetAlpha by animateFloatAsState(
        targetValue = if (sheetAppeared) 1f else 0f,
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        label = "sheetAlpha"
    )
    LaunchedEffect(Unit) { sheetAppeared = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(heroColors))
    ) {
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
                    center = Offset(size.width * 0.18f, size.height * (0.14f + 0.03f * orbDrift)),
                    radius = size.width * 0.34f
                ),
                radius = size.width * 0.34f,
                center = Offset(size.width * 0.18f, size.height * (0.14f + 0.03f * orbDrift))
            )
        }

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
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minViewportHeight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 14.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (onBack != null) {
                            Surface(
                                onClick = onBack,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("‹", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Dermaİz",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                color = Color.White
                            )
                            Text(
                                text = badgeText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }

                        if (trailingAction != null) {
                            trailingAction()
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = title,
                            fontSize = 24.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                            color = Color.White
                        )
                        Text(
                            text = subtitle,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
                    color = sheetBg,
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = (minViewportHeight - 150.dp).coerceAtLeast(320.dp))
                        .graphicsLayer {
                            translationY = sheetOffsetY
                            alpha = sheetAlpha
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 22.dp)
                            .padding(top = 24.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        content = sheetContent
                    )
                }
            }
        }
    }
}

@Composable
fun DermaGradientPillButton(
    text: String,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pillBtnScale"
    )

    Surface(
        onClick = { if (!isLoading && enabled) onClick() },
        enabled = enabled && !isLoading,
        interactionSource = interaction,
        shape = RoundedCornerShape(27.dp),
        color = Color.Transparent,
        shadowElevation = if (enabled) 10.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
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
                Text(text = text, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}


@Composable
fun BeforeAfterComparisonSlider(
    beforeBitmap: ImageBitmap?,
    afterBitmap: ImageBitmap?,
    beforeLabel: String = "Önceki",
    afterLabel: String = "Güncel",
    modifier: Modifier = Modifier
) {
    var split by remember { mutableStateOf(0.5f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceContainerLow)
        ) {
            val totalWidth = maxWidth
            if (afterBitmap != null) {
                Image(
                    bitmap = afterBitmap,
                    contentDescription = afterLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (beforeBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(totalWidth * split.coerceIn(0.05f, 0.95f))
                        .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
                ) {
                    Image(
                        bitmap = beforeBitmap,
                        contentDescription = beforeLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .requiredWidth(totalWidth)
                            .fillMaxHeight()
                    )
                }
            }
            // Divider line
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.5.dp)
                    .offset(x = totalWidth * split.coerceIn(0.05f, 0.95f) - 1.25.dp)
                    .background(Color.White)
            )
            // Labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(color = Color.Black.copy(alpha = 0.55f), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = beforeLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(color = SecondaryAzure.copy(alpha = 0.88f), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = afterLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Slider(
            value = split,
            onValueChange = { split = it },
            valueRange = 0.05f..0.95f,
            colors = SliderDefaults.colors(
                thumbColor = SecondaryAzure,
                activeTrackColor = SecondaryAzure
            )
        )
        Text(
            text = "Farkı görmek için kaydırıcıyı sağa veya sola hareket ettirin",
            fontSize = 11.sp,
            color = OnSurfaceVariant
        )
    }
}
