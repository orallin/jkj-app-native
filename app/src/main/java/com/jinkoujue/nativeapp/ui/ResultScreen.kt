package com.jinkoujue.nativeapp.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.core.Jinkoujue

@Suppress("UNCHECKED_CAST")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val result = vm.lastResult.value
    var duanOpen by remember { mutableStateOf(false) }
    var quangongOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("课式") }, navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            })
        }
    ) { pad ->
        if (result == null) {
            Box(Modifier.padding(pad).fillMaxSize(), Alignment.Center) { Text("请先排盘") }
            return@Scaffold
        }
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("日期：${vm.time.value}", fontSize = 14.sp)
            Text("占问：${vm.question.value.ifEmpty { "（未填写占问）" }}", fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) { KeCard(result) }
            }
            Spacer(Modifier.height(10.dp))

            // 神煞分位
            val fenwei = result["神煞分位"] as Map<String, List<String>>
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    listOf("人煞", "贵煞", "将煞", "地煞").forEach { wei ->
                        val vals = fenwei[wei]
                        val valsText = if (vals.isNullOrEmpty()) "" else vals.joinToString("、")
                        Text("$wei：$valsText", fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            // 五动 / 三动
            val dong = result["动象"] as Map<String, Any>
            val wu = dong["五动"] as List<String>
            val wdg = dong["五动天干"] as List<String>
            val san = dong["三动"] as List<String>
            val openParen = "("
            val wuShort = wu.map { it.split(openParen)[0] }.joinToString("、").ifEmpty { "无" }
            val sanShort = san.map { it.split(openParen)[0] }.joinToString("、").ifEmpty { "无" }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("五动：$wuShort", fontSize = 14.sp)
                    val wdgText = wdg.joinToString("、")
                    if (wdg.isNotEmpty()) Text("五动·天干：$wdgText", fontSize = 14.sp)
                    Text("三动：$sanShort", fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(10.dp))

            // 断课参考（折叠）
            Card(Modifier.fillMaxWidth()) {
                Column {
                    Row(Modifier.fillMaxWidth().clickable { duanOpen = !duanOpen }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("断课参考", fontSize = 15.sp)
                        Text(if (duanOpen) "▴" else "▾")
                    }
                    if (duanOpen) DuankeBody(result)
                }
            }
            Spacer(Modifier.height(14.dp))

            // 操作栏
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { quangongOpen = true }, modifier = Modifier.weight(1f)) { Text("全宫", fontSize = 12.sp) }
                Button(onClick = {
                    val text = Jinkoujue.fmtText(result).split("── 断课参考")[0]
                    val manager = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    manager.setPrimaryClip(android.content.ClipData.newPlainText("课式", text))
                    Toast.makeText(ctx, "课式已复制", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.weight(1f)) { Text("复制", fontSize = 12.sp) }
                Button(onClick = { val a = vm.saveCurrent(); Toast.makeText(ctx, "已保存：${a.question}", Toast.LENGTH_SHORT).show() },
                    modifier = Modifier.weight(1f)) { Text("保存", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(10.dp))

            // 更换地分
            Text("更换地分", fontSize = 14.sp)
            AppViewModel.ZHI_LIST.chunked(6).forEach { chunk ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    chunk.forEach { z ->
                        FilterChip(selected = z == vm.difeng.value, onClick = { vm.switchDifeng(z) }, label = { Text(z) })
                    }
                }
            }
        }
    }

    if (quangongOpen) {
        QuangongDialog(vm = vm, onDismiss = { quangongOpen = false }, onPick = { quangongOpen = false })
    }
}

@Suppress("UNCHECKED_CAST")
@Composable
fun DuankeBody(result: Map<String, Any>) {
    val yw = (result["用爻"] as Map<String, Any>)["位置"] as String
    val rule = (result["用爻"] as Map<String, Any>)["rule"] as String
    val rushi = result["入式歌"] as List<Map<String, String>>
    val mainR = rushi.filter { (it["层"] ?: "主") == "主" }
    val ganR = rushi.filter { it["层"] == "天干" }
    val geshi = result["格局"] as List<Map<String, String>>
    val jg = result["五行聚管"]
    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
        Text("用爻：$yw（$rule）", fontSize = 14.sp)
        if (mainR.isNotEmpty()) {
            Text("入式歌：", fontSize = 14.sp)
            mainR.forEach { Text("· ${it["歌诀"]}", fontSize = 14.sp) }
        }
        if (ganR.isNotEmpty()) {
            Text("入式歌·天干：", fontSize = 14.sp)
            ganR.forEach { Text("· ${it["歌诀"]}", fontSize = 14.sp) }
        }
        Text("格局：", fontSize = 14.sp)
        if (geshi.isNotEmpty()) geshi.forEach { Text("· ${it["格局"]}：${it["依据"]}，${it["主断"]}", fontSize = 14.sp) }
        else Text("· 无典型格局", fontSize = 14.sp)
        if (jg is Map<*, *> && jg.isNotEmpty()) {
            Text("五行聚管：${jg["组合"]}（${jg["依据"]}）：${jg["主断"]}", fontSize = 14.sp)
        } else {
            Text("五行聚管：古诀未载，按聚行之势与余行生克参断", fontSize = 14.sp)
        }
    }
}
