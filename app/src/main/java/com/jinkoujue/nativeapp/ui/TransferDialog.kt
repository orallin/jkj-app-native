package com.jinkoujue.nativeapp.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.data.ArchiveTransfer
import com.jinkoujue.nativeapp.theme.*

/** 导入/导出弹窗（设置页入口）。导出 JSON 到下载目录，导入从系统文件选择器读取。 */
@Composable
fun TransferDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val archives = vm.archives.value
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val text = ArchiveTransfer.readFromUri(ctx, uri)
            val list = ArchiveTransfer.parseImport(text)
            val n = vm.db.importAll(list)
            vm.refreshArchives()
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
    CenterDialog("导入/导出", onDismiss) {
        Text("导出 JSON 到下载目录，可在新机导入；App 数据也会随换机助手/系统备份自动迁移。",
            fontSize = 13.sp, color = Muted)
        Spacer(Modifier.height(20.dp))
        Button(onClick = { doExport(); onDismiss() }, Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) { Text("导出档案") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")); onDismiss() }, Modifier.fillMaxWidth()) {
            Text("导入档案", color = RedPrimary)
        }
    }
}
