package com.jinkoujue.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.jinkoujue.nativeapp.data.Archive
import com.jinkoujue.nativeapp.theme.AppTheme
import com.jinkoujue.nativeapp.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                val vm = remember { AppViewModel(application) }
                var screen by remember { mutableStateOf("tool") }

                Column(Modifier.fillMaxSize()) {
                    // 内容区用 weight(1f) 占剩余高度，把底部导航留在屏幕底部。
                    // 不能再让 ToolScreen 的 fillMaxSize() 吃满整个 Column，否则导航被挤出屏幕。
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (screen) {
                            "tool" -> ToolScreen(vm, onCalculated = { screen = "result" })
                            "result" -> ResultScreen(vm, onBack = { screen = vm.resultFrom.value })
                            "archive" -> ArchiveScreen(vm, onOpen = { _: Archive -> vm.resultFrom.value = "archive"; screen = "result" })
                        }
                    }
                    // web 版：结果页隐藏底部导航，起课/档案页显示
                    if (screen != "result") {
                        AppBottomNav(
                            current = screen,
                            onTool = { screen = "tool" },
                            onArchive = { screen = "archive" }
                        )
                    }
                }

                // 系统返回键：对齐 web 的 __appBack —— 结果页回来源页、档案页回起课页。
                // 起课页不接管，交给系统默认退出。
                BackHandler(enabled = screen != "tool") {
                    if (screen == "result") screen = vm.resultFrom.value
                    else if (screen == "archive") screen = "tool"
                }
            }
        }
    }
}
