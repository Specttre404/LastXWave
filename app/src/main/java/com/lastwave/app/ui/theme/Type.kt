@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.lastwave.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lastwave.app.R

private fun gsFlex(
    weight: Float,
    width: Float = 100f,
    round: Float = 0f,
    opticalSize: Float,
    grade: Float = 0f,
): FontFamily = FontFamily(
    Font(
        R.font.google_sans_flex,
        weight = when {
            weight >= 700f -> FontWeight.Bold
            weight >= 600f -> FontWeight.SemiBold
            weight >= 500f -> FontWeight.Medium
            else -> FontWeight.Normal
        },
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight.toInt()),
            FontVariation.width(width),
            FontVariation.Setting("ROND", round),
            FontVariation.Setting("opsz", opticalSize),
            FontVariation.Setting("GRAD", grade),
        ),
    ),
)

private fun plusJakarta(
    weight: FontWeight = FontWeight.SemiBold,
): FontFamily = FontFamily(
    Font(
        R.font.plus_jakarta_sans,
        weight = weight,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight.weight),
        ),
    ),
)

private fun interUi(
    weight: FontWeight = FontWeight.Normal,
    opticalSize: Float = 14f,
): FontFamily = FontFamily(
    Font(
        R.font.inter_variable,
        weight = weight,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight.weight),
            FontVariation.Setting("opsz", opticalSize),
        ),
    ),
)

private val expressiveLineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
    alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Proportional,
    trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.None,
    mode = androidx.compose.ui.text.style.LineHeightStyle.Mode.PerLine,
)

private val platformNoFontPadding = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)

val LastWaveTypography = Typography(
    // Tier 1: Tuned Google Sans Flex (Display & Hero Headlines)
    displayLarge = TextStyle(fontFamily = gsFlex(weight = 760f, width = 122f, round = 42f, opticalSize = 57f), fontWeight = FontWeight.Bold, fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    displayMedium = TextStyle(fontFamily = gsFlex(weight = 740f, width = 120f, round = 40f, opticalSize = 45f), fontWeight = FontWeight.Bold, fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    displaySmall = TextStyle(fontFamily = gsFlex(weight = 720f, width = 118f, round = 38f, opticalSize = 36f), fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    headlineLarge = TextStyle(fontFamily = gsFlex(weight = 800f, width = 122f, round = 40f, opticalSize = 32f), fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    headlineMedium = TextStyle(fontFamily = gsFlex(weight = 780f, width = 120f, round = 38f, opticalSize = 28f), fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),

    // Tier 2: Plus Jakarta Sans SS02 (Titles, Headers, Pills & Chips)
    headlineSmall = TextStyle(fontFamily = plusJakarta(FontWeight.Bold), fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.2).sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    titleLarge = TextStyle(fontFamily = plusJakarta(FontWeight.SemiBold), fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 30.sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    titleMedium = TextStyle(fontFamily = plusJakarta(FontWeight.SemiBold), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    titleSmall = TextStyle(fontFamily = plusJakarta(FontWeight.Medium), fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    labelLarge = TextStyle(fontFamily = plusJakarta(FontWeight.Bold), fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.8.sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),

    // Tier 3: Inter SF Pro (Body, Subtitles, Telemetry & Technical Readouts)
    bodyLarge = TextStyle(fontFamily = interUi(FontWeight.Normal, opticalSize = 16f), fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    bodyMedium = TextStyle(fontFamily = interUi(FontWeight.Normal, opticalSize = 15f), fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    bodySmall = TextStyle(fontFamily = interUi(FontWeight.Normal, opticalSize = 13f), fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    labelMedium = TextStyle(fontFamily = interUi(FontWeight.SemiBold, opticalSize = 12f), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = 0.8.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    labelSmall = TextStyle(fontFamily = interUi(FontWeight.SemiBold, opticalSize = 11f), fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
)

val SystemTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    displayMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp, lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.2).sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.8.sp, fontFeatureSettings = "ss02, tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.8.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp, fontFeatureSettings = "tnum", lineHeightStyle = expressiveLineHeightStyle, platformStyle = platformNoFontPadding),
)

/** Tabular Numerals Style for seekbar timestamps, bitrates, cache MB metrics & queue counts */
val TabularNumeralsTextStyle = TextStyle(
    fontFamily = interUi(FontWeight.SemiBold),
    fontFeatureSettings = "tnum",
    lineHeightStyle = expressiveLineHeightStyle,
    platformStyle = platformNoFontPadding,
)

/** Plus Jakarta Sans SS02 OpenType Style for section headers, pills & chips */
val PlusJakartaSansTextStyle = TextStyle(
    fontFamily = plusJakarta(FontWeight.Bold),
    fontFeatureSettings = "ss02, tnum",
    lineHeightStyle = expressiveLineHeightStyle,
    platformStyle = platformNoFontPadding,
)

/** Tabular numeric style for seekbar timers, Hz/bit-depth readouts, EQ dB values, storage metrics */
val TabularNumericStyle = TextStyle(
    fontFamily = interUi(FontWeight.SemiBold, opticalSize = 12f),
    fontSize = 12.sp,
    lineHeight = 17.sp,
    fontFeatureSettings = "tnum",
    lineHeightStyle = expressiveLineHeightStyle,
    platformStyle = platformNoFontPadding,
)

/** Micro badge style for chips and status pills */
val MicroBadgeStyle = TextStyle(
    fontFamily = interUi(FontWeight.Bold, opticalSize = 10f),
    fontSize = 10.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.5.sp,
    fontFeatureSettings = "tnum",
    lineHeightStyle = expressiveLineHeightStyle,
    platformStyle = platformNoFontPadding,
)

/** Section kicker style for section titles */
val SectionKickerStyle = TextStyle(
    fontFamily = plusJakarta(FontWeight.Bold),
    fontSize = 11.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.8.sp,
    fontFeatureSettings = "ss02, tnum",
    lineHeightStyle = expressiveLineHeightStyle,
    platformStyle = platformNoFontPadding,
)

/** Player title typography — generous line height prevents clipping at 1.15x UI density */
val PlayerTitleStyle = TextStyle(
    fontFamily = plusJakarta(FontWeight.ExtraBold),
    fontSize = 22.sp,
    lineHeight = 30.sp,
    letterSpacing = (-0.3).sp,
    fontFeatureSettings = "ss02, tnum",
    lineHeightStyle = expressiveLineHeightStyle,
    platformStyle = platformNoFontPadding,
)

/** Player artist typography */
val PlayerArtistStyle = TextStyle(
    fontFamily = interUi(FontWeight.Medium, opticalSize = 15f),
    fontSize = 15.sp,
    lineHeight = 22.sp,
    lineHeightStyle = expressiveLineHeightStyle,
    platformStyle = platformNoFontPadding,
)
