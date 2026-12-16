package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jinkoujue.nativeapp.core.Jinkoujue
import com.jinkoujue.nativeapp.theme.*

// ---------- 顶部标题栏（web: .topbar 红色 tab 带下划线） ----------
@Composable
fun TopTabBar(trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(CardColor)
            .padding(start = 20.dp, top = 14.dp, bottom = 10.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("花花金口诀", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = RedPrimary)
            Box(Modifier.width(38.dp).height(3.dp).clip(RoundedCornerShape(3.dp)).background(RedPrimary))
        }
        if (trailing != null) trailing()
    }
}

// ---------- 底部导航（web: .bottom-nav） ----------
@Composable
fun AppBottomNav(
    current: String,
    onCalendar: () -> Unit,
    onTool: () -> Unit,
    onArchive: () -> Unit,
    onSettings: () -> Unit,
    onToolDoubleClick: () -> Unit,
    onCalendarDoubleClick: () -> Unit,
    onArchiveDoubleClick: () -> Unit
) {
    Column(Modifier.fillMaxWidth().background(CardColor)) {
        // 对齐 web .bottom-nav 的 border-top:1px solid var(--line)
        Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .navigationBarsPadding() // 对齐 web 的 safe-bottom，避免手势条遮挡
        ) {
            NavItem(
                label = "日历",
                selected = current == "calendar",
                onClick = onCalendar,
                modifier = Modifier.weight(1f),
                onDoubleClick = onCalendarDoubleClick
            )
            NavItem(
                label = "起课",
                selected = current == "tool",
                onClick = onTool,
                modifier = Modifier.weight(1f),
                onDoubleClick = onToolDoubleClick
            )
            NavItem("档案", current == "archive", onArchive, Modifier.weight(1f), onDoubleClick = onArchiveDoubleClick)
            NavItem("设置", current == "settings", onSettings, Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    onDoubleClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick,
            onDoubleClick = onDoubleClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val color = if (selected) RedPrimary else Color(0xFF9A9AA0)
        // 对齐 web .nav-ico：日历=日历图标，起课=四宫格，档案=文件夹，24dp
        val icon = when (label) {
            "日历" -> Icons.Outlined.CalendarMonth
            "起课" -> Icons.Outlined.Widgets
            "设置" -> Icons.Outlined.Settings
            else -> Icons.Outlined.Folder
        }
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 12.sp, color = color, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

// ---------- 通用底部抽屉（web: .sheet）-- 自绘实现，避免实验性 API 版本差异 ----------
// 支持：点击遮罩关闭；按住顶部横条下拉收起（拖拽距离 > 64px 关闭）。
@Composable
fun BottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    var dragY by remember { mutableStateOf(0f) }
    val contentInteraction = remember { MutableInteractionSource() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable { onDismiss() }, // 点击遮罩关闭
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset(y = dragY.dp)
                    .clickable(interactionSource = contentInteraction, indication = null, onClick = {}) // 吞掉内容区点击，避免误关
                    .background(CardColor, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp)
            ) {
                // 顶部横条：扩大热区到 28dp，仅热区响应下拉手势，避免与滚轮滚动冲突。
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, dy ->
                                    if (dy > 0f) dragY = (dragY + dy).coerceAtLeast(0f)
                                },
                                onDragEnd = { if (dragY > 64f) onDismiss() else dragY = 0f },
                                onDragCancel = { dragY = 0f }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFDDDDDD))
                    )
                }
                Spacer(Modifier.height(6.dp))
                content()
            }
        }
    }
}

// ---------- 抽屉标题行（web: .sheet-title-row） ----------
@Composable
fun SheetTitleRow(title: String, current: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (current != null) Text("当前：$current", fontSize = 14.sp, color = Muted)
    }
}

// ---------- 完成按钮（web: .dlg-ok.wide） ----------
@Composable
fun WideOkButton(label: String = "完成", onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)
    ) { Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
}

// ---------- 通用遮罩对话框：点蒙板关闭、点内容不关闭（对齐 web 所有 dialog）----------
// 全屏 Box 负责蒙板点击关闭；内容 Column 在最外层吞点击（避免点击卡片边缘穿透到蒙板）。
@Composable
fun ScrimDialog(
    onDismiss: () -> Unit,
    cardModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val contentInteraction = remember { MutableInteractionSource() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable { onDismiss() }, // 点蒙板关闭
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .clickable(interactionSource = contentInteraction, indication = null, onClick = {})
                    .then(cardModifier)
            ) { // 点内容吞掉，避免误关
                content()
            }
        }
    }
}

