package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.theme.*
import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarMonth
import com.nlf.calendar.util.LunarUtil
import com.nlf.calendar.LunarYear
import com.nlf.calendar.Solar
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

private val CAL_ZHI = listOf("子","丑","寅","卯","辰","巳","午","未","申","酉","戌","亥")
private val CAL_DAY_START = mapOf("甲" to 0,"己" to 0,"乙" to 2,"庚" to 2,"丙" to 4,"辛" to 4,"丁" to 6,"壬" to 6,"戊" to 8,"癸" to 8)
private val CAL_WX = mapOf(
    "甲" to "木","乙" to "木","丙" to "火","丁" to "火","戊" to "土","己" to "土","庚" to "金","辛" to "金","壬" to "水","癸" to "水",
    "子" to "水","丑" to "土","寅" to "木","卯" to "木","辰" to "土","巳" to "火","午" to "火","未" to "土","申" to "金","酉" to "金","戌" to "土","亥" to "水"
)
private const val CAL_ROW_H_DP = 44
private const val CAL_PAD_DP = 66
private const val CAL_VISIBLE_H_DP = CAL_PAD_DP * 2 + CAL_ROW_H_DP

private data class CalPick(val y: Int, val m: Int, val d: Int, val h: Int, val mi: Int)

/** 月视图单元格预计算数据：42 格农历/节气/节日计算只随月份变化，避免每次重组重算。 */
private data class CalCell(
    val y: Int, val m: Int, val d: Int,
    val inMonth: Boolean, val weekend: Boolean,
    val label: String, val dayGanZhi: String, val marked: Boolean
)

/** 选中日详情预计算数据：全部 lunar.getXXX() 只随选中日期变化一次。 */
private data class CalDayDetail(
    val title: String,
    val sub: String,
    val pillars: List<Triple<String, String, String>>,
    val yi: String,
    val ji: String,
    val js: String,
    val xs: String,
    val hourCells: List<Triple<String, String, Boolean>>,
    val infoGroups: List<List<Pair<String, String>>>
)

