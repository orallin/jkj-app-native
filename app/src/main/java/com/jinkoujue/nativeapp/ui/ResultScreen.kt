package com.jinkoujue.nativeapp.ui

import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject
import com.jinkoujue.nativeapp.core.Jinkoujue
import com.jinkoujue.nativeapp.theme.*

@Suppress("UNCHECKED_CAST")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val result = vm.lastResult.value
    var duanOpen by remember { mutableStateOf(false) }
    var recordOpen by remember { mutableStateOf(false) }
    var quangongOpen by remember { mutableStateOf(false) }
    var calendarOpen by remember { mutableStateOf(false) }
    var difengSheet by remember { mutableStateOf(false) }
    var gejue by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var aiPanelPayload by remember { mutableStateOf<String?>(null) } // AI 断课浮层：payload 只在打开时构造一次

    // 侧滑返回（右滑）
    val swipeBack = Modifier.pointerInput(Unit) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onHorizontalDrag = { _, dx -> total += dx },
            onDragEnd = { if (total > 80f) onBack() }
        )
    }

    // 根 Box：AI 断课面板作为全屏覆盖层叠在结果页之上（不再用 Dialog——Dialog 的
    // WRAP_CONTENT 窗口会让 WebView 高度塌缩，且 DialogWindowProvider 取不到，
    // 导致登录卡片被压扁）。直接 Composable 覆盖层让 WebView 拿到确定的整屏高度。
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().background(BgColor).then(swipeBack)) {
        // 结果页头部：返回 + 标题 + 截图占位
        Row(
            Modifier.fillMaxWidth().background(CardColor).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "返回", tint = Color(0xFF222222)) }
            Text("花花金口诀", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
            // AI 解答按钮：紧邻截图按钮左侧（DESIGN §3.1），不放 topbarActions
            AiAnswerButton(enabled = result != null) {
                val p = vm.buildDuankePayloadJson()
                if (p.isEmpty()) {
                    Toast.makeText(ctx, "请先排盘", Toast.LENGTH_SHORT).show()
                } else {
                    aiPanelPayload = p
                }
            }
            // 截图保存：与混合版 .shot-ico 一致的真图标（Material Image），非字符 ▣
            // 触控区 36×48dp 紧贴 AI 按钮，图标边缘距 ~14.5dp，与混合版 .rh-right gap:12px 视觉一致
            Box(Modifier.width(36.dp).height(48.dp).clip(RoundedCornerShape(12.dp)).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                Toast.makeText(ctx, "截图保存功能待规划", Toast.LENGTH_SHORT).show()
            }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Image, contentDescription = "截图保存", tint = Color(0xFF333333),
                    modifier = Modifier.size(23.dp))
            }
        }

        if (result == null) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { Text("请先排盘") }
            return@Column
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            Spacer(Modifier.height(12.dp))
            // 日期 + 占问信息卡
            InfoCard {
                val m = Regex("(\\d{4})-(\\d{2})-(\\d{2}) (\\d{2}):(\\d{2})").find(vm.ke.time.value)
                val dateStr = if (m != null) "${m.groupValues[1]}年${m.groupValues[2]}月${m.groupValues[3]}日 ${m.groupValues[4]}:${m.groupValues[5]}:00" else vm.ke.time.value
                Text("日期：$dateStr", fontSize = 14.sp, color = Ink)
                Text("占问：${vm.ke.question.value.ifEmpty { "（未填写占问）" }}", fontSize = 14.sp, color = Ink)
            }
            Spacer(Modifier.height(14.dp))

            // 课式
            CardBox {
                KeCard(result) { title, text, center -> gejue = Triple(title, text, center) }
            }
            Spacer(Modifier.height(14.dp))

            // 断课参考（折叠）
            FoldCard("断课参考", duanOpen, { duanOpen = !duanOpen }) {
                DuankeBody(result) { title, text -> gejue = Triple(title, text, false) }
            }
            Spacer(Modifier.height(12.dp))

            // 操作栏（单行横向可滚动，与截图一致）
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolChip("更换地分[${vm.ke.difeng.value}] ▾") { difengSheet = true }
                ToolChip("全宫") { quangongOpen = true }
                ToolChip("日历") { calendarOpen = !calendarOpen }
                ToolChip("复制") {
                    var text = Jinkoujue.fmtText(result)
                    val cut = text.indexOf("断课参考")
                    if (cut >= 0) text = text.substring(0, cut).trimEnd()
                    val full = "占问：${vm.ke.question.value.ifEmpty { "（未填写占问）" }}\n日期：${vm.ke.time.value}\n\n$text"
                    val manager = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    manager.setPrimaryClip(android.content.ClipData.newPlainText("课式", full))
                    Toast.makeText(ctx, "课式已复制", Toast.LENGTH_SHORT).show()
                }
                ToolChip("保存") {
                    val a = vm.saveCurrent()
                    Toast.makeText(ctx, "已保存到分组「${a.gname}」", Toast.LENGTH_SHORT).show()
                }
            }
            Spacer(Modifier.height(12.dp))

            // 课式页内嵌日历（仅月历视图，位置与截图一致：工具条下方、记录信息上方）
            if (calendarOpen) {
                ResultCalendarCard()
                Spacer(Modifier.height(12.dp))
            }

            // 记录信息（折叠）
            CardBox {
                Row(
                    Modifier.fillMaxWidth().clickable { recordOpen = !recordOpen }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("记录信息：", fontSize = 15.sp, color = Ink)
                    Text(vm.noteSummary(), fontSize = 14.sp, color = Muted,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp), maxLines = 1)
                    Text(if (recordOpen) "▴" else "▾", fontSize = 14.sp, color = Muted)
                }
                if (recordOpen) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Text("反馈内容", fontSize = 13.sp, color = Color(0xFF666666), modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                        OutlinedTextField(value = vm.feedback.value, onValueChange = { vm.feedback.value = it },
                            placeholder = { Text("记录事情的结果与反馈……", fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp), maxLines = 6)
                        Text("断课内容", fontSize = 13.sp, color = Color(0xFF666666), modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                        OutlinedTextField(value = vm.duanke.value, onValueChange = { vm.duanke.value = it },
                            placeholder = { Text("记录当时的断语与思路……", fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp), maxLines = 6)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(onClick = {
                                vm.saveNotesFromUi()
                                Toast.makeText(ctx, "记录已保存", Toast.LENGTH_SHORT).show()
                            }, modifier = Modifier.padding(top = 12.dp), shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) {
                                Text("保存记录", fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("— 仅供娱乐 —", fontSize = 13.sp, color = Color(0xFFB0B0B5), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), textAlign = TextAlign.Center)
        }
    }
    // AI 断课全屏覆盖层（同属根 Box，直接占满 Activity 内容区，不吃 Dialog 的 WRAP_CONTENT）
    aiPanelPayload?.let { json ->
        AiAnswerPanel(
            payloadJson = json,
            vm = vm,
            onDismiss = {
                vm.aiDuanke.value = "" // 关闭即清空临时断语与 WebView 引用，避免晚到回调
                aiPanelPayload = null
            }
        )
    }
    }

    // 弹窗
    if (difengSheet) {
        BottomSheet(onDismiss = { difengSheet = false }) {
            SheetTitleRow("更换地分", vm.ke.difeng.value)
            ZhiGrid(vm.ke.difeng.value, onSelect = {
                vm.ke.difeng.value = it; vm.rerenderIfResult(); difengSheet = false
            })
        }
    }
    if (quangongOpen) QuangongDialog(vm, onDismiss = { quangongOpen = false }, onPick = { quangongOpen = false })
    gejue?.let { (title, text, center) ->
        GejueDialog(title, text, center) { gejue = null }
    }
}

@Composable
private fun CardBox(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(CardColor, RoundedCornerShape(14.dp))
            .border(1.dp, LineColor, RoundedCornerShape(14.dp))
            .padding(10.dp),
        content = content
    )
}

