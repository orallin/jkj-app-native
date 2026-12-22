package com.jinkoujue.nativeapp.ui

import android.app.Application
import android.content.Context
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
    private val prefs = app.applicationContext.getSharedPreferences("jkj_prefs", Context.MODE_PRIVATE)

    // ---------- 档案单一内存缓存（UI 只读这里，所有 db 写操作后统一刷新） ----------
    // 之前 ToolScreen 每次重组都 db.all().size、ArchiveScreen 每次进入查两遍全表，
    // 导致底部 tab 切换时同步读 SQLite + 反序列化全部 JSON 而卡顿。
    val archives = mutableStateOf(db.all())
    fun refreshArchives() { archives.value = db.all() }
    fun updateArchive(a: Archive) { db.update(a); refreshArchives() }
    fun deleteArchive(id: String) { db.delete(id); refreshArchives() }

    // ---------- 分组（web: groups / localStorage jkj_groups_v1） ----------
    val groups = mutableStateOf(loadGroups())
    val groupId = mutableStateOf("g_all")
    val archiveGroup = mutableStateOf("g_all")
    val archiveQuery = mutableStateOf("")   // 档案搜索关键词，双击档案页时清空
    // 档案排序：默认 1=排盘时间（起课时刻）；0=创建时间（保存时刻）。偏好持久化到 SharedPreferences
    val archiveSort = mutableStateOf(prefs.getInt("archive_sort", 1))
    fun setArchiveSort(v: Int) { archiveSort.value = v; prefs.edit().putInt("archive_sort", v).apply() }

    // ---------- 起课表单（web: st）与当前课式上下文彻底分离 ----------
    // form 只属于起课页：从档案打开课式绝不写 form，因此「档案是档案，起课是起课」。
    // ke 属于当前结果页：由起课排盘（copyFrom(form)）或打开档案（loadArchive）写入。
    // 从起课页进课式再返回时 form 原样保留，不需要初始化。
    val form = KeForm()
    val ke = KeForm()

    // ---------- 结果状态 ----------
    val lastResult = mutableStateOf<Map<String, Any>?>(null)
    val lastOpts = mutableStateOf<Map<String, String>>(emptyMap())
    val resultFrom = mutableStateOf("tool")     // tool / archive
    val currentRecordId = mutableStateOf<String?>(null)

    // ---------- 记录信息（web: notes，键为 time|question） ----------
    private var notes: MutableMap<String, Map<String, String>> = loadNotes()
    val feedback = mutableStateOf("")
    val duanke = mutableStateOf("")

    // ---------- AI 断课断语（只在用户显式点「采用到记录」时才写 duanke） ----------
    val aiDuanke = mutableStateOf("")

    fun noteKey(): String = "${ke.time.value}|${ke.question.value}"

    fun loadNotesIntoUi() {
        val n = notes[noteKey()] ?: emptyMap()
        feedback.value = n["feedback"] ?: ""
        duanke.value = n["duanke"] ?: ""
    }

    fun saveNotesFromUi() {
        val key = noteKey()
        notes[key] = mapOf("feedback" to feedback.value, "duanke" to duanke.value)
        prefs.edit().putString("notes", Json.stringify(notes as Map<String, Any?>)).apply()
        currentRecordId.value?.let { id ->
            db.get(id)?.let { a ->
                db.update(a.copy(feedback = feedback.value, duanke = duanke.value))
                refreshArchives()
            }
        }
    }

    fun noteSummary(): String {
        val s = (feedback.value + " " + duanke.value).replace(Regex("\\s+"), " ").trim()
        return if (s.isEmpty()) "（空）" else if (s.length > 24) s.substring(0, 24) + "…" else s
    }

    // ---------- 分组操作 ----------
    fun addGroup(name: String): String? {
        val clean = name.trim()
        if (clean.isEmpty() || clean.length > 4) return null
        if (groups.value.any { it.second == clean }) return null
        val id = "g_${System.currentTimeMillis()}"
        groups.value = groups.value + (id to clean)
        saveGroups()
        groupId.value = id
        return clean
    }

    fun groupName(id: String): String = groups.value.firstOrNull { it.first == id }?.second ?: "全部"

    /** 重命名分组，并同步已归档档案的组名。返回是否成功（空/超长/重名失败）。 */
    fun renameGroup(id: String, name: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty() || clean.length > 4) return false
        if (id == "g_all" || groups.value.none { it.first == id }) return false
        if (groups.value.any { it.first != id && it.second == clean }) return false
        groups.value = groups.value.map { if (it.first == id) it.first to clean else it }
        saveGroups()
        archives.value.filter { it.gid == id }.forEach { db.update(it.copy(gname = clean)) }
        refreshArchives()
        return true
    }

    /** 删除分组：仅删分组，组内档案移到「全部」；当前选中分组回退到全部。 */
    fun deleteGroup(id: String) {
        if (id == "g_all") return
        groups.value = groups.value.filter { it.first != id }
        saveGroups()
        archives.value.filter { it.gid == id }.forEach { db.update(it.copy(gid = "g_all", gname = "全部")) }
        refreshArchives()
        if (groupId.value == id) groupId.value = "g_all"
        if (archiveGroup.value == id) archiveGroup.value = "g_all"
    }

    /** 按给定分组 id 顺序重排（g_all 恒在最前）。 */
    fun reorderGroups(ids: List<String>) {
        val all = groups.value
        val allPair = all.firstOrNull { it.first == "g_all" } ?: ("g_all" to "全部")
        val map = all.toMap()
        val ordered = listOf(allPair) + ids.mapNotNull { id -> map[id]?.let { id to it } }
        groups.value = (ordered + all.filter { it.first != "g_all" && it.first !in ids }).distinctBy { it.first }
        saveGroups()
    }

    fun archiveCount(): Int = archives.value.size

    private fun loadGroups(): List<Pair<String, String>> {
        val s = prefs.getString("groups", "") ?: ""
        if (s.isEmpty()) return listOf("g_all" to "全部")
        return try {
            @Suppress("UNCHECKED_CAST")
            val arr = Json.parse(s)["list"] as? List<*>
            if (arr.isNullOrEmpty()) listOf("g_all" to "全部")
            else arr.mapNotNull { item ->
                if (item is Map<*, *>) (item["id"]?.toString() ?: "") to (item["name"]?.toString() ?: "") else null
            }.filter { it.first.isNotEmpty() }
        } catch (e: Exception) {
            listOf("g_all" to "全部")
        }
    }

    private fun saveGroups() {
        val list = groups.value.map { mapOf("id" to it.first, "name" to it.second) }
        prefs.edit().putString("groups", Json.stringify(mapOf("list" to list))).apply()
    }

    @Suppress("UNCHECKED_CAST")
    private fun loadNotes(): MutableMap<String, Map<String, String>> {
        val s = prefs.getString("notes", "") ?: ""
        if (s.isEmpty()) return mutableMapOf()
        return try {
            val obj = Json.parse(s)
            val out = mutableMapOf<String, Map<String, String>>()
            obj.forEach { (k, v) ->
                if (v is Map<*, *>) {
                    out[k] = mapOf(
                        "feedback" to (v["feedback"]?.toString() ?: ""),
                        "duanke" to (v["duanke"]?.toString() ?: "")
                    )
                }
            }
            out
        } catch (e: Exception) { mutableMapOf() }
    }

    // ---------- 核心排盘 ----------
    fun nowStr(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

    fun buildOpts(): Map<String, String> = with(ke) {
        mapOf(
            "time" to time.value, "difeng" to difeng.value, "boundary" to boundary.value,
            "daytime" to ke.daytimeParam(), "jiangGan" to "yuejiang", "convention" to "classic",
            "question" to (question.value.ifEmpty { "（未提供）" }), "yuejiang" to yuejiang.value
        )
    }

    private fun KeForm.daytimeParam(): String {
        if (daynight.value == "day") return "day"
        if (daynight.value == "night") return "night"
        return "auto"
    }

    /** 起课页排盘：把起课表单快照复制为当前课式上下文，绝不反向影响 form。 */
    fun calculate(): Map<String, Any> {
        ke.copyFrom(form)
        val opts = buildOpts()
        val r = Jinkoujue.build(opts)
        lastOpts.value = opts
        lastResult.value = r
        return r
    }

    /** 结果页即时重排（换地分/换将/昼夜后），只改 ke，不切页、不动起课表单。 */
    fun rerenderIfResult(onReloadNotes: Boolean = true) {
        if (lastResult.value == null) return
        val opts = buildOpts()
        lastResult.value = Jinkoujue.build(opts)
        lastOpts.value = opts
        if (onReloadNotes) loadNotesIntoUi()
    }

    fun currentKeText(): String = lastResult.value?.let { Jinkoujue.fmtText(it) } ?: ""

    /**
     * AI 断课 payload（SPEC §4）：occasion 三件套 + course=build 结果原样 +
     * courseText=同一次结果的 fmtText。未排盘返回空串，调用方据此禁用按钮。
     */
    fun buildDuankePayloadJson(): String {
        val r = lastResult.value ?: return ""
        return Json.stringify(linkedMapOf<String, Any?>(
            "schemaVersion" to 1,
            "occasion" to linkedMapOf<String, Any?>(
                "question" to ke.question.value,
                "time" to ke.time.value,
                "difeng" to ke.difeng.value
            ),
            "course" to r,
            "courseText" to Jinkoujue.fmtText(r)
        ))
    }

    fun saveCurrent(): Archive {
        val opts = buildOpts()
        val r = lastResult.value ?: Jinkoujue.build(opts)
        val g = groupName(groupId.value)
        val a = Archive(
            id = "r_${System.currentTimeMillis()}", gid = groupId.value, gname = g,
            question = ke.question.value, time = ke.time.value, difeng = ke.difeng.value,
            boundary = boundaryLabel(ke.boundary.value), yuejiang = ke.yuejiang.value,
            daynight = daynightLabel(ke.daynight.value), benming = ke.benming.value, gender = ke.gender.value,
            optsJson = Json.stringify(opts), resultJson = Json.stringify(r),
            keText = Jinkoujue.fmtText(r),
            feedback = feedback.value, duanke = duanke.value
        )
        db.insert(a)
        refreshArchives()
        currentRecordId.value = a.id
        return a
    }

    fun boundaryLabel(v: String) = if (v == "jie") "节气" else "中气"
    fun daynightLabel(v: String) = when (v) { "day" -> "日贵"; "night" -> "夜贵"; "chenxu" -> "辰戌"; else -> "卯酉" }

    fun daynightFromLabel(v: String): String = when (v) {
        "日贵" -> "day"; "夜贵" -> "night"; "辰戌" -> "chenxu"; else -> "maoyou"
    }

    /** 打开档案课式：只写 ke（当前课式上下文），绝不触碰起课表单 form。 */
    fun loadArchive(a: Archive): Map<String, Any> {
        @Suppress("UNCHECKED_CAST")
        val r = Json.parse(a.resultJson) as Map<String, Any>
        ke.question.value = a.question; ke.time.value = a.time; ke.difeng.value = a.difeng
        ke.boundary.value = if (a.boundary == "中气") "zhongqi" else "jie"
        ke.yuejiang.value = a.yuejiang
        ke.benming.value = a.benming; ke.gender.value = a.gender
        ke.daynight.value = daynightFromLabel(a.daynight)
        lastResult.value = r
        lastOpts.value = Json.parse(a.optsJson) as Map<String, String>
        currentRecordId.value = a.id
        feedback.value = a.feedback; duanke.value = a.duanke
        return r
    }

    /** 全宫切换地分：只改当前课式 ke，不动起课表单 form。 */
    fun switchDifeng(z: String): Map<String, Any> {
        ke.difeng.value = z
        val opts = buildOpts()
        val r = Jinkoujue.build(opts)
        lastResult.value = r
        lastOpts.value = opts
        loadNotesIntoUi()
        return r
    }

    fun resetForm() {
        form.question.value = ""; form.difeng.value = "子"; form.boundary.value = "jie"; form.yuejiang.value = ""
        form.daynight.value = "maoyou"; form.benming.value = ""; form.gender.value = ""
        form.time.value = nowStr()
    }

    companion object {
        val ZHI_LIST = Jinkoujue.ZHI.map { it.toString() }
        val BOUNDARIES = listOf("jie" to "节气", "zhongqi" to "中气")
        val DAYNIGHTS = listOf("maoyou" to "卯酉", "chenxu" to "辰戌", "day" to "日贵", "night" to "夜贵")
    }
}

/** 一组课式参数：起课表单与当前课式上下文各持一份，互不干扰。 */
class KeForm {
    val question = mutableStateOf("")
    val time = mutableStateOf(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()))
    val difeng = mutableStateOf("子")
    val boundary = mutableStateOf("jie")       // jie=节气 zhongqi=中气
    val yuejiang = mutableStateOf("")          // 空=自动
    val daynight = mutableStateOf("maoyou")    // maoyou/chenxu/day/night
    val benming = mutableStateOf("")
    val gender = mutableStateOf("")

    fun copyFrom(o: KeForm) {
        question.value = o.question.value; time.value = o.time.value; difeng.value = o.difeng.value
        boundary.value = o.boundary.value; yuejiang.value = o.yuejiang.value
        daynight.value = o.daynight.value; benming.value = o.benming.value; gender.value = o.gender.value
    }
}
