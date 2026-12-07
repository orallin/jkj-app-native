package com.jinkoujue.nativeapp.data

/** 一条档案记录；resultJson 保存完整排盘结果（可还原课式），optsJson 保存起课参数。 */
data class Archive(
    val id: String,
    val gid: String = "g_all",
    val gname: String = "全部",
    val question: String = "",
    val time: String = "",
    val difeng: String = "子",
    val boundary: String = "节气",
    val yuejiang: String = "",
    val daynight: String = "卯酉",
    val benming: String = "",
    val gender: String = "",
    val optsJson: String = "{}",
    val resultJson: String = "{}",
    val keText: String = "",
    val feedback: String = "",
    val duanke: String = "",
    val created: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any?> = linkedMapOf(
        "id" to id, "gid" to gid, "gname" to gname, "question" to question, "time" to time,
        "difeng" to difeng, "boundary" to boundary, "yuejiang" to yuejiang, "daynight" to daynight,
        "benming" to benming, "gender" to gender, "optsJson" to optsJson, "resultJson" to resultJson,
        "keText" to keText, "feedback" to feedback, "duanke" to duanke, "created" to created
    )

    companion object {
        fun fromMap(m: Map<String, Any?>): Archive = Archive(
            id = m["id"]?.toString() ?: "r_${System.currentTimeMillis()}",
            gid = m["gid"]?.toString() ?: "g_all",
            gname = m["gname"]?.toString() ?: "全部",
            question = m["question"]?.toString() ?: "",
            time = m["time"]?.toString() ?: "",
            difeng = m["difeng"]?.toString() ?: "子",
            boundary = m["boundary"]?.toString() ?: "节气",
            yuejiang = m["yuejiang"]?.toString() ?: "",
            daynight = m["daynight"]?.toString() ?: "卯酉",
            benming = m["benming"]?.toString() ?: "",
            gender = m["gender"]?.toString() ?: "",
            optsJson = m["optsJson"]?.toString() ?: "{}",
            resultJson = m["resultJson"]?.toString() ?: "{}",
            keText = m["keText"]?.toString() ?: "",
            feedback = m["feedback"]?.toString() ?: "",
            duanke = m["duanke"]?.toString() ?: "",
            created = (m["created"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }
}
