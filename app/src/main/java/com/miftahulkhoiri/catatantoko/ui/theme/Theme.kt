package com.miftahulkhoiri.catatantoko.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Hijau = Color(0xFF1B6E3C)
private val HijauMuda = Color(0xFF8ED6A2)

private val TerangColors = lightColorScheme(
    primary = Hijau,
    secondary = Color(0xFF4F6354),
    tertiary = Color(0xFF3B6470),
)

private val GelapColors = darkColorScheme(
    primary = HijauMuda,
    secondary = Color(0xFFB6CCB9),
    tertiary = Color(0xFFA3CDDA),
)

@Composable
fun CatatanTokoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) GelapColors else TerangColors,
        content = content,
    )
}
