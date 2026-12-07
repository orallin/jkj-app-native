package com.jinkoujue.nativeapp.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 与 web 版 jinkoujue.js 基准课例逐字段对照（基准见仓库根目录 测试样本-JS基准.json）。 */
class JinkoujueTest {

    private val opts = mapOf(
        "time" to "2026-12-07 22:17", "difeng" to "子", "boundary" to "jie",
        "daytime" to "auto", "jiangGan" to "yuejiang", "convention" to "classic",
        "question" to "测试课例", "yuejiang" to ""
    )

    @Suppress("UNCHECKED_CAST")
    @Test
    fun baselineCase_matchesWebKernel() {
        val r = Jinkoujue.build(opts)
        // 四柱
        val p = r["四柱"] as Map<String, String>
        assertEquals("丙午", p["年"]); assertEquals("戊子", p["月"])
        assertEquals("乙卯", p["日"]); assertEquals("丁亥", p["时"])
        // 四位
        val f = r["四位"] as Map<String, Any>
        assertEquals("丙", f["人元"])
        assertEquals("癸未", (f["贵神"] as Map<String, Any>)["干支"])
        assertEquals("戊寅", (f["将神"] as Map<String, Any>)["干支"])
        assertEquals("子", f["地分"])
        // 用爻
        val yy = r["用爻"] as Map<String, Any>
        assertEquals("贵神", yy["位置"]); assertEquals("三阳一阴取阴", yy["rule"])
        // 旬空 / 四大空亡
        assertEquals(listOf("子", "丑"), r["旬空"])
        assertEquals(listOf("庚", "辛", "申", "酉"), r["四大空亡"])
        // 动象
        val d = r["动象"] as Map<String, Any>
        assertEquals(listOf("财动(将克神)", "鬼动(方克干)"), d["五动"])
        assertTrue((d["三动"] as List<*>).isEmpty())
        // 文本输出含关键行
        val text = Jinkoujue.fmtText(r)
        assertTrue(text.contains("丙午年 戊子月 乙卯日 丁亥时"))
        assertTrue(text.contains("空亡:子、丑 / 四大空亡:金"))
    }

    @Test
    fun allDifeng_buildWithoutError() {
        "子丑寅卯辰巳午未申酉戌亥".forEach { z ->
            val o = opts.toMutableMap(); o["difeng"] = z.toString()
            val r = Jinkoujue.build(o)
            assertTrue(r.containsKey("四位"))
            assertTrue(r.containsKey("旺衰"))
            assertTrue(r.containsKey("神煞分位"))
        }
    }
}
