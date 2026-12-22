package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

// 滚轮几何：可视窗高 = 上下留白 + 一行高，保证选中行落在可视窗正中。
private const val ROW_H_DP = 44
private const val PAD_DP = 66
private const val VISIBLE_H_DP = PAD_DP * 2 + ROW_H_DP   // 176

/** 时间选择弹窗：公历滚轮（年/月/日/时/分）。仅支持公历。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    // 每次打开弹窗都以“当下实时时间”为基准，而不是表单里可能已过时的时间。
    // 用户可能打开 APP 一段时间后才起课，起课默认时间应是点开弹窗的当下。
    val initial = parseTime(vm.nowStr())
    var year by remember { mutableStateOf(initial[0]) }
    var month by remember { mutableStateOf(initial[1]) }
    var day by remember { mutableStateOf(initial[2]) }
    var hour by remember { mutableStateOf(initial[3]) }
    var minute by remember { mutableStateOf(initial[4]) }
    var input by remember { mutableStateOf("") }
    // 外部改值计数器：点「今日 / 查询」时递增，强制各列重新滚到选中行（即使值恰好没变）。
    var jump by remember { mutableIntStateOf(0) }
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
                        jump++
                    }
                },
                modifier = Modifier.height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardColor),
                shape = RoundedCornerShape(10.dp)
            ) { Text("查询", fontSize = 14.sp, color = RedPrimary) }
        }
        Spacer(Modifier.height(8.dp))

        // 居中选中框：五列共用同一条水平线，视觉上明确“选中状态夹在同一行”。
        Box(Modifier.fillMaxWidth().height(VISIBLE_H_DP.dp)) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(ROW_H_DP.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RedSoft.copy(alpha = 0.12f))
                    .border(1.dp, RedSoft, RoundedCornerShape(8.dp))
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Wheel(1950..thisYear + 10, year, jump) { year = it; day = day.coerceAtMost(daysInMonth(year, month)) }
                Wheel(1..12, month, jump) { month = it; day = day.coerceAtMost(daysInMonth(year, month)) }
                Wheel(1..daysInMonth(year, month), day, jump) { day = it }
                Wheel(0..23, hour, jump) { hour = it }
                Wheel(0..59, minute, jump) { minute = it }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = {
                val now = parseTime(vm.nowStr())
                year = now[0]; month = now[1]; day = now[2]; hour = now[3]; minute = now[4]
                jump++
            }, modifier = Modifier.weight(1f)) { Text("今日", fontSize = 15.sp, color = Ink) }
            Button(onClick = {
                vm.form.time.value = fmtTime(year, month, day, hour, minute)
                onDismiss()
            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) {
                Text("确定", fontSize = 15.sp)
            }
        }
    }
}

/**
 * 单列滚轮。
 * 关键：ScrollState.value / maxValue 都是「像素」，而行高是 dp —— 必须用
 * LocalDensity 换算成像素。旧代码用 target * 44（把 44dp 当 44px），
 * 高密度屏一行实际 ~130px，只滚 44px 就会停在起始年份附近，且自动选中
 * 与「今日」跳转全部算错行。
 * 1) 等布局测量完成后定位到选中行（首次无动画，外部改值带动画）。
 * 2) 手动滑动停止后自动吸附并选中居中行，保证五列选中状态在同一水平线。
 */
@Composable
private fun RowScope.Wheel(
    range: IntRange,
    selected: Int,
    jump: Int,
    onPick: (Int) -> Unit
) {
    val rowPx = with(LocalDensity.current) { ROW_H_DP.dp.toPx() }
    val scroll = rememberScrollState()
    val last = (range.count() - 1).coerceAtLeast(0)
    val target = (selected - range.first).coerceIn(0, last)
    val targetPx = (target * rowPx).roundToInt()
    val first = remember { mutableStateOf(true) }

    // maxValue 在首次组合时为 0（内容还没测量），此时 scrollTo 会被 clamp 到 0。
    // 等它 > 0 再定位，确保「打开即选中当前时间」和「今日跳转」真正生效。
    LaunchedEffect(targetPx, jump) {
        snapshotFlow { scroll.maxValue }.first { it > 0 }
        if (first.value) {
            scroll.scrollTo(targetPx)
            first.value = false
        } else if (abs(scroll.value - targetPx) > 1) {
            scroll.animateScrollTo(targetPx)
        }
    }

    // 滑动停止 → 无条件吸附到最近整行（即使选中值没变也要对齐，否则会停在半行位置，
    // 选中框与数字视觉错位）→ 回写选中值。只有位置确实偏离才 animateScrollTo，避免循环。
    LaunchedEffect(scroll.isScrollInProgress) {
        if (!first.value && !scroll.isScrollInProgress) {
            val idx = (scroll.value / rowPx).roundToInt().coerceIn(0, last)
            val snapPx = (idx * rowPx).roundToInt()
            if (abs(scroll.value - snapPx) > 1) scroll.animateScrollTo(snapPx)
            val v = range.elementAt(idx)
            if (v != selected) onPick(v)
        }
    }

    Box(
        Modifier
            .weight(1f)
            .height(VISIBLE_H_DP.dp)
            .clip(RoundedCornerShape(8.dp))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(PAD_DP.dp))
            range.forEach { v ->
                val on = v == selected
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(ROW_H_DP.dp)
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
            Spacer(Modifier.height(PAD_DP.dp))
        }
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
