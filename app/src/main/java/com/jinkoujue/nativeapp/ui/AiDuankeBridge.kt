package com.jinkoujue.nativeapp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * AI 断课 WebView 桥（SPEC §6）。注册名固定 JKJBridge，只暴露 6 个方法。
 * 所有回调切主线程；跨进程/跨信任域的入参一律视为不可信，解析失败归一化、不抛给 JS。
 */
class AiDuankeBridge(
    private val payloadJson: String,
    private val stateSink: (String) -> Unit,
    private val resultSink: (String) -> Unit,
    private val toastSink: (String, String) -> Unit,
    private val closeSink: () -> Unit,
    private val context: Context
) {
    private val main = Handler(Looper.getMainLooper())

    /** payload 同步拉取，避免与 H5 初始化竞态。 */
    @JavascriptInterface
    fun getPayload(): String = payloadJson

    @JavascriptInterface
    fun onState(state: String) {
        main.post { stateSink(state) }
    }

    /** resultJson 不可信：解析失败归一化成 bridge_invalid，不 throw 到 JS。 */
    @JavascriptInterface
    fun onResult(resultJson: String) {
        val normalized = try {
            val o = JSONObject(resultJson)
            if (!o.has("code") && !o.optBoolean("ok", false)) throw IllegalArgumentException("missing code")
            resultJson
        } catch (e: Exception) {
            JSONObject().apply {
                put("ok", false)
                put("text", "")
                put("code", "bridge_invalid")
                put("message", "课式数据异常，请返回课式页重新排盘")
                put("retryable", false)
            }.toString()
        }
        main.post { resultSink(normalized) }
    }

    /** level 限四值，非法降级 info；message 纯文本截断 200 字，禁止 HTML 解析。 */
    @JavascriptInterface
    fun onToast(level: String, message: String) {
        val safeLevel = when (level) {
            "success", "danger", "info", "warning" -> level
            else -> "info"
        }
        val safeMsg = if (message.length > 200) message.substring(0, 200) else message
        main.post { toastSink(safeLevel, safeMsg) }
    }

    /** 主线程写剪贴板并返回是否成功；超长文本（>100KB）直接拒绝。 */
    @JavascriptInterface
    fun copyToClipboard(text: String): Boolean {
        if (text.length > 100 * 1024) return false
        val latch = CountDownLatch(1)
        var ok = false
        main.post {
            try {
                val mgr = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                mgr.setPrimaryClip(ClipData.newPlainText("断语", text))
                ok = true
            } catch (e: Exception) {
                ok = false
            }
            latch.countDown()
        }
        return try {
            latch.await(2, TimeUnit.SECONDS)
            ok
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
    }

    @JavascriptInterface
    fun onClose() {
        main.post { closeSink() }
    }
}
