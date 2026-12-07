package com.jinkoujue.nativeapp.data

import org.json.JSONArray
import org.json.JSONObject

/** 轻量 JSON 工具：Kotlin 集合 <-> org.json，供档案存储与导入导出使用。 */
object Json {
    fun toJson(value: Any?): Any? {
        return when (value) {
            null -> JSONObject.NULL
            is Map<*, *> -> {
                val o = JSONObject()
                value.forEach { (k, v) -> o.put(k.toString(), toJson(v)) }
                o
            }
            is Iterable<*> -> {
                val a = JSONArray()
                value.forEach { a.put(toJson(it)) }
                a
            }
            is Array<*> -> {
                val a = JSONArray()
                value.forEach { a.put(toJson(it)) }
                a
            }
            is Char -> value.toString()
            else -> value
        }
    }

    fun stringify(map: Map<String, Any?>): String = (toJson(map) as JSONObject).toString(2)

    fun fromJson(value: Any?): Any? {
        if (value == null || value === JSONObject.NULL) return null
        return when (value) {
            is JSONObject -> {
                val m = linkedMapOf<String, Any?>()
                val it = value.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    m[k] = fromJson(value.get(k))
                }
                m
            }
            is JSONArray -> (0 until value.length()).map { fromJson(value.get(it)) }
            else -> value
        }
    }

    fun parse(s: String): Map<String, Any?> = fromJson(JSONObject(s)) as Map<String, Any?>
}
