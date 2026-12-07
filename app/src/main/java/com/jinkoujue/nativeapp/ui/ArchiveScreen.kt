package com.jinkoujue.nativeapp.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.data.Archive
import com.jinkoujue.nativeapp.data.ArchiveTransfer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(vm: AppViewModel, onOpen: (Archive) -> Unit) {
    val ctx = LocalContext.current
    var archives by remember { mutableStateOf(vm.db.all()) }
    var editTarget by remember { mutableStateOf<Archive?>(null) }
    var editText by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }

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

    Scaffold(topBar = { TopAppBar(title = { Text("档案（共 ${archives.size} 条）") }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { doExport() }, modifier = Modifier.weight(1f)) { Text("导出档案", fontSize = 12.sp) }
                Button(onClick = { importLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.weight(1f)) { Text("导入档案", fontSize = 12.sp) }
            }
            if (archives.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { Text("暂无课式，排盘后点击「保存」即可归档") }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(archives, key = { it.id }) { a ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                            .clickable { vm.loadArchive(a); onOpen(a) }) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("占问：${a.question.ifEmpty { "（未填写）" }}", fontSize = 15.sp, maxLines = 1)
                                    Spacer(Modifier.height(4.dp))
                                    val ds = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(a.created))
                                    Text("$ds · ${a.time} · ${a.difeng}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                                IconButton(onClick = { editTarget = a; editText = a.question }) { Icon(Icons.Default.Edit, "编辑") }
                                IconButton(onClick = { vm.db.delete(a.id); refreshTick++ }) { Icon(Icons.Default.Delete, "删除") }
                            }
                        }
                    }
                }
            }
        }
    }

    editTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("编辑占问") },
            text = { OutlinedTextField(value = editText, onValueChange = { editText = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = {
                val updated = target.copy(question = editText)
                vm.db.update(updated)
                editTarget = null
                refreshTick++
            }) { Text("保存") } },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text("取消") } }
        )
    }
}