private fun buildMonthCells(viewY: Int, viewM: Int): List<CalCell> {
    val first = java.util.Calendar.getInstance().apply { clear(); set(viewY, viewM - 1, 1) }
    val lead = (first.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
    val start = java.util.Calendar.getInstance().apply { clear(); set(viewY, viewM - 1, 1 - lead) }
    val out = mutableListOf<CalCell>()
    repeat(6) { wk ->
        repeat(7) { col ->
            val c = start.clone() as java.util.Calendar
            c.add(java.util.Calendar.DATE, wk * 7 + col)
            val y = c.get(java.util.Calendar.YEAR)
            val m = c.get(java.util.Calendar.MONTH) + 1
            val d = c.get(java.util.Calendar.DAY_OF_MONTH)
            val dow = c.get(java.util.Calendar.DAY_OF_WEEK)
            val cellSolar = Solar.fromYmd(y, m, d)
            val cellLunar = cellSolar.getLunar()
            val sf = cellSolar.getFestivals()
            val lf = cellLunar.getFestivals()
            val jq = cellLunar.getJieQi()
            val label = sf.firstOrNull()?.takeIf { it.isNotEmpty() }
                ?: lf.firstOrNull()?.takeIf { it.isNotEmpty() }
                ?: jq.takeIf { it.isNotEmpty() }
                ?: cellLunar.getDayInChinese()
            out.add(CalCell(
                y = y, m = m, d = d,
                inMonth = y == viewY && m == viewM,
                weekend = dow == java.util.Calendar.SUNDAY || dow == java.util.Calendar.SATURDAY,
                label = label,
                dayGanZhi = cellLunar.getDayInGanZhi(),
                marked = sf.isNotEmpty() || lf.isNotEmpty() || jq.isNotEmpty()
            ))
        }
    }
    return out
}

private fun buildDayDetail(p: CalPick): CalDayDetail {
    val lunar = calSolar(p).getLunar()
    val curZhi = CAL_ZHI[((p.h + 1) / 2) % 12]
    val curIdx = CAL_ZHI.indexOf(curZhi)
    val onIdx = if (p.h == 23) 12 else curIdx // 23 点为晚子，高亮第 13 格
    val startGan = CAL_DAY_START[lunar.getDayGan()] ?: 0
    return CalDayDetail(
        title = lunar.getMonthInChinese() + "月" + lunar.getDayInChinese(),
        sub = listOf(lunar.getHou(), lunar.getWuHou()).filter { it.isNotEmpty() }.joinToString(" "),
        pillars = listOf(
            Triple(lunar.getYearInGanZhi(), "年", lunar.getYearNaYin()),
            Triple(lunar.getMonthInGanZhi(), "月", lunar.getMonthNaYin()),
            Triple(lunar.getDayInGanZhi(), "日", lunar.getDayNaYin()),
            Triple(lunar.getTimeInGanZhi(), "时", lunar.getTimeNaYin())
        ),
        yi = lunar.getDayYi().joinToString(" "),
        ji = lunar.getDayJi().joinToString(" "),
        js = lunar.getDayJiShen().joinToString(" "),
        xs = lunar.getDayXiongSha().joinToString(" "),
        hourCells = (0 until 13).map { i ->
            val z = CAL_ZHI[i % 12]
            val gan = "甲乙丙丁戊己庚辛壬癸"[(startGan + CAL_ZHI.indexOf(z)) % 10].toString()
            Triple(gan, z, i == onIdx)
        },
        infoGroups = listOf(
            listOf(
                "财神" to lunar.getDayPositionCaiDesc(),
                "喜神" to lunar.getDayPositionXiDesc(),
                "福神" to lunar.getDayPositionFuDesc(),
                "阳贵" to lunar.getDayPositionYangGuiDesc(),
                "阴贵" to lunar.getDayPositionYinGuiDesc()
            ),
            listOf(
                "值神" to lunar.getDayTianShen() + "[" + lunar.getDayTianShenType().take(1) + "]",
                "冲煞" to "冲" + lunar.getChongShengXiao() + " 煞" + lunar.getSha(),
                "星宿" to lunar.getXiu() + lunar.getZheng() + lunar.getAnimal(),
                "建除" to lunar.getZhiXing()
            ),
            listOf(
                "胎神" to lunar.getDayPositionTai(),
                "彭祖百忌" to (lunar.getPengZuGan() + "\n" + lunar.getPengZuZhi())
            )
        )
    )
}

private val CAL_YEARS: List<Pair<String, Int>> =
    (1950..calNow().y + 10).map { it.toString().padStart(4, '0') to it }

private fun calNow(): CalPick {
    val c = java.util.Calendar.getInstance()
    return CalPick(
        c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1,
        c.get(java.util.Calendar.DAY_OF_MONTH),
        c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE)
    )
}

private fun daysInSolarMonth(y: Int, m: Int): Int = java.util.Calendar.getInstance().apply {
    clear(); set(y, m - 1, 1)
}.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)

private fun calMonthOptions(y: Int, mode: String): List<Pair<String, Int>> = if (mode == "solar") {
    (1..12).map { it.toString().padStart(2, '0') to it }
} else {
    LunarYear.fromYear(y).getMonths().filter { it.getYear() == y }.map { mo ->
        val v = if (mo.isLeap()) -mo.getMonth() else mo.getMonth()
        ((if (mo.isLeap()) "闰" else "") + LunarUtil.MONTH[mo.getMonth()] + "月") to v
    }
}

private fun calDayMax(y: Int, m: Int, mode: String): Int = if (mode == "solar") {
    daysInSolarMonth(y, m)
} else {
    try { LunarMonth.fromYm(y, m).getDayCount() } catch (_: Exception) { 30 }
}

private fun calSolar(p: CalPick): Solar = Solar.fromYmdHms(p.y, p.m, p.d, p.h, p.mi, 0)

private fun calWxColor(ch: Char): Color = when (CAL_WX[ch.toString()]) {
    "木" -> Color(0xFF2F9E44); "火" -> Color(0xFFE03131); "土" -> Color(0xFF7A5C30)
    "金" -> Color(0xFFB8860B); "水" -> Color(0xFF1C6FD6); else -> Ink
}

