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
import androidx.compose.ui.zIndex
import com.jinkoujue.nativeapp.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ReorderDrag(val id: String, val fingerDy: Float, val startIndex: Int)

/**
 * 档案分组管理页：我的分组列表，支持拖拽排序、左划编辑/删除（仅删分组不删档案）、底部＋新增。
 * 删除分组后当前分组回退到「全部」。
 *
 * 拖拽排序：拖动过程中实时重排 order，其它项即时让位；被拖项浮起跟手；拖动期间隐藏左划按钮，
 * 避免卡片上移后露出底部的编辑/删除按钮。松手才写回 ViewModel。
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
    var drag by remember { mutableStateOf<ReorderDrag?>(null) }

    val custom by remember(vm.groups.value, reorderTick) {
        mutableStateOf(vm.groups.value.filter { it.first != "g_all" })
    }
    // 拖动期间的实时顺序（id 列表）；非拖动时与数据源保持一致。
    var order by remember { mutableStateOf(custom.map { it.first }) }
    LaunchedEffect(custom) { order = custom.map { it.first } }

    // 行高用于把纵向拖动像素换算成移动的位数；与列表项尺寸保持一致。
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 64.dp.toPx() }

    fun onDragStart(id: String) {
        val idx = order.indexOf(id)
        if (idx < 0) return
        drag = ReorderDrag(id, 0f, idx)
    }

    fun onDragDelta(dy: Float) {
        val d = drag ?: return
        val newDy = d.fingerDy + dy
        val steps = (newDy / rowHeightPx).roundToInt()
        val target = (d.startIndex + steps).coerceIn(order.indices)
        val cur = order.indexOf(d.id)
        if (cur >= 0 && cur != target) {
            order = order.toMutableList().also { it.add(target, it.removeAt(cur)) }
        }
        drag = d.copy(fingerDy = newDy)
    }

    fun onDragEnd() {
        if (drag == null) return
        drag = null
        vm.reorderGroups(order)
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
            Text("管理您的档案分组，支持排序、编辑和删除操作。", fontSize = 13.sp, color = Muted)
            Spacer(Modifier.height(16.dp))
        }
        // 列表占据剩余空间并可滚动；底部 ＋ 按钮在文档流中占位，二者不互相遮挡。
        if (custom.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text("暂无分组\n点下方 ＋ 新增", fontSize = 15.sp, color = Color(0xFFB0B0B5))
            }
        } else {
            val nameMap = custom.toMap()
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                itemsIndexed(order, key = { _, id -> id }) { _, id ->
                    val d = drag
                    val isDragging = d?.id == id
                    // 卡片相对当前槽位的剩余位移：槽位已随实时重排移动，这里补出差值让卡片始终跟手。
                    val dragY = if (isDragging && d != null) {
                        val target = order.indexOf(id)
                        (d.fingerDy - (target - d.startIndex) * rowHeightPx)
                            .coerceIn(-rowHeightPx, rowHeightPx)
                    } else 0f
                    SwipeGroupItem(
                        name = nameMap[id] ?: id,
                        isDragging = isDragging,
                        dragY = dragY,
                        onEdit = { nameMap[id]?.let { editTarget = id to it; editText = it } },
                        onDelete = { nameMap[id]?.let { deleteTarget = id to it } },
                        onDragStart = { onDragStart(id) },
                        onDragDelta = { dy -> onDragDelta(dy) },
                        onDragEnd = { onDragEnd() }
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
    isDragging: Boolean,
    dragY: Float,
    onEdit: () -> Unit, onDelete: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    var offset by remember { mutableFloatStateOf(0f) }
    var mode by remember { mutableIntStateOf(0) } // 0 未判定，1 横向左滑，2 纵向拖动排序
    val animated by animateFloatAsState(targetValue = offset)
    val density = LocalDensity.current
    val actionsPx = with(density) { 128.dp.toPx() }
    val cardShape = RoundedCornerShape(14.dp)

    // 外层槽位不裁剪，保证被拖卡片浮起跟手时不被切掉；zIndex 让被拖项盖在其它项之上。
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)
        .zIndex(if (isDragging) 1f else 0f)) {
        // 底层按钮层：拖动排序时整个隐藏，避免卡片上移后露出编辑/删除按钮。
        if (!isDragging) {
            Box(Modifier.matchParentSize().clip(RoundedCornerShape(14.dp))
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
            }
        }
        // 卡片层：左滑 translationX，拖动 translationY；拖动时浮起（阴影 + 轻微放大）。
        Column(Modifier.fillMaxWidth().graphicsLayer {
            translationX = animated
            translationY = dragY
            shape = cardShape
            shadowElevation = if (isDragging) 16f else 0f
            scaleX = if (isDragging) 1.02f else 1f
            scaleY = if (isDragging) 1.02f else 1f
        }.pointerInput(Unit) {
            var totalX = 0f
            var totalY = 0f
            val finish = {
                when (mode) {
                    1 -> offset = if (offset < -actionsPx * 0.42f) -actionsPx else 0f
                    2 -> onDragEnd()
                }
                mode = 0
            }
            detectDragGestures(
                onDragStart = {
                    mode = 0
                    totalX = 0f
                    totalY = 0f
                },
                onDrag = { change, dragAmount ->
                    totalX += dragAmount.x
                    totalY += dragAmount.y
                    if (mode == 0 && (abs(totalX) > 8f || abs(totalY) > 8f)) {
                        mode = if (abs(totalX) > abs(totalY)) 1 else 2
                        if (mode == 2) { offset = 0f; onDragStart() }
                    }
                    when (mode) {
                        1 -> {
                            change.consume()
                            offset = (offset + dragAmount.x).coerceIn(-actionsPx, 0f)
                        }
                        2 -> {
                            change.consume()
                            onDragDelta(dragAmount.y)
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