@Composable
fun CenterDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ScrimDialog(
        onDismiss,
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 30.dp)
            .background(CardColor, RoundedCornerShape(18.dp))
            .padding(22.dp)
    ) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 18.dp))
        content()
    }
}

// ---------- 选择 Chip（web: .choice-chip） ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 15.sp) },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = RedPrimary,
            selectedLabelColor = Color.White
        )
    )
}

// ---------- 地支九宫格（web: .zhi-grid，4 列） ----------
@Composable
fun ZhiGrid(selected: String, onSelect: (String) -> Unit, includeEmpty: Boolean = false) {
    val items = if (includeEmpty) listOf("") + Jinkoujue.ZHI.map { it.toString() }
                else Jinkoujue.ZHI.map { it.toString() }
    items.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { z ->
                val on = z == selected
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (on) RedPrimary else CardColor)
                        .border(1.dp, if (on) RedPrimary else Color(0xFFD8D8DC), RoundedCornerShape(12.dp))
                        .clickable { onSelect(z) },
                    contentAlignment = Alignment.Center
                ) {
                    val color = if (on) Color.White else wxColor(Jinkoujue.ZHI_WX[z.firstOrNull() ?: '子'] ?: "")
                    Text(if (z.isEmpty()) "空" else z, fontSize = 17.sp, color = color)
                }
            }
        }
    }
}

// ---------- 字段卡片（web: .field / .select-field） ----------
@Composable
fun FieldCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .background(CardColor, RoundedCornerShape(14.dp))
            .border(1.dp, LineColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

// ---------- 主按钮（web: .btn-pai / .btn-reset） ----------
@Composable
fun PrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)
    ) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun OutlineButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(28.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, RedPrimary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = RedPrimary)
    ) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
}

// ---------- 分组横条（web: .group-bar） ----------
@Composable
fun GroupBar(groups: List<Pair<String, String>>, selectedId: String, onSelect: (String) -> Unit, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        // 分组过多时横向滚动查看；weight(1f) 让“＋”按钮固定在右侧不被挤出。
        // 对齐 web .group-scroll：overflow-x:auto + min-width:0（Compose 的 horizontalScroll 天然可收缩）。
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            groups.forEach { (id, name) ->
                val on = id == selectedId
                Box(
                    Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (on) RedPrimary else CardColor)
                        .border(1.dp, if (on) RedPrimary else Color(0xFFD8D8DC), RoundedCornerShape(11.dp))
                        .clickable { onSelect(id) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(name, fontSize = 12.sp, color = if (on) Color.White else Color(0xFF555555))
                }
            }
        }
        Box(
            Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(CardColor)
                .border(1.dp, Color(0xFFD8D8DC), RoundedCornerShape(15.dp))
                .clickable { onAdd() },
            contentAlignment = Alignment.Center
        ) { Text("＋", fontSize = 17.sp, color = Color(0xFF888888)) }
    }
}

// ---------- 五行着色文本（web: wxSpan） ----------
@Composable
fun WxText(text: String, fontSize: Int = 14, bold: Boolean = false, colorOverride: Color? = null) {
    // 直接用 AnnotatedString 构造函数，避免依赖 buildAnnotatedString 作用域内的
    // withStyle/pushStyle/popStyle（不同 Compose 版本签名有差异，易编译失败）。
    val styles = text.mapIndexed { i, ch ->
        val wx = Jinkoujue.GAN_WX[ch] ?: Jinkoujue.ZHI_WX[ch]
        val c = colorOverride ?: (if (wx != null) wxColor(wx) else Ink)
        androidx.compose.ui.text.AnnotatedString.Range(
            androidx.compose.ui.text.SpanStyle(
                color = c,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
            ),
            i, i + 1
        )
    }
    Text(
        androidx.compose.ui.text.AnnotatedString(text = text, spanStyles = styles),
        fontSize = fontSize.sp
    )
}

// ---------- 中央内容卡片（web: .card / .info-card） ----------
@Composable
fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(CardColor, RoundedCornerShape(14.dp))
            .border(1.dp, LineColor, RoundedCornerShape(14.dp))
            .padding(14.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
}

@Composable
fun CenterNote(text: String) {
    Text(text, fontSize = 13.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}
