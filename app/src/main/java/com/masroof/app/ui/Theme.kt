package com.masroof.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

/** ألوان الحالة (آمن / انتبه / خطر) والدخل — بتتغير حسب الوضع الليلي. */
@Immutable
data class StatusColors(
    val safe: Color,
    val warn: Color,
    val danger: Color,
    val income: Color
)

private val DarkStatus = StatusColors(
    safe = Color(0xFF4FD1A5),
    warn = Color(0xFFF2B84B),
    danger = Color(0xFFF26D78),
    income = Color(0xFF4FD1A5)
)

private val LightStatus = StatusColors(
    safe = Color(0xFF0B8F6A),
    warn = Color(0xFFB7791F),
    danger = Color(0xFFD93A48),
    income = Color(0xFF0B8F6A)
)

val LocalStatusColors = staticCompositionLocalOf { DarkStatus }

// أزرق-حبري هادي في الليلي، وأبيض مائل للرمادي في النهاري. اللون الأساسي تركواز.
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF5ED4C2),
    onPrimary = Color(0xFF00332D),
    primaryContainer = Color(0xFF124A44),
    onPrimaryContainer = Color(0xFFBDF2EA),
    secondary = Color(0xFFE7C27A),
    onSecondary = Color(0xFF3B2A00),
    secondaryContainer = Color(0xFF263647),
    onSecondaryContainer = Color(0xFFDCE6F2),
    tertiary = Color(0xFFF2B84B),
    background = Color(0xFF0E141B),
    onBackground = Color(0xFFEDE9DF),
    surface = Color(0xFF0E141B),
    onSurface = Color(0xFFEDE9DF),
    surfaceVariant = Color(0xFF1B2733),
    onSurfaceVariant = Color(0xFF9FABB8),
    surfaceContainerLowest = Color(0xFF0A1015),
    surfaceContainerLow = Color(0xFF121A23),
    surfaceContainer = Color(0xFF16202A),
    surfaceContainerHigh = Color(0xFF1B2733),
    surfaceContainerHighest = Color(0xFF22303E),
    outline = Color(0xFF455465),
    outlineVariant = Color(0xFF2A3846),
    error = Color(0xFFF26D78),
    onError = Color(0xFF3B0A0F),
    inverseSurface = Color(0xFFEDE9DF),
    inverseOnSurface = Color(0xFF1A222B),
    inversePrimary = Color(0xFF0F6F68)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0F8F86),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEFEA),
    onPrimaryContainer = Color(0xFF00302C),
    secondary = Color(0xFF7A5A12),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3EAF2),
    onSecondaryContainer = Color(0xFF1B2733),
    tertiary = Color(0xFFB7791F),
    background = Color(0xFFF1F4F7),
    onBackground = Color(0xFF111A24),
    surface = Color(0xFFF1F4F7),
    onSurface = Color(0xFF111A24),
    surfaceVariant = Color(0xFFE4EAF0),
    onSurfaceVariant = Color(0xFF586574),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFBFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE9EEF3),
    outline = Color(0xFF8D99A6),
    outlineVariant = Color(0xFFD3DBE3),
    error = Color(0xFFD93A48),
    onError = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF1A222B),
    inverseOnSurface = Color(0xFFEDE9DF),
    inversePrimary = Color(0xFF5ED4C2)
)

/** الخط العربي لازم يكون بدون letterSpacing عشان الحروف تفضل متصلة. */
private fun Typography.noLetterSpacing(): Typography = copy(
    displayLarge = displayLarge.copy(letterSpacing = 0.sp),
    displayMedium = displayMedium.copy(letterSpacing = 0.sp),
    displaySmall = displaySmall.copy(letterSpacing = 0.sp),
    headlineLarge = headlineLarge.copy(letterSpacing = 0.sp),
    headlineMedium = headlineMedium.copy(letterSpacing = 0.sp),
    headlineSmall = headlineSmall.copy(letterSpacing = 0.sp),
    titleLarge = titleLarge.copy(letterSpacing = 0.sp),
    titleMedium = titleMedium.copy(letterSpacing = 0.sp),
    titleSmall = titleSmall.copy(letterSpacing = 0.sp),
    bodyLarge = bodyLarge.copy(letterSpacing = 0.sp),
    bodyMedium = bodyMedium.copy(letterSpacing = 0.sp),
    bodySmall = bodySmall.copy(letterSpacing = 0.sp),
    labelLarge = labelLarge.copy(letterSpacing = 0.sp),
    labelMedium = labelMedium.copy(letterSpacing = 0.sp),
    labelSmall = labelSmall.copy(letterSpacing = 0.sp)
)

// لو عايز خط عربي مخصص (Cairo / Tajawal): حط ملف .ttf في res/font وعرّف FontFamily هنا.
private val AppTypography: Typography = Typography().noLetterSpacing().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    )
}

/** الثيم الرئيسي: بيفرض اتجاه RTL على كل التطبيق مهما كانت لغة الجهاز. */
@Composable
fun MasroofTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalStatusColors provides (if (dark) DarkStatus else LightStatus),
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = AppTypography,
            content = content
        )
    }
}
