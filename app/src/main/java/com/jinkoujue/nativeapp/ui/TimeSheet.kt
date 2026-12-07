package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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

/** 时间选择弹窗：公历滚轮（年/月/日/时/分）+ 农历/干支占位提示。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    var cal by remember { mutableStateOf("gregorian") } // gregorian / lunar / ganzhi
    val initial = parseTime(vm.time.value)
    var year by remember { mutableIntStateOf(initial[0]) }
    var month by remember { mutableIntStateOf(initial[1]) }
    var day by remember { mutableIntStateOf(initial[2]) }
    var hour by remember { mutableIntStateOf(initial[3]) }
    var minute by remember { mutableIntStateOf(initial[4]) }
    var input by remember { mutableStateOf("") }

    BottomSheet(onDismiss = onDismiss) {
        SheetTitleRow("起课时间")
        Spacer(Modifier.height(12.dp))

        // 公历 / 农历 / 干支 tabs
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
            listOf("gregorian" to "公历", "lunar" to "农历", "ganzhi" to "干支").forEachIndexed { idx, (key, label) ->
                val on = cal == key
                val shape = when (idx) {
                    0 -> RoundedCornerShape(topStart = 9.dp, bottomStart = 9.dp)
                    2 -> RoundedCornerShape(topEnd = 9.dp, bottomEnd = 9.dp)
                    else -> RoundedCornerShape(0.dp)
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(shape)
                        .background(if (on) RedPrimary else CardColor)
                        .clickable { cal = key },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 14.sp, color = if (on) Color.White else Color(0xFF555555))
                }
            }
        }

        if (cal == "gregorian") {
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
                Wheel(year - 2..year + 2, year) { year = it; day = day.coerceAtMost(daysInMonth(year, month)) }
                Wheel(1..12, month) { month = it; day = day.coerceAtMost(daysInMonth(year, month)) }
                Wheel(1..daysInMonth(year, month), day) { day = it }
                Wheel(0..23, hour) { hour = it }
                Wheel(0..59, minute) { minute = it }
            }
            Spacer(Modifier.height(8.dp))
            Text("农历与干支输入待规划，当前仅支持公历", fontSize = 12.sp, color = Muted, modifier = Modifier.fillMaxWidth())
        } else {
            Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                Text("农历与干支输入待规划，当前仅支持公历", fontSize = 15.sp, color = Color(0xFF888888))
            }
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

@Composable
private fun RowScope.Wheel(range: IntRange, selected: Int, onPick: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (selected - range.first).coerceAtLeast(0))
    LazyColumn(
        state = state,
        modifier = Modifier.weight(1f).height(176.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item { Spacer(Modifier.height(66.dp)) }
        items(range.toList()) { v ->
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
        item { Spacer(Modifier.height(66.dp)) }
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
