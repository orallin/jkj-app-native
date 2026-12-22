package com.jinkoujue.nativeapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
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
                // 懒加载 + 页面保活：访问过的页面常驻组合，切 tab 只切可见性，
                // 不销毁重建 → remember 状态、滚动位置、日期选择全部保留，切换瞬时完成。
                var visited by remember { mutableStateOf(setOf("tool")) }
                var calendarResetKey by remember { mutableIntStateOf(0) }
                var showTransfer by remember { mutableStateOf(false) }

                fun go(target: String) {
                    if (target !in visited) visited = visited + target
                    screen = target
                }

                // 系统返回键：先注册（低优先级），让页面内 BackHandler（如 AI 全屏覆盖层、
                // 各类 BottomSheet）后注册并优先消费，避免一按返回就直接跳页。
                BackHandler(enabled = screen != "tool") {
                    when (screen) {
                        "result" -> go(vm.resultFrom.value)
                        "groupmanage" -> go("settings")
                        "settings" -> go("archive")
                        else -> go("tool")
                    }
                }

                Column(Modifier.fillMaxSize()) {
                    // 内容区用 weight(1f) 占剩余高度，把底部导航留在屏幕底部。
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        visited.forEach { key ->
                            key(key) {
                                TabSlot(visible = key == screen) {
                                    when (key) {
                                        "calendar" -> CalendarScreen(resetKey = calendarResetKey)
                                        "tool" -> ToolScreen(vm, onCalculated = {
                                            vm.resultFrom.value = "tool"
                                            go("result")
                                        })
                                        "result" -> ResultScreen(vm, onBack = { go(vm.resultFrom.value) })
                                        "archive" -> ArchiveScreen(vm, onOpen = { _: Archive ->
                                            vm.resultFrom.value = "archive"
                                            go("result")
                                        })
                                        "settings" -> SettingsScreen(
                                            onBack = { go("archive") },
                                            onGroups = { go("groupmanage") },
                                            onTransfer = { showTransfer = true }
                                        )
                                        "groupmanage" -> GroupManageScreen(vm, onBack = { go("settings") })
                                    }
                                }
                            }
                        }
                    }
                    // web 版：结果页隐藏底部导航，起课/档案/日历/设置页显示
                    if (screen != "result" && screen != "groupmanage") {
                        AppBottomNav(
                            current = screen,
                            // 重复点击已选中的 tab 即执行重置（原来双击重置，等价且零延迟）
                            onCalendar = {
                                if (screen == "calendar") {
                                    calendarResetKey++
                                    Toast.makeText(ctx, "已切换到今天", Toast.LENGTH_SHORT).show()
                                } else go("calendar")
                            },
                            onTool = {
                                if (screen == "tool") {
                                    vm.resetForm()
                                    Toast.makeText(ctx, "已重置", Toast.LENGTH_SHORT).show()
                                } else go("tool")
                            },
                            onArchive = {
                                if (screen == "archive") {
                                    vm.archiveQuery.value = ""
                                    vm.setArchiveSort(1)
                                    Toast.makeText(ctx, "档案已重置", Toast.LENGTH_SHORT).show()
                                } else go("archive")
                            },
                            onSettings = { go("settings") }
                        )
                    }
                    // 导入/导出弹窗（从设置页打开，全局持有）
                    if (showTransfer) {
                        TransferDialog(vm, onDismiss = { showTransfer = false })
                    }
                }

            }
        }
    }
}

/**
 * 页面保活槽位：隐藏页仍留在组合树中（remember 状态不丢），但以 0 约束测量且不放置子节点，
 * 因此不绘制、不占布局空间、不参与触摸命中测试；切换 tab 时只切换 visible，无需重建页面。
 */
@Composable
private fun TabSlot(visible: Boolean, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (visible) Modifier
                else Modifier.layout { measurable, _ ->
                    measurable.measure(Constraints(maxWidth = 0, maxHeight = 0))
                    layout(0, 0) {}
                }
            )
    ) { content() }
}
