package com.hsj.bangida.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.hsj.bangida.R

/** iOS FontList.jalnan 과 같은 글꼴 (여기어때 잘난체). 제목에 쓴다. */
val Jalnan = FontFamily(Font(R.font.jalnan))

/** iOS UIColor+Extension / Assets.xcassets 색상과 같은 값. */
object Palette {
    val GreenBlue = Color(0xFF85CCCC)
    val PastelYellow = Color(0xFFFAE3AF)
    val DarkPink = Color(0xFFE4A7B4)
    val UnaBlue = Color(0xFF1AC6FF)
    val UltraLightGray = Color(0xFFC8C8C8)
    val LightGray = Color(0xFFAAAAAA)
    val AlarmOrange = Color(0xFFFCC88D)
}

@Immutable
data class BanGiDaColors(
    val background: Color,
    val tint: Color,
    val memoBackground: Color,
    val memoDarkGray: Color,
    val tabBar: Color,
)

private val LightColors = BanGiDaColors(
    background = Color.White,
    tint = Color.Black,
    memoBackground = Color(0xFFF2F2F2),
    memoDarkGray = Color(0xFF555555),
    tabBar = Color(0xFFFAFAFA),
)

private val DarkColors = BanGiDaColors(
    background = Color(0xFF333333),
    tint = Color.White,
    memoBackground = Color(0xFF4D4D4D),
    memoDarkGray = Color(0xFFAAAAAA),
    tabBar = Color(0xFF2E2E2E),
)

val LocalBanGiDaColors = staticCompositionLocalOf { LightColors }

object BanGiDaTheme {
    val colors: BanGiDaColors
        @Composable get() = LocalBanGiDaColors.current
}

@Composable
fun BanGiDaTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = Palette.GreenBlue,
            onPrimary = Color.White,
            secondary = Palette.PastelYellow,
            background = colors.background,
            surface = colors.background,
            surfaceContainer = colors.tabBar,
            onBackground = colors.tint,
            onSurface = colors.tint,
        )
    } else {
        lightColorScheme(
            primary = Palette.GreenBlue,
            onPrimary = Color.White,
            secondary = Palette.PastelYellow,
            background = colors.background,
            surface = colors.background,
            surfaceContainer = colors.tabBar,
            onBackground = colors.tint,
            onSurface = colors.tint,
        )
    }
    CompositionLocalProvider(LocalBanGiDaColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
