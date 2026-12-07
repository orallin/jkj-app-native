package com.jinkoujue.nativeapp.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 档案导入导出：导出 JSON 到 Downloads，导入从系统文件选择器读取。 */
object ArchiveTransfer {

    fun fileName(): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "金口诀档案_$ts.json"
    }

    /** 导出为 JSON 文本，调用方写入文件。 */
    fun exportJson(archives: List<Archive>): String {
        val payload = linkedMapOf<String, Any?>(
            "app" to "金口诀排盘", "version" to 1,
            "exportedAt" to System.currentTimeMillis(),
            "archives" to archives.map { it.toMap() }
        )
        return Json.stringify(payload)
    }

    /** 解析导入 JSON，容错：支持 {archives:[...]} 或 [...] 两种格式。 */
    fun parseImport(text: String): List<Archive> {
        val obj = Json.parse(text)
        val raw = obj["archives"] as? List<*>
            ?: throw IllegalArgumentException("文件格式不正确：缺少 archives")
        return raw.mapNotNull { item ->
            if (item is Map<*, *>) Archive.fromMap(item as Map<String, Any?>) else null
        }
    }

    /** 写入 Downloads（MediaStore，Android 10+）。返回 fileUri 供提示。 */
    fun writeToDownloads(context: Context, displayName: String, content: String): Uri? {
        val values = android.content.ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, displayName)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
        return uri
    }

    fun openPickerIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "application/json"
    }

    fun readFromUri(context: Context, uri: Uri): String =
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalArgumentException("无法读取所选文件")
}
