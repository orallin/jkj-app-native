package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.jinkoujue.nativeapp.core.Jinkoujue
import com.jinkoujue.nativeapp.theme.RedSoft

private val QG_LAYOUT = listOf(
    Triple("巳", 1, 1), Triple("午", 1, 2), Triple("未", 1, 3), Triple("申", 1, 4),
    Triple("辰", 2, 1), Triple("酉", 2, 4),
    Triple("卯", 3, 1), Triple("戌", 3, 4),
    Triple("寅", 4, 1), Triple("丑", 4, 2), Triple("子", 4, 3), Triple("亥", 4, 4)
)

private fun qgWangColor(v: String) = if (v == "旺" || v == "死") Color(0xFFC0392B) else Color(0xFF222222)

@Composable
private fun QgRow(gan: String, zhi: String, shenName: String, wang: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WxText(gan, 14, true)
        Spacer(Modifier.width(4.dp))
        WxText(zhi, 14, true)
        Text(shenName, fontSize = 12.sp, textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(end = 2.dp), maxLines = 1)
        Text(wang, fontSize = 14.sp, color = qgWangColor(wang))
    }
}

@Suppress("UNCHECKED_CAST")
@Composable
fun QuangongDialog(vm: AppViewModel, onDismiss: () -> Unit, onPick: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .background(Color.White, RoundedCornerShape(14.dp))
                .padding(12.dp)
                .width(352.dp)
        ) {
            for (r in 1..4) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 1..4) {
                        val cell = QG_LAYOUT.find { it.second == r && it.third == c }
                        when {
                            cell != null -> Box(
                                Modifier.weight(1f).height(96.dp).padding(2.dp)
                                    .background(if (cell.first == vm.difeng.value) RedSoft else Color.White)
                                    .border(1.dp, Color(0xFFE5E5E8))
                                    .clickable { vm.switchDifeng(cell.first); onPick() }
                            ) { QuangongCell(vm = vm, z = cell.first) }
                            r == 2 && c == 2 -> Box(
                                Modifier.weight(1f).height(96.dp).padding(4.dp),
                                Alignment.Center
                            ) {
                                Text("点击对应\n【十二宫位】\n可以切换地分", fontSize = 13.sp,
                                    color = Color(0xFF333333), textAlign = TextAlign.Center, lineHeight = 22.sp)
                            }
                            r in 2..3 && c in 2..3 -> Box(Modifier.weight(1f).height(96.dp))
                        }
                    }
                }
            }
        }
    }
}

@Suppress("UNCHECKED_CAST")
@Composable
private fun QuangongCell(vm: AppViewModel, z: String) {
    val opts = vm.buildOpts().toMutableMap(); opts["difeng"] = z
    val r = Jinkoujue.build(opts)
    val f = r["四位"] as Map<String, Any>
    val w = r["旺衰"] as Map<String, Any>
    val shen = f["贵神"] as Map<String, Any>
    val jiang = f["将神"] as Map<String, Any>
    Column(Modifier.fillMaxWidth().padding(2.dp)) {
        QgRow("", f["人元"] as String, "", (w["人元"] as Map<String, Any>)["旺衰"] as String)
        QgRow((shen["干支"] as String).substring(0, 1), shen["支"] as String,
            if (shen["支"] == "丑") "贵人" else (shen["全名"] as String), (w["贵神"] as Map<String, Any>)["旺衰"] as String)
        QgRow(jiang["干"] as String, jiang["支"] as String,
            Jinkoujue.JIANG_NAMES[jiang["支"] as String] ?: "", (w["将神"] as Map<String, Any>)["旺衰"] as String)
        QgRow("", f["地分"] as String, "", (w["地分"] as Map<String, Any>)["旺衰"] as String)
    }
}
