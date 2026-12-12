package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.core.Jinkoujue
import com.jinkoujue.nativeapp.theme.*

private val GAN_YY = Jinkoujue.GAN_YY
private val ZHI_YY = Jinkoujue.ZHI_YY

// web: .ke-line grid-template-columns: 44px 16px 20px 34px 16px 18px 16px 16px 1fr
private val COL_W = listOf(44f, 16f, 20f, 34f, 16f, 18f, 16f, 16f)

/**
 * 课式卡片，与 web 版 renderKe 一致。
 * onGanjue: 点击神将行/天干/动象时弹出歌诀 (title, text, center)
 */
@Suppress("UNCHECKED_CAST")
@Composable
fun KeCard(result: Map<String, Any>, onGanjue: (String, String, Boolean) -> Unit) {
    val p = result["四柱"] as Map<String, String>
    val f = result["四位"] as Map<String, Any>
    val w = result["旺衰"] as Map<String, Any>
    val yw = (result["用爻"] as Map<String, Any>)["位置"] as String
    val kong = (result["旬空"] as List<*>).map { it.toString() }.toSet()
    val big = (result["四大空亡"] as List<*>).map { it.toString() }.toSet()
    val bigShort = Jinkoujue.DA_KONG_WX[big.joinToString("")] ?: (big.joinToString("、").ifEmpty { "无" })
    val shen = f["贵神"] as Map<String, Any>
    val jiang = f["将神"] as Map<String, Any>
    val yj = (result["月将"] as Map<String, Any>)["支"] as String
    val nw = (w["人元"] as Map<String, Any>)["课内旺行"] as String
    // 四位生克主事：按课内五行算命中关系，点四位标签弹窗
    val wxOf = mapOf(
        "人元" to (w["人元"] as Map<String, Any>)["五行"] as String,
        "贵神" to (w["贵神"] as Map<String, Any>)["五行"] as String,
        "将神" to (w["将神"] as Map<String, Any>)["五行"] as String,
        "地分" to (w["地分"] as Map<String, Any>)["五行"] as String
    )
    val onWei: (String) -> Unit = { wei ->
        val text = weiPopupText(wei, result, wxOf)
        if (text.isNotEmpty()) onGanjue(GanjueText.WEI_TITLE[wei] ?: "${wei}生克主事", text, false)
    }

    fun mark(text: String): String {
        val parts = mutableListOf<String>()
        if (text.any { kong.contains(it.toString()) }) parts.add("空")
        if (text.any { big.contains(it.toString()) }) parts.add("大空（$bigShort）")
        return parts.joinToString(" ")
    }

    Column(Modifier.fillMaxWidth()) {
        // 四柱行（起课时间，天干只着色不弹窗）
        Row {
            WxText("${p["年"]}年 ${p["月"]}月 ${p["日"]}日 ${p["时"]}时", 15, true)
        }
        Spacer(Modifier.height(4.dp))
        // 标签（空亡:/四大空亡:/月将:/课内:）深灰，值保持红色，与 web .ke-kong-row 一致
        val kongValues = (result["旬空"] as List<*>).joinToString("、")
        Text(buildAnnotatedString {
            withStyle(SpanStyle(color = Ink)) { append("空亡:") }
            withStyle(SpanStyle(color = KongColor)) { append(kongValues) }
            withStyle(SpanStyle(color = Ink)) { append(" / 四大空亡:") }
            withStyle(SpanStyle(color = KongColor)) { append(bigShort) }
            withStyle(SpanStyle(color = Ink)) { append(" / 月将:") }
            withStyle(SpanStyle(color = KongColor)) { append(yj) }
            withStyle(SpanStyle(color = Ink)) { append(" / 课内:") }
            withStyle(SpanStyle(color = KongColor)) { append("${nw}旺") }
        }, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))

        // 人元（天干，显示在地支列）——点本字弹天干信息；只有点「人元」标签弹生克主事
        KeLine("人元：", "", f["人元"] as String, "", yySym(GAN_YY[(f["人元"] as String)[0]] ?: ""),
            (w["人元"] as Map<String, Any>)["五行"] as String, (w["人元"] as Map<String, Any>)["旺衰"] as String,
            yw == "人元", mark(f["人元"] as String), null, onGanjue, zhiAsGan = true,
            onWeiClick = { onWei("人元") })
        // 贵神（整行可点，弹贵神歌诀）
        val guiName = if (shen["支"] == "丑") "贵人" else (shen["全名"] as String)
        val guiText = Jinkoujue.GUI_GEJUE[shen["简称"] as String] ?: "（暂无该贵神歌诀）"
        KeLine("贵神：", shen["干支"]?.toString()?.substring(0, 1) ?: "", shen["支"] as String,
            guiName, shen["阴阳"] as String, (w["贵神"] as Map<String, Any>)["五行"] as String,
            (w["贵神"] as Map<String, Any>)["旺衰"] as String, yw == "贵神", mark(shen["干支"] as String),
            { onGanjue(guiName, guiText, true) }, onGanjue, onWeiClick = { onWei("贵神") })
        // 将神（整行可点，弹将神歌诀）
        val jiangName = Jinkoujue.JIANG_NAMES[jiang["支"] as String] ?: (jiang["支"] as String)
        val jiangText = Jinkoujue.JIANG_GEJUE[jiang["支"] as String] ?: "（暂无该将神歌诀）"
        KeLine("将神：", jiang["干"] as String, jiang["支"] as String,
            jiangName, ZHI_YY[(jiang["支"] as String)[0]] ?: "",
            (w["将神"] as Map<String, Any>)["五行"] as String, (w["将神"] as Map<String, Any>)["旺衰"] as String,
            yw == "将神", mark(jiang["干支"] as String), { onGanjue(jiangName, jiangText, true) }, onGanjue,
            onWeiClick = { onWei("将神") })
        // 地分
        KeLine("地分：", "", f["地分"] as String, "", yySym(ZHI_YY[(f["地分"] as String)[0]] ?: ""),
            (w["地分"] as Map<String, Any>)["五行"] as String, (w["地分"] as Map<String, Any>)["旺衰"] as String,
            yw == "地分", mark(f["地分"] as String), null, onGanjue, onWeiClick = { onWei("地分") })

        Spacer(Modifier.height(10.dp))
        // 神煞分位：名字可点击弹歌诀，字号/字重/颜色与原来完全一致，不加下划线
        val fenwei = result["神煞分位"] as Map<String, List<String>>
        listOf("人煞", "贵煞", "将煞", "地煞").forEach { wei ->
            val vals = fenwei[wei].orEmpty()
            val shaText = buildAnnotatedString {
                append("$wei：")
                vals.forEachIndexed { idx, name ->
                    if (idx > 0) append("、")
                    val start = length
                    append(name)
                    addStringAnnotation(tag = "sha", annotation = name, start = start, end = length)
                }
            }
            ClickableText(
                text = shaText,
                style = TextStyle(fontSize = 14.sp),
                onClick = { offset ->
                    shaText.getStringAnnotations("sha", offset, offset).firstOrNull()?.let { hit ->
                        GanjueText.SHENSHA_INFO[hit.item]?.let { text -> onGanjue(hit.item, text, false) }
                    }
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        // 五动 / 三动
        val dong = result["动象"] as Map<String, Any>
        val wu = dong["五动"] as List<String>
        val wdg = dong["五动天干"] as List<String>
        val san = dong["三动"] as List<String>
        DongLine("五动", wu, onGanjue)
        if (wdg.isNotEmpty()) DongLine("五动(天干)", wdg, onGanjue)
        DongLine("三动", san, onGanjue)
    }
}

private fun yySym(v: String) = if (v == "阳" || v == "+") "+" else "-"

private val WEI_REL_RE = Regex("^(.+?)(生|克)(.+)$")

/** 四位生克主事：按课内五行判定命中，文案取自 GanjueText.WEI_SHENGKE */
private fun weiShengkeText(wei: String, wx: Map<String, String>): String {
    val hits = (GanjueText.WEI_SHENGKE[wei] ?: emptyList()).filter { item ->
        val m = WEI_REL_RE.matchEntire(item.rel) ?: return@filter false
        val sub = GanjueText.WEI_ALIAS[m.groupValues[1]] ?: return@filter false
        val obj = GanjueText.WEI_ALIAS[m.groupValues[3]] ?: return@filter false
        val a = wx[sub] ?: return@filter false
        val b = wx[obj] ?: return@filter false
        if (sub != wei) return@filter false
        if (m.groupValues[2] == "生") GanjueText.WX_SHENG[a] == b else GanjueText.WX_KE[a] == b
    }.map { it.rel + "：" + it.text }
    return hits.joinToString("\n")
}

/** 贵神干支 / 将神干支五行关系，只取命中的一条 */
private fun weiGanzhiText(wei: String, f: Map<String, Any>): String {
    if (wei != "贵神" && wei != "将神") return ""
    val obj = f[wei] as? Map<String, Any> ?: return ""
    val gan = (obj["干"] as? String) ?: (obj["干支"] as? String)?.substring(0, 1) ?: return ""
    val zhi = obj["支"] as? String ?: return ""
    val a = Jinkoujue.GAN_WX[gan[0]] ?: return ""
    val b = Jinkoujue.ZHI_WX[zhi[0]] ?: return ""
    val rel = when {
        GanjueText.WX_KE[a] == b -> "干克支"
        GanjueText.WX_SHENG[a] == b -> "干生支"
        GanjueText.WX_KE[b] == a -> "支克干"
        GanjueText.WX_SHENG[b] == a -> "支生干"
        else -> "干支比"
    }
    return rel + "：" + (GanjueText.GANZHI_SHENGKE[rel] ?: "")
}

/** 该位关联的三动五动，纯文本不挂点击 */
private fun weiDongText(wei: String, result: Map<String, Any>): String {
    val d = result["动象"] as? Map<String, Any> ?: return ""
    val condMap = GanjueText.WEI_DONG_COND[wei] ?: emptyMap()
    return listOf("五动" to "五动", "五动天干" to "五动(天干)", "三动" to "三动").mapNotNull { (key, label) ->
        val allow = condMap[key] ?: emptyList()
        val names = (d[key] as? List<*>)?.mapNotNull { item ->
            val s = item.toString()
            val m = Regex("\\(([^)]+)\\)").find(s) ?: return@mapNotNull null
            if (allow.contains(m.groupValues[1])) s.substringBefore("(") else null
        }.orEmpty()
        if (names.isEmpty()) null else label + "：" + names.joinToString("、")
    }.joinToString("\n")
}

/** 四位弹窗全文：生克主事 →（空行）干支关系 →（空行）三动五动 */
private fun weiPopupText(wei: String, result: Map<String, Any>, wx: Map<String, String>): String {
    val lines = mutableListOf<String>()
    val sk = weiShengkeText(wei, wx)
    if (sk.isNotEmpty()) lines.add(sk)
    val gz = weiGanzhiText(wei, result["四位"] as Map<String, Any>)
    if (gz.isNotEmpty()) lines.add(gz)
    val dong = weiDongText(wei, result)
    if (dong.isNotEmpty()) { if (lines.isNotEmpty()) lines.add(""); lines.add(dong) }
    return lines.joinToString("\n")
}

@Composable
private fun DongLine(label: String, arr: List<String>, onGanjue: (String, String, Boolean) -> Unit) {
    val items = arr.map { it.split("(")[0] }
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.Top) {
        Text("$label：", fontSize = 14.sp)
        FlowChips(items, onGanjue)
    }
}

@Composable
private fun FlowChips(items: List<String>, onGanjue: (String, String, Boolean) -> Unit) {
    if (items.isEmpty()) { Text("无", fontSize = 14.sp); return }
    // 用简单的流式换行：每 4 个一行
    items.chunked(4).forEach { chunk ->
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            chunk.forEach { name ->
                val info = GanjueText.DONG_INFO[name]
                Text(name, fontSize = 14.sp, color = RedPrimary,
                    modifier = Modifier.clickable(enabled = info != null) {
                        if (info != null) onGanjue(name, info.full, info.center)
                    })
            }
        }
    }
}