@Composable
private fun ColoredGanzhi(text: String, fontSize: Int = 16, bold: Boolean = false) {
    Row {
        text.forEach { ch ->
            Text(ch.toString(), fontSize = fontSize.sp, color = calWxColor(ch),
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

/** 月历网格（周标题 + 6 行 42 格）：底部日历页与课式页内嵌日历共用，保证视觉与数据完全一致。 */
@Composable
private fun CalMonthGrid(
    cells: List<CalCell>,
    selected: CalPick,
    horizontal: androidx.compose.ui.unit.Dp,
    bordered: Boolean,
    onSelect: (CalCell) -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = horizontal)) {
        listOf("周一","周二","周三","周四","周五","周六","周日").forEachIndexed { i, label ->
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                color = if (i >= 5) RedPrimary else Ink,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(6.dp))
    Column(
        Modifier.fillMaxWidth().padding(horizontal = horizontal)
            .then(
                if (bordered) Modifier.clip(RoundedCornerShape(14.dp))
                    .background(CardColor).border(1.dp, LineColor, RoundedCornerShape(14.dp))
                    .padding(vertical = 6.dp)
                else Modifier
            )
    ) {
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    val on = cell.y == selected.y && cell.m == selected.m && cell.d == selected.d
                    val cellColor = if (on) Color.White
                        else if (cell.weekend || (cell.inMonth && cell.marked)) RedPrimary
                        else if (cell.inMonth) Ink else Color(0xFFB0B0B5)
                    Column(
                        Modifier.weight(1f).height(56.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (on) RedPrimary else Color.Transparent)
                            .clickable { onSelect(cell) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("${cell.d}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = cellColor)
                        Text(cell.label, fontSize = 10.sp, color = cellColor)
                        Text(cell.dayGanZhi, fontSize = 9.sp,
                            color = if (on) Color.White else Color(0xFFA2A2A7))
                        if (cell.marked && !on) Spacer(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF2F9E44)))
                    }
                }
            }
        }
    }
}

/** 课式页内嵌日历：按需求仅展示月历视图，不附加图中没有的宜忌/四柱等详情。 */
@Composable
fun ResultCalendarCard() {
    val now = calNow()
    var selected by remember { mutableStateOf(now) }
    var viewY by remember { mutableIntStateOf(now.y) }
    var viewM by remember { mutableIntStateOf(now.m) }
    var mode by remember { mutableStateOf("solar") }
    var pickerOpen by remember { mutableStateOf(false) }
    val cells = remember(viewY, viewM) { buildMonthCells(viewY, viewM) }

    Column(
        Modifier.fillMaxWidth()
            .background(CardColor, RoundedCornerShape(14.dp))
            .border(1.dp, LineColor, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clickable { mode = "solar"; pickerOpen = true }, verticalAlignment = Alignment.CenterVertically) {
                Text("${viewY}年${viewM}月", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null,
                    tint = Color(0xFF777777), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(12.dp)).background(RedPrimary)
                .clickable { viewM--; if (viewM < 1) { viewM = 12; viewY-- } },
                contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "上个月",
                    tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(12.dp)).background(RedPrimary)
                .clickable { viewM++; if (viewM > 12) { viewM = 1; viewY++ } },
                contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "下个月",
                    tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        CalMonthGrid(cells, selected, horizontal = 4.dp, bordered = false) { cell ->
            selected = CalPick(cell.y, cell.m, cell.d, selected.h, selected.mi)
            viewY = cell.y
            viewM = cell.m
        }
    }
    if (pickerOpen) {
        CalendarDateSheet(mode, selected, onMode = { mode = it }, onDismiss = { pickerOpen = false }, onPick = { p ->
            selected = p; viewY = p.y; viewM = p.m; pickerOpen = false
        })
    }
}

