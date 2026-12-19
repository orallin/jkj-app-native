package com.jinkoujue.nativeapp.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

// 与 web 版 style.css 的 CSS 变量严格一致
val RedPrimary = Color(0xFFC1121F)   // --red
val RedSoft = Color(0xFFFBEFF0)      // --red-soft
val Ink = Color(0xFF1A1A1A)          // --ink
val Muted = Color(0xFF8A8A8F)        // --muted
val LineColor = Color(0xFFECECF0)    // --line
val BgColor = Color(0xFFF5F5F7)      // --bg
val CardColor = Color(0xFFFFFFFF)    // --card
val KongColor = Color(0xFFE03131)    // .kong

// 五行配色，与 web 一致
fun wxColor(wx: String): Color = when (wx) {
    "木" -> Color(0xFF2F9E44)
    "火" -> Color(0xFFE03131)
    "土" -> Color(0xFF7A5C30)
    "金" -> Color(0xFFE8B400)
    "水" -> Color(0xFF1C6FD6)
    else -> Ink
}

private val LightColors = lightColorScheme(
    primary = RedPrimary,
    onPrimary = Color.White,
    background = BgColor,
    onBackground = Ink,
    surface = CardColor,
    onSurface = Ink,
    outline = LineColor
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    // 固定浅色，与 web 版视觉一致（web 不跟随系统深色）
    // LocalIndication 置 null：全局关掉 Material3 默认的按压涟漪（点击时按钮背景泛灰再消失的诡异效果），
    // 覆盖 Button / IconButton / TextButton / clickable 等所有走 LocalIndication 的组件。
    CompositionLocalProvider(LocalIndication provides null) {
        MaterialTheme(colorScheme = LightColors, content = content)
    }
}
