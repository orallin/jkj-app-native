package com.jinkoujue.nativeapp.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.data.Archive
import com.jinkoujue.nativeapp.data.ArchiveTransfer
import com.jinkoujue.nativeapp.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(vm: AppViewModel, onOpen: (Archive) -> Unit) {
    val ctx = LocalContext.current
    var archives by remember { mutableStateOf(vm.db.all()) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var editTarget by remember { mutableStateOf<Archive?>(null) }
    var deleteTarget by remember { mutableStateOf<Archive?>(null) }
    var editText by remember { mutableStateOf("") }
    var showTransfer by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTick) { archives = vm.db.all() }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val text = ArchiveTransfer.readFromUri(ctx, uri)
            val list = ArchiveTransfer.parseImport(text)
            val n = vm.db.importAll(list)
            refreshTick++
            Toast.makeText(ctx, "已导入 $n 条档案", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(ctx, "导入失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun doExport() {
        if (archives.isEmpty()) { Toast.makeText(ctx, "暂无档案可导出", Toast.LENGTH_SHORT).show(); return }
        val name = ArchiveTransfer.fileName()
        val uri = ArchiveTransfer.writeToDownloads(ctx, name, ArchiveTransfer.exportJson(archives))
        Toast.makeText(ctx, if (uri != null) "已导出到下载目录：$name" else "导出失败", Toast.LENGTH_LONG).show()
    }

    Column(Modifier.fillMaxSize().background(BgColor)) {
        TopTabBar()
        // 计数（右对齐）+ 导入导出
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val shown = archives.filter { vm.archiveGroup.value == "g_all" || it.gid == vm.archiveGroup.value }
            Text("共 ${shown.size} 条", fontSize = 14.sp, color = Muted, modifier = Modifier.weight(1f))
            Text("导入/导出 ▾", fontSize = 13.sp, color = RedPrimary, modifier = Modifier.clickable { showTransfer = true })
        }
        // 分组横条
        Column(Modifier.padding(horizontal = 16.dp)) {
            GroupBar(vm.groups.value, vm.archiveGroup.value, onSelect = { vm.archiveGroup.value = it }) { }
        }

        val shown = archives.filter { vm.archiveGroup.value == "g_all" || it.gid == vm.archiveGroup.value }
        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("暂无课式\n排盘后点击「保存」即可归档", fontSize = 15.sp, color = Color(0xFFB0B0B5), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                items(shown, key = { it.id }) { a ->
                    SwipeArchiveItem(
                        archive = a,
                        onOpen = { vm.loadArchive(a); onOpen(a) },
                        onEdit = { editTarget = a; editText = a.question },
                        onDelete = { deleteTarget = a }
                    )
                }
            }
        }
    }

    // 编辑弹窗（iOS 风格：标题 + 输入框 + 取消/确定）
    editTarget?.let { target ->
        IosDialog(title = "编辑", onDismiss = { editTarget = null }) {
            OutlinedTextField(
                value = editText, onValueChange = { editText = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), maxLines = 5
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IosButton("取消", RedPrimary, false, Modifier.weight(1f)) { editTarget = null }
                IosButton("确定", RedPrimary, true, Modifier.weight(1f)) {
                    vm.db.update(target.copy(question = editText.trim()))
                    editTarget = null
                    refreshTick++
                    Toast.makeText(ctx, "已修改占问", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    // 删除确认弹窗
    deleteTarget?.let { target ->
        IosDialog(title = "删除", onDismiss = { deleteTarget = null }) {
            Text("确定删除该记录吗？", fontSize = 16.sp, color = Ink, modifier = Modifier.padding(bottom = 12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IosButton("取消", RedPrimary, false, Modifier.weight(1f)) { deleteTarget = null }
                IosButton("确定", RedPrimary, true, Modifier.weight(1f)) {
                    vm.db.delete(target.id)
                    if (vm.currentRecordId.value == target.id) vm.currentRecordId.value = null
                    deleteTarget = null
                    refreshTick++
                    Toast.makeText(ctx, "已删除", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    // 导入/导出弹窗
    if (showTransfer) {
        CenterDialog("档案迁移", onDismiss = { showTransfer = false }) {
            Text("导出 JSON 到下载目录，可在新机导入；App 数据也会随换机助手/系统备份自动迁移。",
                fontSize = 13.sp, color = Muted)
            Spacer(Modifier.height(20.dp))
            Button(onClick = { doExport(); showTransfer = false }, Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) { Text("导出档案") }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")); showTransfer = false }, Modifier.fillMaxWidth()) {
                Text("导入档案", color = RedPrimary)
            }
        }
    }
}

@Composable
private fun SwipeArchiveItem(
    archive: Archive, onOpen: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit
) {
    var offset by remember { mutableFloatStateOf(0f) }
    val animated by animateFloatAsState(targetValue = offset)
    val actionsWidth = 152.dp
    // 关键：拖拽 offset 是像素，滑出阈值必须按像素算，否则高密度屏上 152dp 换算后
    // 卡片只滑出一小截，露出半个删除按钮。混合版 152px 是逻辑像素，两版对齐需转 px。
    val density = LocalDensity.current
    val actionsPx = with(density) { actionsWidth.toPx() }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF0F0F0))
    ) {
        // 底层编辑/删除按钮
        Row(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(actionsWidth)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF8A8A8F)).clickable { onEdit() }, Alignment.Center) {
                Text("编辑", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(1f).fillMaxHeight().background(RedPrimary).clickable { onDelete() }, Alignment.Center) {
                Text("删除", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        // 前景卡片
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = animated }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dx ->
                            offset = (offset + dx).coerceIn(-actionsPx, 0f)
                        },
                        onDragEnd = { offset = if (offset < -actionsPx * 0.42f) -actionsPx else 0f }
                    )
                }
                .clip(RoundedCornerShape(14.dp))
                .background(CardColor)
                .border(1.dp, LineColor, RoundedCornerShape(14.dp))
                .clickable { if (offset < -1f) offset = 0f else onOpen() }
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(archive.question.ifEmpty { "（未填写占问）" }, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = Ink, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                Text(archive.gname, fontSize = 12.sp, color = RedPrimary,
                    modifier = Modifier.background(RedSoft, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text("${archive.time} · 地分${archive.difeng} · ${archive.boundary}" + if (archive.yuejiang.isEmpty()) "" else "·${archive.yuejiang}",
                fontSize = 12.sp, color = Muted)
        }
    }
}

@Composable
private fun IosDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ScrimDialog(
        onDismiss,
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp)
            .background(Color(0xFFF7F7F8), RoundedCornerShape(16.dp))
            .padding(22.dp)
    ) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(bottom = 10.dp))
        content()
    }
}

@Composable
private fun IosButton(label: String, color: Color, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (filled) {
        Button(onClick = onClick, modifier = modifier.height(46.dp), shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = color)) { Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier.height(46.dp), shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, color)) { Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color) }
    }
}
