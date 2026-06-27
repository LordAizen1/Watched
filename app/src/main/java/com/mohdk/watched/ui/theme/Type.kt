@file:OptIn(ExperimentalTextApi::class)

package com.mohdk.watched.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.mohdk.watched.R

// Space Grotesk ships as a single variable font (weight axis). Each weight maps to
// the same file with a variation setting; on API < 26 the platform falls back to the
// default instance, which is fine.
private fun spaceGrotesk(weight: FontWeight) = Font(
    resId = R.font.space_grotesk_variable,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val SpaceGrotesk = FontFamily(
    spaceGrotesk(FontWeight.Normal),
    spaceGrotesk(FontWeight.Medium),
    spaceGrotesk(FontWeight.SemiBold),
    spaceGrotesk(FontWeight.Bold),
)

// Instrument Serif: regular + italic only. The italic is the accent used for the
// emphasized word in titles (see EmphasisText).
val InstrumentSerif = FontFamily(
    Font(R.font.instrument_serif_regular, weight = FontWeight.Normal),
    Font(R.font.instrument_serif_italic, weight = FontWeight.Normal, style = FontStyle.Italic),
)

// Space Grotesk across the whole M3 scale; titles get the emphasis treatment per-string.
private val default = Typography()
val Typography = Typography(
    displayLarge = default.displayLarge.copy(fontFamily = SpaceGrotesk),
    displayMedium = default.displayMedium.copy(fontFamily = SpaceGrotesk),
    displaySmall = default.displaySmall.copy(fontFamily = SpaceGrotesk),
    headlineLarge = default.headlineLarge.copy(fontFamily = SpaceGrotesk),
    headlineMedium = default.headlineMedium.copy(fontFamily = SpaceGrotesk),
    headlineSmall = default.headlineSmall.copy(fontFamily = SpaceGrotesk),
    titleLarge = default.titleLarge.copy(fontFamily = SpaceGrotesk),
    titleMedium = default.titleMedium.copy(fontFamily = SpaceGrotesk),
    titleSmall = default.titleSmall.copy(fontFamily = SpaceGrotesk),
    bodyLarge = default.bodyLarge.copy(fontFamily = SpaceGrotesk),
    bodyMedium = default.bodyMedium.copy(fontFamily = SpaceGrotesk),
    bodySmall = default.bodySmall.copy(fontFamily = SpaceGrotesk),
    labelLarge = default.labelLarge.copy(fontFamily = SpaceGrotesk),
    labelMedium = default.labelMedium.copy(fontFamily = SpaceGrotesk),
    labelSmall = default.labelSmall.copy(fontFamily = SpaceGrotesk),
)
