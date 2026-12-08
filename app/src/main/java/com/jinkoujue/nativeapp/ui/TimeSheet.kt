package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.theme.*
import kotlin.math.roundToInt

/** 时间选择弹窗：公历滚轮（年/月/日/时/分）。仅支持公历。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val initial = parseTime(vm.time.value)
    var year by remember { mutableStateOf(initial[0]) }
    var month by remember { mutableStateOf(initial[1]) }
    var day by remember { mutableStateOf(initial[2]) }
    var hour by remember { mutableStateOf(initial[3]) }
    var minute by remember { mutableStateOf(initial[4]) }
    var input by remember { mutableStateOf("") }
    val thisYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

    BottomSheet(onDismiss = onDismiss) {
        SheetTitleRow("起课时间")
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("如 199003270255", fontSize = 13.sp) },
                modifier = Modifier.weight(1f).height(52.dp),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp)
            )
            Button(
                onClick = {
                    val s = input.filter { it.isDigit() }
                    if (s.length >= 10) {
                        year = s.substring(0, 4).toIntOrNull() ?: year
                        month = s.substring(4, 6).toIntOrNull() ?: month
                        day = s.substring(6, 8).toIntOrNull() ?: day
                        hour = s.substring(8, 10).toIntOrNull() ?: hour
                        if (s.length >= 12) minute = s.substring(10, 12).toIntOrNull() ?: minute
                    }
                },
                modifier = Modifier.height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardColor),
                shape = RoundedCornerShape(10.dp)
            ) { Text("查询", fontSize = 14.sp, color = RedPrimary) }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Wheel(1950..thisYear + 10, year) { year = it; day = day.coerceAtMost(daysInMonth(year, month)) }
            Wheel(1..12, month) { month = it; day = day.coerceAtMost(daysInMonth(year, month)) }
            Wheel(1..daysInMonth(year, month), day) { day = it }
            Wheel(0..23, hour) { hour = it }
            Wheel(0..59, minute) { minute = it }
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = {
                val now = parseTime(vm.nowStr())
                year = now[0]; month = now[1]; day = now[2]; hour = now[3]; minute = now[4]
            }, modifier = Modifier.weight(1f)) { Text("今日", fontSize = 15.sp, color = Ink) }
            Button(onClick = {
                vm.time.value = fmtTime(year, month, day, hour, minute)
                onDismiss()
            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) {
                Text("确定", fontSize = 15.sp)
            }
        }
    }
}

/**
 * 单列滚轮：顶部/底部各留 66dp，行高 44dp，可视高 176dp。
 * 滚动到第 i 项居中时 scrollState.value == i*44，故居中项 = round(value/44)。
 * 1) 打开/外部改值时滚到选中项。
 * 2) 手动滑动停止后自动把居中项作为选中值，无需再点一下。
 */
@Composable
private fun RowScope.Wheel(range: IntRange, selected: Int, onPick: (Int) -> Unit) {
    val scroll = rememberScrollState()
    val last = (range.count() - 1).coerceAtLeast(0)
    val target = (selected - range.first).coerceIn(0, last)
    val targetPx = target * 44
    val first = remember { mutableStateOf(true) }

    // 首次无动画定位到选中项；外部值变化（今日/查询/天数联动）时带动画滚回居中。
    LaunchedEffect(targetPx) {
        if (first.value) {
            scroll.scrollTo(targetPx)
            first.value = false
        } else if (scroll.value != targetPx) {
            scroll.animateScrollTo(targetPx)
        }
    }
    // 滑动停止后自动选中居中项（初始化完成前不响应，避免误选首项）。
    LaunchedEffect(scroll.isScrollInProgress, first.value) {
        if (!first.value && !scroll.isScrollInProgress) {
            val idx = (scroll.value / 44f).roundToInt().coerceIn(0, last)
            val v = range.elementAt(idx)
            if (v != selected) onPick(v)
        }
    }

    Column(
        Modifier
            .weight(1f)
            .height(176.dp)
            .verticalScroll(scroll),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(66.dp))
        range.forEach { v ->
            val on = v == selected
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable { onPick(v) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    v.toString().padStart(2, '0'),
                    fontSize = if (on) 19.sp else 17.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = if (on) Color(0xFF111111) else Color(0xFFC8C8CC)
                )
            }
        }
        Spacer(Modifier.height(66.dp))
    }
}

private fun parseTime(s: String): IntArray {
    val m = Regex("(\\d{4})-(\\d{2})-(\\d{2}) (\\d{2}):(\\d{2})").find(s)
    return if (m != null) intArrayOf(
        m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(),
        m.groupValues[4].toInt(), m.groupValues[5].toInt()
    ) else {
        val d = java.util.Calendar.getInstance()
        intArrayOf(
            d.get(java.util.Calendar.YEAR), d.get(java.util.Calendar.MONTH) + 1,
            d.get(java.util.Calendar.DAY_OF_MONTH), d.get(java.util.Calendar.HOUR_OF_DAY),
            d.get(java.util.Calendar.MINUTE)
        )
    }
}

private fun fmtTime(y: Int, mo: Int, d: Int, h: Int, mi: Int): String =
    "$y-${mo.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')} ${h.toString().padStart(2, '0')}:${mi.toString().padStart(2, '0')}"

private fun daysInMonth(y: Int, m: Int): Int = java.util.Calendar.getInstance().apply {
    set(y, m - 1, 1)
}.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
