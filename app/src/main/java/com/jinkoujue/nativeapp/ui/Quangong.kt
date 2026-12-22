package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.core.Jinkoujue
import com.jinkoujue.nativeapp.theme.RedSoft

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
        // 整宫为 4×4 网格：宫位紧贴，中间 2×2 是一整块空白说明区（对齐 web .qg-note grid-column:2/4;grid-row:2/4）
        // 分隔线规则：每条线只画一次（格子只画右+下，首行补上、首列补左），避免相邻两格各画一条导致叠成粗线/错位
        Column {
            // 第1行：巳 午 未 申（首行，全部补上边；首格巳补左边）
            Row(Modifier.fillMaxWidth()) {
                listOf("巳", "午", "未", "申").forEachIndexed { i, z ->
                    QgCellBox(vm, z, Modifier.weight(1f), onPick, drawTop = true, drawLeft = (i == 0))
                }
            }
            // 第2-3行：左列(辰/卯) + 中间说明(跨2列2行的整体，文字居中) + 右列(酉/戌)
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    // 辰为首列，补左边
                    QgCellBox(vm, "辰", Modifier.fillMaxWidth(), onPick, drawLeft = true)
                    QgCellBox(vm, "卯", Modifier.fillMaxWidth(), onPick, drawLeft = true)
                }
                // 说明区：补右边+下边（对应 web .qg-note 的 border-right/bottom），不占线位、居中
                Box(
                    Modifier.weight(2f).height(192.dp).qgGridLines(drawRight = true, drawBottom = true),
                    Alignment.Center
                ) {
                    Text(
                        "点击对应\n【十二宫位】\n可以切换地分",
                        fontSize = 13.sp,
                        color = Color(0xFF333333),
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                }
                Column(Modifier.weight(1f)) {
                    QgCellBox(vm, "酉", Modifier.fillMaxWidth(), onPick)
                    QgCellBox(vm, "戌", Modifier.fillMaxWidth(), onPick)
                }
            }
            // 第4行：寅 丑 子 亥（首格寅补左边）
            Row(Modifier.fillMaxWidth()) {
                listOf("寅", "丑", "子", "亥").forEachIndexed { i, z ->
                    QgCellBox(vm, z, Modifier.weight(1f), onPick, drawLeft = (i == 0))
                }
            }
        }
    }
}

private val QgLineColor = Color(0xFFE5E5E8)

/**
 * 宫位网格分隔线：默认只画「下边 + 右边」，与 web 的 .qg-cell border-right/bottom 一致。
 * 每条线只由一个格子绘制，相邻格不再各画一条，避免叠成 2dp 粗线或因权重舍入错位。
 * drawTop/drawLeft 仅供首行/首列补出整宫外框；说明区用它补右+下两条线。
 */
private fun Modifier.qgGridLines(
    drawTop: Boolean = false,
    drawLeft: Boolean = false,
    drawRight: Boolean = true,
    drawBottom: Boolean = true
) = this.drawBehind {
    val w = 1.dp.toPx()
    val hw = w / 2f
    val h = size.height
    val x = size.width
    // 线画在格子内侧边缘（中心内移半个线宽），确保整条线落在本格内，不被相邻格背景盖住
    if (drawTop) drawLine(QgLineColor, Offset(0f, hw), Offset(x, hw), w)
    if (drawLeft) drawLine(QgLineColor, Offset(hw, 0f), Offset(hw, h), w)
    if (drawRight) drawLine(QgLineColor, Offset(x - hw, 0f), Offset(x - hw, h), w)
    if (drawBottom) drawLine(QgLineColor, Offset(0f, h - hw), Offset(x, h - hw), w)
}

@Composable
private fun QgCellBox(
    vm: AppViewModel, z: String, modifier: Modifier, onPick: () -> Unit,
    drawTop: Boolean = false, drawLeft: Boolean = false
) {
    Box(
        modifier
            .height(96.dp)
            .background(if (z == vm.ke.difeng.value) RedSoft else Color.White)
            .qgGridLines(drawTop = drawTop, drawLeft = drawLeft, drawRight = true, drawBottom = true)
            .clickable { vm.switchDifeng(z); onPick() }
    ) { QuangongCell(vm = vm, z = z) }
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
