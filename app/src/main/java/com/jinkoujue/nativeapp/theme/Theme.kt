package com.jinkoujue.nativeapp.theme

import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationInstance
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material.ripple.LocalRippleTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.RippleTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope

// 与 web 版 style.css 的 CSS 变量严格一致
val RedPrimary = Color(0xFFC1121F)   // --red
val RedSoft = Color(0xFFFBEFF0)      // --red-soft
val Ink = Color(0xFF1A1A1A)          // --ink
val Muted = Color(0xFF8A8A8F)        // --muted
val LineColor = Color(0xFFECECF0)    // --line
val BgColor = Color(0xFFF5F5F7)      // --bg
val CardColor = Color(0xFFFFFFFF)    // --card
val KongColor = Color(0xFFE03131)    // .kong

// AI 断课新增令牌（DESIGN §2.5/§2.6）：按下态 + 次要文字 + 语义色深一档
val RedPressed = Color(0xFF9E0F1A)   // --red-press（仅按钮 pressed）
val InkSub = Color(0xFF6B6B70)       // --ink-sub（正文次要，5.30:1）
val InfoBg = Color(0xFFEAF2FB);      val InfoFg = Color(0xFF1459A8)     // 6.15:1
val SuccessBg = Color(0xFFE6F4EA);   val SuccessFg = Color(0xFF1B6E31)  // 5.57:1
val WarningBg = Color(0xFFFFF4E0);   val WarningFg = Color(0xFF8A5A06)  // 5.43:1
val DangerBg = Color(0xFFFBEEF0);    val DangerFg = Color(0xFFC1121F)   // 5.51:1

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

// 空 Indication：只绘制内容本身，不画任何按压涟漪。
// LocalIndication 在本 Compose 版本是非空类型，不能用 null，改提供这个空实现。
// 签名对齐 Compose 1.5.4 官方 NoIndication（Compose 1.6+ 才改为 IndicationNodeFactory）。
private object NoIndication : Indication {
    private object NoIndicationInstance : IndicationInstance {
        override fun ContentDrawScope.drawIndication() {
            drawContent()
        }
    }

    @Composable
    override fun rememberUpdatedInstance(interactionSource: InteractionSource): IndicationInstance {
        return NoIndicationInstance
    }
}

// 透明涟漪主题：Material3 1.1.x 的 Button/IconButton 内部硬编码 rememberRipple()，
// 不走 LocalIndication，但会读 LocalRippleTheme。把颜色设透明、各 alpha 设 0，即可全局关掉按钮涟漪。
private object NoRippleTheme : RippleTheme {
    @Composable
    override fun defaultColor(): Color = Color.Transparent

    @Composable
    override fun rippleAlpha(): RippleAlpha = RippleAlpha(0f, 0f, 0f, 0f)
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    // 固定浅色，与 web 版视觉一致（web 不跟随系统深色）
    // 双层关掉按压涟漪（点击时按钮所在区域块泛灰的特效），必须放在 MaterialTheme **内部**：
    // Material3 的 MaterialTheme 内部会自己 CompositionLocalProvider(LocalIndication provides ripple())，
    // 若放在外层会被它覆盖 —— 这正是此前全局禁用写了却仍出现灰块的原因。
    // - LocalIndication → 空 Indication：管 foundation 的 clickable / combinedClickable
    // - LocalRippleTheme → 透明：管 Material3 的 Button / IconButton 等硬编码 ripple 组件
    MaterialTheme(colorScheme = LightColors) {
        CompositionLocalProvider(
            LocalIndication provides NoIndication,
            LocalRippleTheme provides NoRippleTheme
        ) {
            content()
        }
    }
}
