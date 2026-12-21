package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CockpitFontFamilyPreset
import com.example.data.preferences.CockpitTextColorPreset

@Immutable
data class CockpitTextColors(
    val primary: Color = TextPrimary,
    val heading: Color = TextPrimary,
    val secondary: Color = TextSecondary
)

@Immutable
data class CockpitAccentPalette(
    val primary: Color,
    val primarySoft: Color,
    val secondary: Color,
    val glow: Color,
    val topIconColor: Color = primary,
    val middleIconColor: Color = primary,
    val hasCustomPrimary: Boolean = false,
    val hasCustomTopIcons: Boolean = false,
    val hasCustomMiddleIcons: Boolean = false
)

fun resolveCockpitAccentPalette(
    accentTheme: CockpitAccentTheme,
    customPrimaryArgb: Long? = null,
    customTopIconsArgb: Long? = null,
    customMiddleIconsArgb: Long? = null
): CockpitAccentPalette {
    val hasPrimary = customPrimaryArgb != null
    val resolvedPrimary = customPrimaryArgb?.let { Color(it.toInt()) } ?: accentTheme.primary
    val resolvedSoft = if (hasPrimary) resolvedPrimary.copy(alpha = 0.22f) else accentTheme.primarySoft
    val resolvedSecondary = if (hasPrimary) lerp(resolvedPrimary, Color.White, 0.26f) else accentTheme.secondary
    val resolvedGlow = if (hasPrimary) resolvedPrimary else accentTheme.glow
    val resolvedTop = customTopIconsArgb?.let { Color(it.toInt()) } ?: resolvedPrimary
    val resolvedMiddle = customMiddleIconsArgb?.let { Color(it.toInt()) } ?: resolvedPrimary
    return CockpitAccentPalette(
        primary = resolvedPrimary,
        primarySoft = resolvedSoft,
        secondary = resolvedSecondary,
        glow = resolvedGlow,
        topIconColor = resolvedTop,
        middleIconColor = resolvedMiddle,
        hasCustomPrimary = hasPrimary,
        hasCustomTopIcons = customTopIconsArgb != null,
        hasCustomMiddleIcons = customMiddleIconsArgb != null
    )
}

val LocalCockpitAccent = staticCompositionLocalOf {
    resolveCockpitAccentPalette(CockpitAccentTheme.LUXURY_GOLD)
}
val LocalCockpitTextColors = staticCompositionLocalOf { CockpitTextColors() }
val LocalCockpitUiStyle = staticCompositionLocalOf { CockpitUiStylePreset.CLASSIC_GOLD_PILL }

fun resolveCockpitTextColors(
    preset: CockpitTextColorPreset,
    accentTheme: CockpitAccentTheme
): CockpitTextColors = resolveCockpitTextColors(
    preset = preset,
    accent = resolveCockpitAccentPalette(accentTheme)
)

fun resolveCockpitTextColors(
    preset: CockpitTextColorPreset,
    accent: CockpitAccentPalette
): CockpitTextColors {
    return when (preset) {
        CockpitTextColorPreset.THEME_HARMONY -> CockpitTextColors(
            primary = lerp(Color(0xFFF8FAFC), accent.primary, 0.14f),
            heading = lerp(Color(0xFFF8FAFC), accent.primary, 0.34f),
            secondary = lerp(Color(0xFFCBD5E1), accent.secondary, 0.22f)
        )
        CockpitTextColorPreset.PURE_WHITE -> CockpitTextColors(
            primary = Color(0xFFFFFFFF),
            heading = Color(0xFFFFFFFF),
            secondary = Color(0xFFE2E8F0)
        )
        CockpitTextColorPreset.WARM_GOLD -> CockpitTextColors(
            primary = Color(0xFFFEF3C7),
            heading = Color(0xFFFDE68A),
            secondary = Color(0xFFFCD34D).copy(alpha = 0.84f)
        )
        CockpitTextColorPreset.ICE_CYAN -> CockpitTextColors(
            primary = Color(0xFFE0F2FE),
            heading = Color(0xFF7DD3FC),
            secondary = Color(0xFFBAE6FD).copy(alpha = 0.85f)
        )
        CockpitTextColorPreset.MINT_LIGHT -> CockpitTextColors(
            primary = Color(0xFFD1FAE5),
            heading = Color(0xFF6EE7B7),
            secondary = Color(0xFFA7F3D0).copy(alpha = 0.85f)
        )
        CockpitTextColorPreset.SOFT_ROSE -> CockpitTextColors(
            primary = Color(0xFFFFE4E6),
            heading = Color(0xFFFDA4AF),
            secondary = Color(0xFFFECDD3).copy(alpha = 0.85f)
        )
    }
}

@Composable
fun HavalCockpitTheme(
    accentTheme: CockpitAccentTheme = CockpitAccentTheme.LUXURY_GOLD,
    customAccentColorArgb: Long? = null,
    topIconsColorArgb: Long? = null,
    middleIconsColorArgb: Long? = null,
    uiStylePreset: CockpitUiStylePreset = CockpitUiStylePreset.CLASSIC_GOLD_PILL,
    fontFamilyPreset: CockpitFontFamilyPreset = CockpitFontFamilyPreset.CAIRO,
    fontScaleMultiplier: Float = 1.12f,
    boldTextEnabled: Boolean = true,
    fontColorPreset: CockpitTextColorPreset = CockpitTextColorPreset.THEME_HARMONY,
    content: @Composable () -> Unit
) {
    val accentPalette = remember(accentTheme, customAccentColorArgb, topIconsColorArgb, middleIconsColorArgb) {
        resolveCockpitAccentPalette(
            accentTheme = accentTheme,
            customPrimaryArgb = customAccentColorArgb,
            customTopIconsArgb = topIconsColorArgb,
            customMiddleIconsArgb = middleIconsColorArgb
        )
    }
    val textColors = remember(fontColorPreset, accentPalette) {
        resolveCockpitTextColors(fontColorPreset, accentPalette)
    }
    val typography = remember(fontFamilyPreset, fontScaleMultiplier, boldTextEnabled) {
        buildCockpitTypography(
            preset = fontFamilyPreset,
            scaleMultiplier = fontScaleMultiplier,
            boldEnabled = boldTextEnabled
        )
    }
    val shapes = remember(uiStylePreset) {
        Shapes(
            small = uiStylePreset.cardShape(compact = true),
            medium = uiStylePreset.cardShape(compact = false),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
    }

    val colorScheme = remember(accentPalette, textColors) {
        darkColorScheme(
            primary = accentPalette.primary,
            onPrimary = ObsidianBlack,
            primaryContainer = accentPalette.primarySoft,
            onPrimaryContainer = accentPalette.primary,
            secondary = accentPalette.secondary,
            onSecondary = ObsidianBlack,
            secondaryContainer = CockpitCardElevated,
            onSecondaryContainer = textColors.primary,
            tertiary = StatusCool,
            background = ObsidianBlack,
            onBackground = textColors.primary,
            surface = CockpitSurface,
            onSurface = textColors.primary,
            surfaceVariant = CockpitCard,
            onSurfaceVariant = textColors.secondary,
            outline = CockpitOutline,
            error = StatusCritical,
            onError = ObsidianBlack
        )
    }

    CompositionLocalProvider(
        LocalCockpitAccent provides accentPalette,
        LocalCockpitTextColors provides textColors,
        LocalCockpitUiStyle provides uiStylePreset
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
