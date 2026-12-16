package com.jinkoujue.nativeapp.ui

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ReorderDrag(val index: Int, val dy: Float)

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
    var dragState by remember { mutableStateOf<ReorderDrag?>(null) }

    val custom by remember(vm.groups.value, reorderTick) {
        mutableStateOf(vm.groups.value.filter { it.first != "g_all" })
    }
    // 行高用于把纵向拖动像素换算成移动的位数；与列表项尺寸保持一致。
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 64.dp.toPx() }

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
                        onEdit = { editTarget = g; editText = g.second },
                        onDelete = { deleteTarget = g },
                        dragOffset = if (dragState?.index == index) (dragState?.dy ?: 0f) else 0f,
                        onReorderDrag = { dy -> dragState = ReorderDrag(index, dy) },
                        onReorderEnd = {
                            val ds = dragState
                            dragState = null
                            if (ds != null) {
                                val shift = (ds.dy / rowHeightPx).roundToInt()
                                val target = (index + shift).coerceIn(custom.indices)
                                if (target != index) {
                                    val ids = custom.map { it.first }.toMutableList()
                                    val moving = ids.removeAt(index)
                                    ids.add(target, moving)
                                    vm.reorderGroups(ids)
                                    reorderTick++
                                }
                            }
                        }
                    )
                }
            }
        }
        // 底部 ＋ 按钮：圆角方形（非圆形、且圆角较大）、居中、文档流占位，永远在最下、不悬浮遮挡列表。
        // 尺寸/圆角按宜忌标签 28.dp/12.dp 的 2 倍放大：56.dp/24.dp。
        Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
            Button(
                onClick = { addText = ""; showAdd = true },
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)
            ) { Text("＋", fontSize = 30.sp, color = Color.White) }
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
    name: String,
    onEdit: () -> Unit, onDelete: () -> Unit,
    dragOffset: Float,
    onReorderDrag: (Float) -> Unit,
    onReorderEnd: () -> Unit
) {
    var offset by remember { mutableFloatStateOf(0f) }
    var vertical by remember { mutableFloatStateOf(0f) }
    var mode by remember { mutableIntStateOf(0) } // 0 未判定，1 横向左滑，2 纵向拖动排序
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
        Column(Modifier.fillMaxWidth().graphicsLayer {
            translationX = animated
            translationY = dragOffset
        }.pointerInput(Unit) {
            var totalX = 0f
            var totalY = 0f
            val finish = {
                when (mode) {
                    1 -> offset = if (offset < -actionsPx * 0.42f) -actionsPx else 0f
                    2 -> { onReorderEnd(); vertical = 0f }
                }
                mode = 0
            }
            detectDragGestures(
                onDragStart = {
                    mode = 0
                    totalX = 0f
                    totalY = 0f
                    vertical = 0f
                },
                onDrag = { change, dragAmount ->
                    totalX += dragAmount.x
                    totalY += dragAmount.y
                    if (mode == 0 && (abs(totalX) > 8f || abs(totalY) > 8f)) {
                        mode = if (abs(totalX) > abs(totalY)) 1 else 2
                    }
                    when (mode) {
                        1 -> {
                            change.consume()
                            offset = (offset + dragAmount.x).coerceIn(-actionsPx, 0f)
                        }
                        2 -> {
                            change.consume()
                            vertical += dragAmount.y
                            onReorderDrag(vertical)
                        }
                    }
                },
                onDragEnd = { finish() },
                onDragCancel = { finish() }
            )
        }.clip(RoundedCornerShape(14.dp)).background(CardColor)
            .border(1.dp, LineColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
                // 拖动排序手柄：纵向拖动整行重排，横向拖动仍是左滑编辑/删除
                Text("⠿", fontSize = 20.sp, color = Color(0xFFB0B0B5), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