@Composable
private fun KeLine(
    label: String, gan: String, zhi: String, name: String, yin: String, wx: String, wang: String,
    isYong: Boolean, kongMark: String, onRowClick: (() -> Unit)?, onGanjue: (String, String, Boolean) -> Unit,
    zhiAsGan: Boolean = false, onWeiClick: (() -> Unit)? = null
) {
    // 点击分区（严格分离，避免点地支/神名误弹天干窗）：
    // - 天干列：仅天干字可点，弹天干所主（GAN_INFO）
    // - 地支列与神名列：点击弹对应的贵神/将神「名字＋歌诀」（onRowClick）
    // 不在整行 Row 上挂 clickable，否则点击区域互相覆盖、天干 Text 溢出时会吃掉地支点击。
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 列 1：标签 44——点标签弹「人元/贵神/将神/地分生克主事」
        Text(label, fontSize = 14.sp, modifier = Modifier.width(COL_W[0].dp)
            .then(if (onWeiClick != null) Modifier.clickable { onWeiClick() } else Modifier))
        // 列 2：天干 16（仅天干字可点，clip 限制点击区不外溢到地支）
        Box(
            Modifier
                .width(COL_W[1].dp)
                .clip(RectangleShape),
            contentAlignment = Alignment.Center
        ) {
            if (gan.isNotEmpty()) {
                val canGan = GanjueText.GAN_INFO[gan] != null
                Text(gan, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    color = if (canGan) wxColor(Jinkoujue.GAN_WX[gan[0]] ?: "") else Ink,
                    modifier = Modifier
                        .width(COL_W[1].dp)
                        .then(if (canGan) Modifier.clickable {
                            GanjueText.GAN_INFO[gan]?.let { onGanjue(gan, it, false) }
                        } else Modifier))
            }
        }
        // 列 3：地支 20（c-zhi padding-left 5）
        // 人元行：人元是天干（落在此列），点它弹天干所主（zhiAsGan）；
        // 贵神/将神行：点地支弹神将名字＋歌诀（onRowClick）；地分行不可点。
        val zhiClick: (() -> Unit)? = when {
            zhiAsGan && GanjueText.GAN_INFO[zhi] != null -> {
                { GanjueText.GAN_INFO[zhi]?.let { onGanjue(zhi, it, false) } }
            }
            onRowClick != null -> onRowClick
            else -> null
        }
        Box(
            Modifier
                .width(COL_W[2].dp)
                .then(if (zhiClick != null) Modifier.clickable { zhiClick() } else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (zhi.isNotEmpty()) WxText(zhi, 14, true)
        }
        // 列 4：神名 34——点神名弹神将名字＋歌诀
        Text(name, fontSize = 12.sp,
            modifier = Modifier
                .width(COL_W[3].dp)
                .then(if (onRowClick != null) Modifier.clickable { onRowClick() } else Modifier),
            maxLines = 1)
        // 列 5：用 16
        Box(Modifier.width(COL_W[4].dp), contentAlignment = Alignment.Center) {
            if (isYong) Text("用", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RedPrimary)
        }
        // 列 6：阴阳 18
        Text(yySym(yin), fontSize = 14.sp, modifier = Modifier.width(COL_W[5].dp), textAlign = TextAlign.Center)
        // 列 7：五行 16
        Text(wx, fontSize = 14.sp, modifier = Modifier.width(COL_W[6].dp), textAlign = TextAlign.Center, color = wxColor(wx))
        // 列 8：旺衰 16
        Text(wang, fontSize = 14.sp, modifier = Modifier.width(COL_W[7].dp), textAlign = TextAlign.Center)
        // 列 9：空亡标记（1fr）
        if (kongMark.isNotEmpty()) Text(kongMark, fontSize = 13.sp, color = KongColor)
    }
}
