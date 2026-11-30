@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package org.nexusai.mobile.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import org.nexusai.mobile.R

private fun variableFont(id: Int, weight: Int): Font = Font(
    resId = id,
    weight = FontWeight(weight),
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Bitter = FontFamily(
    variableFont(R.font.bitter, 400),
    variableFont(R.font.bitter, 500),
    variableFont(R.font.bitter, 600),
    variableFont(R.font.bitter, 700),
)

val Karla = FontFamily(
    variableFont(R.font.karla, 400),
    variableFont(R.font.karla, 500),
    variableFont(R.font.karla, 700),
)

val SpaceMono = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_bold, FontWeight.Bold),
)
