package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.CockpitFontFamilyPreset

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.ExtraBold)
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.SemiBold),
    Font(R.font.tajawal, FontWeight.Bold),
    Font(R.font.tajawal, FontWeight.ExtraBold)
)

val AlmaraiFontFamily = FontFamily(
    Font(R.font.almarai, FontWeight.Normal),
    Font(R.font.almarai, FontWeight.Medium),
    Font(R.font.almarai, FontWeight.SemiBold),
    Font(R.font.almarai, FontWeight.Bold),
    Font(R.font.almarai, FontWeight.ExtraBold)
)

val ReadexProFontFamily = FontFamily(
    Font(R.font.readex_pro, FontWeight.Normal),
    Font(R.font.readex_pro, FontWeight.Medium),
    Font(R.font.readex_pro, FontWeight.SemiBold),
    Font(R.font.readex_pro, FontWeight.Bold),
    Font(R.font.readex_pro, FontWeight.ExtraBold)
)

val ChakraPetchFontFamily = FontFamily(
    Font(R.font.chakra_petch, FontWeight.Normal),
    Font(R.font.chakra_petch, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

fun fontFamilyForPreset(preset: CockpitFontFamilyPreset): FontFamily = when (preset) {
    CockpitFontFamilyPreset.CAIRO -> CairoFontFamily
    CockpitFontFamilyPreset.TAJAWAL -> TajawalFontFamily
    CockpitFontFamilyPreset.ALMARAI -> AlmaraiFontFamily
    CockpitFontFamilyPreset.READEX -> ReadexProFontFamily
}

fun buildCockpitTypography(
    preset: CockpitFontFamilyPreset = CockpitFontFamilyPreset.CAIRO,
    scaleMultiplier: Float = 1.12f,
    boldEnabled: Boolean = true
): Typography {
    val activeFamily = fontFamilyForPreset(preset)
    val scale = scaleMultiplier.coerceIn(0.92f, 1.36f)
    val titleWeight = if (boldEnabled) FontWeight.ExtraBold else FontWeight.SemiBold
    val bodyWeight = if (boldEnabled) FontWeight.SemiBold else FontWeight.Normal
    val labelWeight = if (boldEnabled) FontWeight.Bold else FontWeight.Medium

    return Typography(
        displayLarge = TextStyle(
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (52f * scale).sp,
            lineHeight = (56f * scale).sp,
            letterSpacing = (-0.5).sp
        ),
        displayMedium = TextStyle(
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (36f * scale).sp,
            lineHeight = (40f * scale).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = titleWeight,
            fontSize = (25f * scale).sp,
            lineHeight = (33f * scale).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = titleWeight,
            fontSize = (21f * scale).sp,
            lineHeight = (29f * scale).sp
        ),
        titleLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = titleWeight,
            fontSize = (19f * scale).sp,
            lineHeight = (25f * scale).sp
        ),
        titleMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = titleWeight,
            fontSize = (16.5f * scale).sp,
            lineHeight = (22f * scale).sp
        ),
        titleSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = labelWeight,
            fontSize = (14.5f * scale).sp,
            lineHeight = (20f * scale).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = bodyWeight,
            fontSize = (15.5f * scale).sp,
            lineHeight = (22f * scale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = bodyWeight,
            fontSize = (13.5f * scale).sp,
            lineHeight = (19f * scale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = labelWeight,
            fontSize = (14f * scale).sp,
            lineHeight = (19f * scale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = labelWeight,
            fontSize = (12.5f * scale).sp,
            lineHeight = (17f * scale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = if (boldEnabled) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = (11.5f * scale).sp,
            lineHeight = (15f * scale).sp
        )
    )
}

val Typography: Typography = buildCockpitTypography()
