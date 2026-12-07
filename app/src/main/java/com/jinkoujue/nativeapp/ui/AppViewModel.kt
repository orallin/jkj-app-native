package com.jinkoujue.nativeapp.ui

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import com.jinkoujue.nativeapp.core.Jinkoujue
import com.jinkoujue.nativeapp.data.Archive
import com.jinkoujue.nativeapp.data.ArchiveDb
import com.jinkoujue.nativeapp.data.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val db = ArchiveDb(app.applicationContext)

    val question = mutableStateOf("")
    val time = mutableStateOf(nowStr())
    val difeng = mutableStateOf("子")
    val boundary = mutableStateOf("jie")       // jie=节气 zhongqi=中气
    val yuejiang = mutableStateOf("")          // 空=自动
    val daynight = mutableStateOf("maoyou")    // maoyou/chenxu/day/night
    val benming = mutableStateOf("")
    val gender = mutableStateOf("")
    val groupId = mutableStateOf("g_all")

    val lastResult = mutableStateOf<Map<String, Any>?>(null)
    val lastOpts = mutableStateOf<Map<String, String>>(emptyMap())

    fun nowStr(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

    fun buildOpts(): Map<String, String> = mapOf(
        "time" to time.value, "difeng" to difeng.value, "boundary" to boundary.value,
        "daytime" to daytimeParam(), "jiangGan" to "yuejiang", "convention" to "classic",
        "question" to (question.value.ifEmpty { "（未提供）" }), "yuejiang" to yuejiang.value
    )

    private fun daytimeParam(): String {
        if (daynight.value == "day") return "day"
        if (daynight.value == "night") return "night"
        return "auto" // 卯酉/辰戌由内核按自动判定（分界在内核按卯时起昼）
    }

    fun calculate(): Map<String, Any> {
        val opts = buildOpts()
        val r = Jinkoujue.build(opts)
        lastOpts.value = opts
        lastResult.value = r
        return r
    }

    fun currentKeText(): String = lastResult.value?.let { Jinkoujue.fmtText(it) } ?: ""

    fun saveCurrent(): Archive {
        val opts = buildOpts()
        val r = lastResult.value ?: Jinkoujue.build(opts)
        val a = Archive(
            id = "r_${System.currentTimeMillis()}", gid = groupId.value, gname = "全部",
            question = question.value, time = time.value, difeng = difeng.value,
            boundary = boundaryLabel(boundary.value), yuejiang = yuejiang.value,
            daynight = daynightLabel(daynight.value), benming = benming.value, gender = gender.value,
            optsJson = Json.stringify(opts), resultJson = Json.stringify(r),
            keText = Jinkoujue.fmtText(r)
        )
        db.insert(a)
        return a
    }

    fun boundaryLabel(v: String) = if (v == "jie") "节气" else "中气"
    fun daynightLabel(v: String) = when (v) { "day" -> "昼"; "night" -> "夜"; "chenxu" -> "辰戌"; else -> "卯酉" }

    fun loadArchive(a: Archive): Map<String, Any> {
        @Suppress("UNCHECKED_CAST")
        val r = Json.parse(a.resultJson) as Map<String, Any>
        question.value = a.question; time.value = a.time; difeng.value = a.difeng
        boundary.value = if (a.boundary == "中气") "zhongqi" else "jie"
        yuejiang.value = a.yuejiang
        lastResult.value = r
        lastOpts.value = Json.parse(a.optsJson) as Map<String, String>
        return r
    }

    fun switchDifeng(z: String): Map<String, Any> {
        difeng.value = z
        return calculate()
    }

    companion object {
        val ZHI_LIST = Jinkoujue.ZHI.map { it.toString() }
        val BOUNDARIES = listOf("jie" to "节气", "zhongqi" to "中气")
        val DAYNIGHTS = listOf("maoyou" to "卯酉", "chenxu" to "辰戌", "day" to "昼", "night" to "夜")
    }
}
