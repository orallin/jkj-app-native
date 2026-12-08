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
import com.jinkoujue.nativeapp.core.Jinkoujue
import com.jinkoujue.nativeapp.theme.RedSoft

private val QG_LAYOUT = listOf(
    Triple("巳", 1, 1), Triple("午", 1, 2), Triple("未", 1, 3), Triple("申", 1, 4),
    Triple("辰", 2, 1), Triple("酉", 2, 4),
    Triple("卯", 3, 1), Triple("戌", 3, 4),
    Triple("寅", 4, 1), Triple("丑", 4, 2), Triple("子", 4, 3), Triple("亥", 4, 4)
)

private fun qgWangColor(v: String) = if (v == "旺" || v == "死") Color(0xFFC0392B) else Color(0xFF222222)

@Suppress("UNCHECKED_CAST")
@Composable
fun QuangongDialog(vm: AppViewModel, onDismiss: () -> Unit, onPick: () -> Unit) {
    ScrimDialog(
        onDismiss,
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
                                // 去掉格间 padding，宫位紧贴（对齐 web 的 1px 紧密网格）
                                Modifier.weight(1f).height(96.dp)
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

@Suppress("UNCHECKED_CAST")
@Composable
private fun QuangongCell(vm: AppViewModel, z: String) {
    val opts = vm.buildOpts().toMutableMap(); opts["difeng"] = z
    val r = Jinkoujue.build(opts)
    val f = r["四位"] as Map<String, Any>
    val w = r["旺衰"] as Map<String, Any>
    val shen = f["贵神"] as Map<String, Any>
    val jiang = f["将神"] as Map<String, Any>

    // 与 web 每格 .qg-cell 的 4 列独立 grid 等价：列是主体，四行共享同一套列宽。
    // 列1 天干｜列2 核心支（人元·贵神支·将神支·地分竖直对齐）｜列3 神名｜列4 旺衰。
    // 人元/地分无天干 → 天干列对应行留空。
    val gan = listOf("", (shen["干支"] as String).substring(0, 1), jiang["干"] as String, "")
    val zhi = listOf(f["人元"] as String, shen["支"] as String, jiang["支"] as String, f["地分"] as String)
    val shenName = listOf(
        "",
        if (shen["支"] == "丑") "贵人" else (shen["全名"] as String),
        Jinkoujue.JIANG_NAMES[jiang["支"] as String] ?: "",
        ""
    )
    val wang = listOf(
        (w["人元"] as Map<String, Any>)["旺衰"] as String,
        (w["贵神"] as Map<String, Any>)["旺衰"] as String,
        (w["将神"] as Map<String, Any>)["旺衰"] as String,
        (w["地分"] as Map<String, Any>)["旺衰"] as String
    )
    val rowH = 21.dp // web line-height 1.5 × 14px ≈ 21px
    // 对齐 web .qg-cell 的 padding:4px 2px（上下 4dp、左右 2dp）
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 2.dp)) {
        // 列1 天干 14dp，居中；web wxSpan 只着色不加粗
        Column(Modifier.width(14.dp)) {
            gan.forEach { t -> Box(Modifier.height(rowH).fillMaxWidth(), Alignment.Center) { WxText(t, 14) } }
        }
        // 列2 核心支 14dp，居中——人元/贵神支/将神支/地分竖直对齐同一列
        Column(Modifier.width(14.dp)) {
            zhi.forEach { t -> Box(Modifier.height(rowH).fillMaxWidth(), Alignment.Center) { WxText(t, 14) } }
        }
        // 列3 神名 1fr，左对齐 + 4dp，超长省略
        Column(Modifier.weight(1f)) {
            shenName.forEach { t ->
                Box(Modifier.height(rowH).fillMaxWidth(), Alignment.CenterStart) {
                    Text(t, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
        // 列4 旺衰 14dp，右对齐
        Column(Modifier.width(14.dp)) {
            wang.forEach { t ->
                Box(Modifier.height(rowH).fillMaxWidth(), Alignment.CenterEnd) {
                    Text(t, fontSize = 14.sp, color = qgWangColor(t), textAlign = TextAlign.End, maxLines = 1)
                }
            }
        }
    }
}
