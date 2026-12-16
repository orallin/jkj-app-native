package com.jinkoujue.nativeapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.jinkoujue.nativeapp.data.Archive
import com.jinkoujue.nativeapp.theme.AppTheme
import com.jinkoujue.nativeapp.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                val ctx = LocalContext.current
                val vm = remember { AppViewModel(application) }
                var screen by remember { mutableStateOf("tool") }
                var calendarResetKey by remember { mutableIntStateOf(0) }
                var showTransfer by remember { mutableStateOf(false) }

                Column(Modifier.fillMaxSize()) {
                    // 内容区用 weight(1f) 占剩余高度，把底部导航留在屏幕底部。
                    // 不能再让 ToolScreen 的 fillMaxSize() 吃满整个 Column，否则导航被挤出屏幕。
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        // 页面切换渐隐过渡：解决课式页→起课页硬切的生硬感。
                        // Crossfade 只淡入淡出、不位移，避免与底部导航显隐冲突。
                        Crossfade(targetState = screen, animationSpec = tween(durationMillis = 220)) { dest ->
                            when (dest) {
                                "calendar" -> CalendarScreen(resetKey = calendarResetKey)
                                "tool" -> ToolScreen(vm, onCalculated = { screen = "result" })
                                "result" -> ResultScreen(vm, onBack = { screen = vm.resultFrom.value })
                                "archive" -> ArchiveScreen(vm, onOpen = { _: Archive -> vm.resultFrom.value = "archive"; screen = "result" })
                                "settings" -> SettingsScreen(
                                    onBack = { screen = "archive" },
                                    onGroups = { screen = "groupmanage" },
                                    onTransfer = { showTransfer = true }
                                )
                                "groupmanage" -> GroupManageScreen(vm, onBack = { screen = "settings" })
                            }
                        }
                    }
                    // web 版：结果页隐藏底部导航，起课/档案页显示
                    if (screen != "result" && screen != "groupmanage") {
                        AppBottomNav(
                            current = screen,
                            onCalendar = { screen = "calendar" },
                            onTool = { screen = "tool" },
                            onArchive = { screen = "archive" },
                            onSettings = { screen = "settings" },
                            onToolDoubleClick = {
                                vm.resetForm()
                                Toast.makeText(ctx, "已重置", Toast.LENGTH_SHORT).show()
                            },
                            onCalendarDoubleClick = {
                                calendarResetKey++
                                Toast.makeText(ctx, "已切换到今天", Toast.LENGTH_SHORT).show()
                            },
                            onArchiveDoubleClick = {
                                vm.archiveQuery.value = ""
                                vm.setArchiveSort(1)
                                Toast.makeText(ctx, "档案已重置", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                    // 导入/导出弹窗（从设置页打开，全局持有）
                    if (showTransfer) {
                        TransferDialog(vm, onDismiss = { showTransfer = false })
                    }
                }

                // 系统返回键：对齐 web 的 __appBack —— 结果页回来源页、档案页回起课页。
                // 起课页不接管，交给系统默认退出。
                BackHandler(enabled = screen != "tool") {
                    if (screen == "result") screen = vm.resultFrom.value
                    else if (screen == "groupmanage") screen = "settings"
                    else if (screen == "settings") screen = "archive"
                    else screen = "tool"
                }
            }
        }
    }
}
