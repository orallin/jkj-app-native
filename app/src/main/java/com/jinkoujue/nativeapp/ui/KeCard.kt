package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.core.Jinkoujue
import com.jinkoujue.nativeapp.theme.Ink
import com.jinkoujue.nativeapp.theme.RedPrimary

private val GAN_YY = Jinkoujue.GAN_YY
private val ZHI_YY = Jinkoujue.ZHI_YY

fun wxColor(wx: String): Color = when (wx) {
    "木" -> Color(0xFF2E7D32)
    "火" -> Color(0xFFC62828)
    "土" -> Color(0xFF7A5C30)
    "金" -> Color(0xFFE8B400)
    "水" -> Color(0xFF1565C0)
    else -> Ink
}

@Composable
fun ColoredText(text: String, fontSize: Int = 15, bold: Boolean = false) {
    val ann = buildAnnotatedString {
        for (ch in text) {
            val wx = Jinkoujue.GAN_WX[ch] ?: Jinkoujue.ZHI_WX[ch]
            val color = if (wx != null) wxColor(wx) else Ink
            withStyle(SpanStyle(color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)) { append(ch) }
        }
    }
    Text(ann, fontSize = fontSize.sp)
}

@Composable
private fun KeLine(label: String, gz: String, name: String, yyv: String, wx: String, wang: String, isYong: Boolean, markText: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, modifier = Modifier.width(44.dp))
            ColoredText(gz, 14, true)
            if (name.isNotEmpty()) { Spacer(Modifier.width(6.dp)); Text(name, fontSize = 14.sp) }
            if (isYong) { Spacer(Modifier.width(6.dp)); Text("用", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RedPrimary) }
        }
        Row {
            Text("$yyv $wx $wang", fontSize = 14.sp)
            if (markText.isNotEmpty()) { Spacer(Modifier.width(8.dp)); Text(markText, fontSize = 13.sp, color = RedPrimary) }
        }
    }
}

@Suppress("UNCHECKED_CAST")
@Composable
fun KeCard(result: Map<String, Any>) {
    val p = result["四柱"] as Map<String, String>
    val f = result["四位"] as Map<String, Any>
    val w = result["旺衰"] as Map<String, Any>
    val yyMap = mapOf("阳" to "+", "阴" to "-")
    val yw = (result["用爻"] as Map<String, Any>)["位置"] as String
    val kong = (result["旬空"] as List<String>).toSet()
    val big = (result["四大空亡"] as List<String>).toSet()
    val bigShort = Jinkoujue.DA_KONG_WX[big.joinToString("")] ?: (big.joinToString("、").ifEmpty { "无" })
    val shen = f["贵神"] as Map<String, Any>
    val jiang = f["将神"] as Map<String, Any>
    val yj = (result["月将"] as Map<String, Any>)["支"] as String

    fun mark(text: String): String {
        val parts = mutableListOf<String>()
        if (text.any { kong.contains(it.toString()) }) parts.add("空")
        if (text.any { big.contains(it.toString()) }) parts.add("大空（$bigShort）")
        return parts.joinToString(" ")
    }
    val nw = (w["人元"] as Map<String, Any>)["课内旺行"] as String

    Column(Modifier.fillMaxWidth()) {
        Row { ColoredText("${p["年"]}年 ${p["月"]}月 ${p["日"]}日 ${p["时"]}时", 15, true) }
        Spacer(Modifier.height(4.dp))
        val kongText = (result["旬空"] as List<String>).joinToString("、")
        Text("空亡:$kongText / 四大空亡:$bigShort / 月将:$yj / 课内:${nw}旺", fontSize = 13.sp, color = RedPrimary)
        Spacer(Modifier.height(10.dp))
        KeLine("人元：", f["人元"] as String, "", yyMap[GAN_YY[(f["人元"] as String)[0]]]!!, (w["人元"] as Map<String, Any>)["五行"] as String, (w["人元"] as Map<String, Any>)["旺衰"] as String, yw == "人元", mark(f["人元"] as String))
        KeLine("贵神：", shen["干支"] as String, shen["全名"] as String, yyMap[shen["阴阳"] as String]!!, (w["贵神"] as Map<String, Any>)["五行"] as String, (w["贵神"] as Map<String, Any>)["旺衰"] as String, yw == "贵神", mark(shen["干支"] as String))
        KeLine("将神：", jiang["干支"] as String, Jinkoujue.JIANG_NAMES[jiang["支"] as String] ?: "", yyMap[ZHI_YY[(jiang["支"] as String)[0]]]!!, (w["将神"] as Map<String, Any>)["五行"] as String, (w["将神"] as Map<String, Any>)["旺衰"] as String, yw == "将神", mark(jiang["干支"] as String))
        KeLine("地分：", f["地分"] as String, "", yyMap[ZHI_YY[(f["地分"] as String)[0]]]!!, (w["地分"] as Map<String, Any>)["五行"] as String, (w["地分"] as Map<String, Any>)["旺衰"] as String, yw == "地分", mark(f["地分"] as String))
    }
}