@Composable
private fun FoldCard(title: String, open: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(CardColor, RoundedCornerShape(14.dp))
            .border(1.dp, LineColor, RoundedCornerShape(14.dp))
    ) {
        Row(Modifier.fillMaxWidth().clickable { onToggle() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 15.sp, color = Ink, modifier = Modifier.weight(1f))
            Text(if (open) "▴" else "▾", fontSize = 14.sp, color = Muted)
        }
        if (open) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), content = content)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToolChip(label: String, onClick: () -> Unit) {
    FilterChip(
        selected = false, onClick = onClick,
        label = { Text(label, fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(containerColor = Color.White)
    )
}

@Composable
private fun GejueDialog(title: String, text: String, center: Boolean, onDismiss: () -> Unit) {
    ScrimDialog(
        onDismiss,
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp)
            .background(CardColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        // 标题为单个天干字时按五行着色（点丙→火红、点辛→金黄），其余（神将名/动象名）保持红色
        val titleColor = if (title.length == 1) (Jinkoujue.GAN_WX[title[0]]?.let { wxColor(it) } ?: RedPrimary) else RedPrimary
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = titleColor,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        // 贵神：歌诀居中 + 彩色标签核心所主（GUI_CORE 按显示名索引，值=标签|核心|辅助|分类）；旧【主事】已取消
        val guiCore = Jinkoujue.GUI_CORE[title]
        // 神煞/将神有歌诀：歌诀段居中，「起法」「主事」段左对齐
        // 将神用【主事】标记且与歌诀空一行；神煞仍用「主事：/起法：」不空行
        val verseTitles = GanjueText.SHENSHA_VERSE + Jinkoujue.JIANG_NAMES.values
        val isJiang = title in Jinkoujue.JIANG_NAMES.values
        val (head, tail, headCenter) = if (title in verseTitles) {
            val lines = text.lines()
            val k = lines.indexOfFirst { it.startsWith("起法：") || it.startsWith("主事：") || it.startsWith("【主事】") }
            if (k > 0) {
                // 将神数据里歌诀与【主事】间有一个空行元素，head 去掉尾部空行，间距交给 Spacer
                val headLines = if (isJiang && k > 1 && lines[k - 1].isEmpty()) lines.take(k - 1) else lines.take(k)
                Triple(headLines.joinToString("\n"), lines.drop(k).joinToString("\n"), true)
            } else Triple(text, "", true)
        } else Triple(text, "", center)
        Column(Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            Text(head, fontSize = 14.sp, color = Ink, lineHeight = 25.sp,
                textAlign = if (headCenter) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth())
            if (tail.isNotEmpty()) {
                // 将神【主事】段与歌诀空一行；神煞的起法/主事紧接不空行
                if (isJiang) Spacer(Modifier.height(16.dp))
                if (isJiang) {
                    // 将神主事：首行【主事】作标题，· 开头的条目改为 • 圆点列表（缩进对齐）
                    val tailLines = tail.lines()
                    val titleLine = tailLines.firstOrNull() ?: ""
                    if (titleLine.startsWith("【主事】")) {
                        Text(titleLine, fontSize = 14.sp, color = Ink, lineHeight = 25.sp,
                            textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                        tailLines.drop(1).filter { it.isNotBlank() }.forEach { raw ->
                            val item = raw.trimStart().removePrefix("·").trimStart()
                            Text("• $item", fontSize = 14.sp, color = Ink, lineHeight = 25.sp,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp))
                        }
                    } else {
                        Text(tail, fontSize = 14.sp, color = Ink, lineHeight = 25.sp,
                            textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    Text(tail, fontSize = 14.sp, color = Ink, lineHeight = 25.sp,
                        textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                }
            }
            if (guiCore != null) {
                val parts = guiCore.split("|")
                val (tagBg, tagFg) = when (parts.getOrNull(3)) {
                    "good" -> Color(0xFFE6F4EA) to Color(0xFF2F9E44)
                    "warn" -> Color(0xFFFFF4E0) to Color(0xFFB8860B)
                    "bad" -> Color(0xFFFDECEC) to Color(0xFFE03131)
                    "gray" -> Color(0xFFEEF0F1) to Color(0xFF6B6B70)
                    else -> Color(0xFFEEF0F1) to Ink
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.background(tagBg, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 3.dp)) {
                    Text(parts[0], fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tagFg)
                }
                Spacer(Modifier.height(6.dp))
                Text("• 核心：${parts[1]}", fontSize = 14.sp, color = Ink, lineHeight = 25.sp,
                    textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth().padding(start = 12.dp))
                Text("• 辅助：${parts[2]}", fontSize = 14.sp, color = Ink, lineHeight = 25.sp,
                    textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth().padding(start = 12.dp))
            }
        }
    }
}

@Suppress("UNCHECKED_CAST")
@Composable
private fun DuankeBody(result: Map<String, Any>, onGejue: (String, String) -> Unit) {
    val yw = (result["用爻"] as Map<String, Any>)["位置"] as String
    val rule = (result["用爻"] as Map<String, Any>)["rule"] as String
    val rushi = (result["入式歌"] as? List<*>)?.mapNotNull { it as? Map<String, String> } ?: emptyList()
    val mainR = rushi.filter { (it["层"] ?: "主") == "主" }
    val ganR = rushi.filter { it["层"] == "天干" }
    val geshi = (result["格局"] as? List<*>)?.mapNotNull { it as? Map<String, String> } ?: emptyList()
    val jg = result["五行聚管"]
    Column {
        Text("用爻：$yw（$rule）", fontSize = 14.sp)
        @Composable
        fun rushiLine(item: Map<String, String>) {
            val name = item["歌诀"] ?: ""
            val jie = item["解曰"] ?: ""
            val bai = item["白话"] ?: ""
            val hasDetail = jie.isNotEmpty() || bai.isNotEmpty()
            val body = (if (jie.isNotEmpty()) "解曰：$jie" else "") +
                (if (jie.isNotEmpty() && bai.isNotEmpty()) "\n\n" else "") +
                (if (bai.isNotEmpty()) "白话：$bai" else "")
            Text("· $name", fontSize = 14.sp,
                modifier = if (hasDetail) Modifier.clickable { onGejue(name, body) } else Modifier)
        }
        if (mainR.isNotEmpty()) {
            Text("入式歌：", fontSize = 14.sp)
            mainR.forEach { rushiLine(it) }
        }
        if (ganR.isNotEmpty()) {
            Text("入式歌·天干：", fontSize = 14.sp)
            ganR.forEach { rushiLine(it) }
        }
        if (geshi.isNotEmpty()) {
            Text("格局：", fontSize = 14.sp)
            geshi.forEach { Text("· ${it["格局"]}：${it["依据"]}，${it["主断"]}", fontSize = 14.sp) }
        }
        if (jg is Map<*, *> && jg.isNotEmpty()) {
            val note = jg["主断"]?.toString().orEmpty()
            if (!note.contains("古诀未载")) {
                Text("五行聚管：${jg["组合"]}（${jg["依据"]}）：${note}", fontSize = 14.sp)
            }
        }
    }
}

/** AI 解答按钮：与混合版一致（视觉 20dp / 圆角 8 / icon 16 / 触控区 48dp）。 */
@Composable
private fun AiAnswerButton(enabled: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val fg = if (enabled) Color.White else Color(0xFF8A8A8F)
    // 外层 36×48dp 触控区（紧贴截图按钮，对齐混合版 .rh-right gap:12px），内层 20dp 视觉
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(48.dp)
            .focusable(enabled = enabled)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (enabled) RedPrimary else Color(0xFFE5E5E8))
                .then(if (focused) Modifier.border(2.dp, RedPrimary, RoundedCornerShape(8.dp)) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = "AI解答", tint = fg, modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * AI 断课全屏浮层（DESIGN §4）：原生只提供 WebView 容器 + 关闭/采用按钮，
 * 登录与断语 UI 全部由 file:///android_asset/ai-duanke/index.html 渲染。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiAnswerPanel(payloadJson: String, vm: AppViewModel, onDismiss: () -> Unit) {
    var toast by remember { mutableStateOf<Pair<String, String>?>(null) } // (level, message)，挂浮层根节点
    var active by remember { mutableStateOf(true) }
    val toastHandler = remember { Handler(Looper.getMainLooper()) }
    val clearToast = remember { Runnable { toast = null } }
    // AndroidView 在本 Compose 版本无 dispose 参数，用普通引用持有 WebView 供 onDispose 销毁
    val webViewRef = remember { arrayOfNulls<WebView>(1) }

    fun showToast(level: String, message: String) {
        if (!active) return
        toast = level to message
        toastHandler.removeCallbacks(clearToast)
        toastHandler.postDelayed(clearToast, 1800)
    }

    DisposableEffect(Unit) {
        onDispose {
            active = false
            toastHandler.removeCallbacks(clearToast)
            webViewRef[0]?.let { wv ->
                wv.stopLoading()
                try { wv.removeJavascriptInterface("JKJBridge") } catch (e: Exception) {}
                wv.destroy()
            }
            webViewRef[0] = null
        }
    }

    // 系统返回键关闭 AI 面板（不再用 Dialog，需自己接管 BackHandler）
    BackHandler(enabled = true, onBack = onDismiss)

    // 全屏覆盖层（根 Box 内）：直接占满 Activity 内容区，WebView 从父容器拿到确定整屏高度，
    // 彻底规避 Dialog 的 WRAP_CONTENT 窗口导致 WebView 初始高度塌缩、登录卡片被压扁。
    // Activity 未启用 edge-to-edge，内容区已避让状态栏/导航栏，无需再加 windowInsetsPadding。
    Box(Modifier.fillMaxSize().background(BgColor)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("智能断课", fontSize = 18.sp, fontWeight = FontWeight.Medium,
                        color = RedPrimary, modifier = Modifier.weight(1f))
                    if (vm.aiDuanke.value.isNotEmpty()) {
                        Button(
                            onClick = {
                                vm.duanke.value = vm.aiDuanke.value // 显式采用，不自动覆盖用户记录
                                vm.saveNotesFromUi()
                                showToast("success", "已采用到记录")
                            },
                            modifier = Modifier.height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)
                        ) { Text("采用到记录", fontSize = 14.sp) }
                        Spacer(Modifier.width(8.dp))
                    }
                    AiPanelClose(onClick = onDismiss)
                }

                AndroidView(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    factory = { c ->
                        WebView(c).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true  // SDK 会话写 localStorage，必须开
                            settings.allowFileAccess = true    // 加载本地 assets
                            // 尊重 H5 的 viewport meta（width=device-width），避免旧机型 WebView
                            // 默认桌面视口缩放导致 100vh/布局高度算错、登录页被裁切。
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            setInitialScale(100)  // WebView 方法，非 WebSettings 属性
                            val bridge = AiDuankeBridge(
                                payloadJson = payloadJson,
                                stateSink = { _ -> Unit }, // 状态由 H5 正文区呈现，原生不重复实现 UI
                                resultSink = { json ->
                                    if (active) {
                                        try {
                                            val o = JSONObject(json)
                                            if (o.optBoolean("ok", false)) {
                                                val t = o.optString("text", "")
                                                if (t.isNotEmpty()) vm.aiDuanke.value = t
                                            }
                                        } catch (e: Exception) { /* 桥内已归一化 bridge_invalid */ }
                                    }
                                },
                                toastSink = { level, message -> showToast(level, message) },
                                closeSink = { if (active) onDismiss() },
                                context = c
                            )
                            addJavascriptInterface(bridge, "JKJBridge")
                            loadUrl("file:///android_asset/ai-duanke/index.html")
                        }.also { webViewRef[0] = it }
                    }
                )
            }

            // Toast 只报「完成/失败」短反馈，挂浮层根节点，不随断语区卸载
            toast?.let { (level, message) ->
                val (bg, fg) = when (level) {
                    "success" -> SuccessBg to SuccessFg
                    "danger" -> DangerBg to DangerFg
                    "warning" -> WarningBg to WarningFg
                    else -> InfoBg to InfoFg
                }
                Box(
                    Modifier.align(Alignment.TopCenter).padding(top = 64.dp)
                        .background(bg, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) { Text(message, fontSize = 14.sp, color = fg) }
            }
    }
}

/** 关闭按钮：48dp 触控区 + Material 叉号图标，零 emoji。 */
@Composable
private fun AiPanelClose(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Ink, modifier = Modifier.size(22.dp))
    }
}
