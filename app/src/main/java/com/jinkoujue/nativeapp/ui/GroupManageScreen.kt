package com.jinkoujue.nativeapp.ui

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.theme.*

/**
 * 档案分组管理页：我的分组列表，支持拖拽排序、左划编辑/删除（仅删分组不删档案）、底部＋新增。
 * 删除分组后当前分组回退到「全部」。
 */
@Composable
fun GroupManageScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var editTarget by remember { mutableStateOf<Pair<String, String>?>(null) } // (gid, name)
    var editText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var addText by remember { mutableStateOf("") }
    var reorderTick by remember { mutableIntStateOf(0) }

    val custom by remember(vm.groups.value, reorderTick) {
        mutableStateOf(vm.groups.value.filter { it.first != "g_all" })
    }

    Column(Modifier.fillMaxSize().background(BgColor)) {
        // 顶部返回 + 居中标题
        Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
                .clip(RoundedCornerShape(20.dp)).clickable { onBack() }.padding(10.dp)) {
                Text("‹", fontSize = 30.sp, color = Ink)
            }
            Text("档案分组", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("我的分组", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(6.dp))
            Text("管理您的档案分组，支持排序、编辑和删除操作。", fontSize = 13.sp, color = Muted)
            Spacer(Modifier.height(16.dp))
        }
        // 列表占据剩余空间并可滚动；底部 ＋ 按钮在文档流中占位，二者不互相遮挡。
        if (custom.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text("暂无分组\n点下方 ＋ 新增", fontSize = 15.sp, color = Color(0xFFB0B0B5))
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                itemsIndexed(custom, key = { _, g -> g.first }) { index, g ->
                    SwipeGroupItem(
                        name = g.second,
                        canUp = index > 0,
                        canDown = index < custom.size - 1,
                        onEdit = { editTarget = g; editText = g.second },
                        onDelete = { deleteTarget = g },
                        onMove = { dir ->
                            val ids = custom.map { it.first }.toMutableList()
                            val j = index + dir
                            if (j in ids.indices) {
                                java.util.Collections.swap(ids, index, j)
                                vm.reorderGroups(ids)
                                reorderTick++
                            }
                        }
                    )
                }
            }
        }
        // 底部 ＋ 按钮：非圆形（圆角矩形）、文档流占位，永远在最下、不悬浮遮挡列表
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Button(
                onClick = { addText = ""; showAdd = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)
            ) { Text("＋ 新增分组", fontSize = 16.sp, color = Color.White) }
        }
    }

    // 新增分组弹窗
    if (showAdd) {
        GmDialog(title = "添加分组(最多4个字)", onDismiss = { showAdd = false }) {
            OutlinedTextField(
                value = addText, onValueChange = { if (it.length <= 4) addText = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true, maxLines = 1,
                placeholder = { Text("请输入分组名称", fontSize = 14.sp) }
            )
            Spacer(Modifier.height(20.dp))
            GmButtons(
                onCancel = { showAdd = false },
                onOk = {
                    if (vm.addGroup(addText) != null) { showAdd = false; reorderTick++ }
                    else Toast.makeText(ctx, "名称为空、超过4字或已存在", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
    // 编辑分组弹窗
    editTarget?.let { (gid, _) ->
        GmDialog(title = "编辑分组(最多4个字)", onDismiss = { editTarget = null }) {
            OutlinedTextField(
                value = editText, onValueChange = { if (it.length <= 4) editText = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true, maxLines = 1
            )
            Spacer(Modifier.height(20.dp))
            GmButtons(
                onCancel = { editTarget = null },
                onOk = {
                    if (vm.renameGroup(gid, editText)) { editTarget = null; reorderTick++; Toast.makeText(ctx, "已修改分组", Toast.LENGTH_SHORT).show() }
                    else Toast.makeText(ctx, "名称为空、超过4字或已存在", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
    // 删除分组确认弹窗
    deleteTarget?.let { (gid, name) ->
        GmDialog(title = "删除分组", onDismiss = { deleteTarget = null }) {
            Text("仅删除分组「$name」，组内的档案会保留并移到「全部」。", fontSize = 15.sp, color = Ink,
                modifier = Modifier.padding(bottom = 12.dp))
            GmButtons(
                onCancel = { deleteTarget = null },
                onOk = {
                    vm.deleteGroup(gid)
                    deleteTarget = null; reorderTick++
                    Toast.makeText(ctx, "已删除分组「$name」", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun GmDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    CenterDialog(title, onDismiss) {
        content()
    }
}

@Composable
private fun GmButtons(onCancel: () -> Unit, onOk: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, RedPrimary)) {
            Text("取消", fontSize = 16.sp, color = RedPrimary)
        }
        Button(onClick = onOk, modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) {
            Text("确定", fontSize = 16.sp)
        }
    }
}

@Composable
private fun SwipeGroupItem(
    name: String, canUp: Boolean, canDown: Boolean,
    onEdit: () -> Unit, onDelete: () -> Unit, onMove: (Int) -> Unit
) {
    var offset by remember { mutableFloatStateOf(0f) }
    val animated by animateFloatAsState(targetValue = offset)
    val density = LocalDensity.current
    val actionsPx = with(density) { 128.dp.toPx() }
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp))
        .background(Color(0xFFF0F0F0))) {
        Row(Modifier.align(Alignment.CenterEnd).width(128.dp).padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF8A8A8F))
                .clickable { offset = 0f; onEdit() }, Alignment.Center) {
                Icon(Icons.Filled.Edit, contentDescription = "编辑", tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(RedPrimary)
                .clickable { offset = 0f; onDelete() }, Alignment.Center) {
                Icon(Icons.Filled.Delete, contentDescription = "删除", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Column(Modifier.fillMaxWidth().graphicsLayer { translationX = animated }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dx -> offset = (offset + dx).coerceIn(-actionsPx, 0f) },
                    onDragEnd = { offset = if (offset < -actionsPx * 0.42f) -actionsPx else 0f }
                )
            }
            .clip(RoundedCornerShape(14.dp)).background(CardColor)
            .border(1.dp, LineColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
                // 拖拽手柄：上/下移动排序（拖动时按方向挪一位）
                Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("▲", fontSize = 11.sp, color = if (canUp) Color(0xFF9A9AA0) else Color(0xFFD8D8DC),
                        modifier = Modifier.clickable(enabled = canUp) { onMove(-1) })
                    Text("⠿", fontSize = 16.sp, color = Color(0xFFB0B0B5))
                    Text("▼", fontSize = 11.sp, color = if (canDown) Color(0xFF9A9AA0) else Color(0xFFD8D8DC),
                        modifier = Modifier.clickable(enabled = canDown) { onMove(1) })
                }
            }
        }
    }
}