@Composable
fun CalendarScreen(resetKey: Int = 0) {
    val now = calNow()
    var selected by remember { mutableStateOf(now) }
    var viewY by remember { mutableIntStateOf(now.y) }
    var viewM by remember { mutableIntStateOf(now.m) }
    var pickerOpen by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf("solar") }

    LaunchedEffect(resetKey) {
        if (resetKey > 0) {
            val n = calNow()
            selected = n
            viewY = n.y
            viewM = n.m
        }
    }

    val isToday = selected.y == now.y && selected.m == now.m && selected.d == now.d
    // 重计算缓存：月格只随 viewY/viewM 变，选中日详情只随 selected 变。
    // 切 tab 保活后 remember 持续存在，切回日历页零重算；点选日期也只重算单日详情。
    val monthCells = remember(viewY, viewM) { buildMonthCells(viewY, viewM) }
    val detail = remember(selected) { buildDayDetail(selected) }

    Column(Modifier.fillMaxSize().background(BgColor).verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clickable { mode = "solar"; pickerOpen = true }, verticalAlignment = Alignment.CenterVertically) {
                Text("${viewY}年${viewM}月", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Color(0xFF777777), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.weight(1f))
            if (!isToday) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(12.dp)).background(RedPrimary)
                    .clickable { val n = calNow(); selected = n; viewY = n.y; viewM = n.m },
                    contentAlignment = Alignment.Center) {
                    Text("今", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
            }
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(12.dp)).background(RedPrimary)
                .clickable {
                    viewM--; if (viewM < 1) { viewM = 12; viewY-- }
                }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "上个月", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(12.dp)).background(RedPrimary)
                .clickable {
                    viewM++; if (viewM > 12) { viewM = 1; viewY++ }
                }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "下个月", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(14.dp))

        CalMonthGrid(monthCells, selected, horizontal = 8.dp, bordered = true) { cell ->
            selected = CalPick(cell.y, cell.m, cell.d, selected.h, selected.mi)
            viewY = cell.y
            viewM = cell.m
        }
        Spacer(Modifier.height(14.dp))

        // 选中日详情
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            val title = detail.title
            val sub = detail.sub
            val pillars = detail.pillars
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(14.dp)).background(CardColor)
                .border(1.dp, LineColor, RoundedCornerShape(14.dp)).padding(14.dp)) {
                Box(Modifier.fillMaxHeight().width(5.dp).clip(RoundedCornerShape(3.dp)).background(RedPrimary))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pillars.forEach { (gz, suffix, _) ->
                            Row {
                                ColoredGanzhi(gz, 16, false)
                                Text(suffix, color = Ink)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pillars.forEach { (_, _, nayin) ->
                            Text(nayin, fontSize = 16.sp, color = Ink, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(sub, fontSize = 13.sp, color = Color(0xFF777777))
                }
            }
            Spacer(Modifier.height(12.dp))

            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardColor)
                .border(1.dp, LineColor, RoundedCornerShape(14.dp)).padding(12.dp)) {
                YjRow("宜", RedPrimary, detail.yi, "吉神", detail.js)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
                Spacer(Modifier.height(10.dp))
                YjRow("忌", Color(0xFF222222), detail.ji, "凶煞", detail.xs)
            }
            Spacer(Modifier.height(12.dp))

            // 时辰栏固定为子→子（早子到晚子）13 格，顺序不随选择变化；当前时辰红框
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardColor)
                .border(1.dp, LineColor, RoundedCornerShape(14.dp)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                Column(Modifier.width(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("时", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RedPrimary)
                    Text("辰", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RedPrimary)
                }
                Spacer(Modifier.width(2.dp))
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                    detail.hourCells.forEach { (gan, z, on) ->
                        Column(Modifier.clip(RoundedCornerShape(6.dp))
                            .border(1.dp, if (on) RedPrimary else Color.Transparent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 2.dp, vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(gan, fontSize = 14.sp, color = Ink)
                            Text(z, fontSize = 14.sp, color = Ink)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            detail.infoGroups.forEach { group ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(14.dp)).background(CardColor)
                    .border(1.dp, LineColor, RoundedCornerShape(14.dp)).padding(vertical = 10.dp)) {
                    group.forEachIndexed { idx, (k, v) ->
                        if (idx > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(LineColor))
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(k, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RedPrimary)
                            Text(v, fontSize = if (group.size == 5) 13.sp else 14.sp, color = Ink, lineHeight = 20.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(78.dp))
        }
    }

    if (pickerOpen) {
        CalendarDateSheet(mode, selected, onMode = { mode = it }, onDismiss = { pickerOpen = false }, onPick = { p ->
            selected = p; viewY = p.y; viewM = p.m; pickerOpen = false
        })
    }
}

@Composable
private fun YjRow(label: String, color: Color, body: String, extraLabel: String, extra: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(12.dp)).background(color), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(body, fontSize = 15.sp, color = Ink, lineHeight = 24.sp)
            if (extra.isNotEmpty()) {
                // 标签与内容拼成同一段文本，换行后回到段首（与标签左边缘对齐），而非内容起点
                Text(buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFF999999))) { append(extraLabel) }
                    append("\u00A0\u00A0") // 两个不换行空格，等同原 8dp 间距且不被折行
                    withStyle(SpanStyle(color = Color(0xFF777777))) { append(extra) }
                }, fontSize = 14.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDateSheet(
    mode: String,
    selected: CalPick,
    onMode: (String) -> Unit,
    onDismiss: () -> Unit,
    onPick: (CalPick) -> Unit
) {
    var py by remember { mutableIntStateOf(selected.y) }
    var pm by remember { mutableIntStateOf(selected.m) }
    var pd by remember { mutableIntStateOf(selected.d) }
    var ph by remember { mutableIntStateOf(selected.h) }
    var pmi by remember { mutableIntStateOf(selected.mi) }
    var input by remember { mutableStateOf("") }
    var jump by remember { mutableIntStateOf(0) }

    fun initFrom(p: CalPick, m: String) {
        if (m == "solar") {
            py = p.y; pm = p.m; pd = p.d; ph = p.h; pmi = p.mi
        } else {
            val l = calSolar(p).getLunar()
            py = l.getYear(); pm = l.getMonth(); pd = l.getDay(); ph = p.h; pmi = p.mi
        }
        pd = pd.coerceIn(1, calDayMax(py, pm, m))
        jump++
    }
    LaunchedEffect(Unit) { initFrom(selected, mode) }

    val years = CAL_YEARS
    val monthOpts = remember(py, mode) { calMonthOptions(py, mode) }
    val dayCount = calDayMax(py, pm, mode)
    val dayOpts = remember(dayCount, mode) {
        (1..dayCount).map {
            (if (mode == "solar") it.toString().padStart(2, '0') else LunarUtil.DAY[it]) to it
        }
    }

    BottomSheet(onDismiss = onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.border(1.dp, LineColor, RoundedCornerShape(9.dp)).clip(RoundedCornerShape(9.dp))) {
                Box(Modifier.background(if (mode == "solar") RedPrimary else CardColor)
                    .clickable { onMode("solar"); initFrom(selected, "solar") }.padding(horizontal = 14.dp, vertical = 7.dp)) {
                    Text("公历", fontSize = 14.sp, color = if (mode == "solar") Color.White else Ink)
                }
                Box(Modifier.background(if (mode == "lunar") RedPrimary else CardColor)
                    .clickable { onMode("lunar"); initFrom(selected, "lunar") }.padding(horizontal = 14.dp, vertical = 7.dp)) {
                    Text("农历", fontSize = 14.sp, color = if (mode == "lunar") Color.White else Ink)
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { initFrom(calNow(), mode) }) { Text("今日", color = Ink) }
            Button(onClick = {
                if (pd !in 1..calDayMax(py, pm, mode)) return@Button
                val p = if (mode == "solar") CalPick(py, pm, pd, ph, pmi)
                else {
                    val s = Lunar.fromYmdHms(py, pm, pd, ph, pmi, 0).getSolar()
                    CalPick(s.getYear(), s.getMonth(), s.getDay(), ph, pmi)
                }
                onPick(p)
            }, shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) {
                Text("确定")
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            OutlinedTextField(value = input, onValueChange = { input = it },
                placeholder = { Text("输入年月日时分，如 199003270255", fontSize = 12.sp) },
                modifier = Modifier.weight(1f).height(50.dp), singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp))
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                val s = input.filter { it.isDigit() }
                if (s.length >= 10) {
                    val y = s.substring(0, 4).toIntOrNull() ?: return@Button
                    val mo = s.substring(4, 6).toIntOrNull() ?: return@Button
                    val d = s.substring(6, 8).toIntOrNull() ?: return@Button
                    val h = s.substring(8, 10).toIntOrNull() ?: return@Button
                    val mi = if (s.length >= 12) s.substring(10, 12).toIntOrNull() ?: 0 else 0
                    if (y !in 1950..calNow().y + 10 || h !in 0..23 || mi !in 0..59) return@Button
                    if (mode == "solar") {
                        if (mo !in 1..12 || d !in 1..daysInSolarMonth(y, mo)) return@Button
                    } else {
                        if (calMonthOptions(y, "lunar").none { it.second == mo }) return@Button
                        if (d !in 1..calDayMax(y, mo, "lunar")) return@Button
                    }
                    py = y; pm = mo; pd = d; ph = h; pmi = mi
                    jump++
                }
            }, modifier = Modifier.height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = CardColor),
                shape = RoundedCornerShape(10.dp)) { Text("查询", color = RedPrimary, fontSize = 14.sp) }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(CAL_VISIBLE_H_DP.dp)) {
            Box(Modifier.align(Alignment.Center).fillMaxWidth().height(CAL_ROW_H_DP.dp)
                .clip(RoundedCornerShape(8.dp)).background(RedSoft.copy(alpha = 0.12f))
                .border(1.dp, RedSoft, RoundedCornerShape(8.dp)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CalWheel(years, py, jump) {
                    py = it
                    if (mode == "lunar") {
                        val opts = calMonthOptions(py, "lunar")
                        if (opts.none { o -> o.second == pm }) pm = opts.firstOrNull()?.second ?: 1
                    }
                    pd = pd.coerceAtMost(calDayMax(py, pm, mode))
                }
                CalWheel(monthOpts, pm, jump) { pm = it; pd = pd.coerceAtMost(calDayMax(py, pm, mode)) }
                CalWheel(dayOpts, pd, jump) { pd = it }
                CalWheel((0..23).map { it.toString().padStart(2, '0') to it }, ph, jump) { ph = it }
                CalWheel((0..59).map { it.toString().padStart(2, '0') to it }, pmi, jump) { pmi = it }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun RowScope.CalWheel(
    items: List<Pair<String, Int>>,
    selected: Int,
    jump: Int,
    onPick: (Int) -> Unit
) {
    val rowPx = with(LocalDensity.current) { CAL_ROW_H_DP.dp.toPx() }
    val scroll = rememberScrollState()
    val interactionSource = remember { MutableInteractionSource() }
    val last = (items.size - 1).coerceAtLeast(0)
    val targetIndex = items.indexOfFirst { it.second == selected }.coerceAtLeast(0)
    val targetPx = (targetIndex * rowPx).roundToInt()
    val first = remember { mutableStateOf(true) }
    LaunchedEffect(targetPx, jump, items.size) {
        snapshotFlow { scroll.maxValue }.first { it > 0 }
        if (first.value) { scroll.scrollTo(targetPx); first.value = false }
        else if (abs(scroll.value - targetPx) > 1) scroll.animateScrollTo(targetPx)
    }
    LaunchedEffect(scroll.isScrollInProgress) {
        if (!first.value && !scroll.isScrollInProgress) {
            val idx = (scroll.value / rowPx).roundToInt().coerceIn(0, last)
            val snapPx = (idx * rowPx).roundToInt()
            if (abs(scroll.value - snapPx) > 1) scroll.animateScrollTo(snapPx)
            val v = items[idx].second
            if (v != selected) onPick(v)
        }
    }
    Box(Modifier.weight(1f).height(CAL_VISIBLE_H_DP.dp).clip(RoundedCornerShape(8.dp))) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(CAL_PAD_DP.dp))
            items.forEach { (label, v) ->
                val on = v == selected
                Box(Modifier.fillMaxWidth().height(CAL_ROW_H_DP.dp).clickable(
                    interactionSource = interactionSource, indication = LocalIndication.current,
                    onClick = { onPick(v) }
                ), contentAlignment = Alignment.Center) {
                    Text(label, fontSize = if (on) 19.sp else 17.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                        color = if (on) Color(0xFF111111) else Color(0xFFC8C8CC))
                }
            }
            Spacer(Modifier.height(CAL_PAD_DP.dp))
        }
    }
}
