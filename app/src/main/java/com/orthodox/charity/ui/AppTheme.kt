package com.orthodox.charity.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

import com.orthodox.charity.R

internal val BgMain = Color(0xFFF5F3F1)
internal val GoldDark = Color(0xFF8A6A30)
internal val BorderGold = Color(0xFFD0B98C)
internal val TextMain = Color(0xFF3D3326)
internal val MutedWarm = Color(0xFF8D7C66)

internal val ButtonBorderBrush = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to Color(0xFFEAD489),
        0.5f to Color(0xFF7A3800),
        1.0f to Color(0xFF523706)
    ),
    start = Offset.Zero,
    end = Offset.Infinite
)

internal val ButtonTextBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to Color(0xFFFFFFFF),
        1.0f to Color(0xFFDECF7C)
    )
)
internal val AlegreyaFontFamily = FontFamily(
    Font(R.font.alegreya_regular, FontWeight.Normal),
    Font(R.font.alegreya_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.alegreya_medium, FontWeight.Medium),
    Font(R.font.alegreya_semibold, FontWeight.SemiBold),
    Font(R.font.alegreya_bold, FontWeight.Bold)
)

internal val TimesNewRomanFontFamily = FontFamily(
    Font(R.font.times_new_roman_regular, FontWeight.Normal)
)

internal val ArialFontFamily = FontFamily(
    Font(R.font.arial_bold, FontWeight.Bold)
)

internal val CormorantFontFamily = FontFamily(
    Font(R.font.cormorant_bold, FontWeight.Bold)
)

internal val MontserratFontFamily = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_bold, FontWeight.Bold)
)

