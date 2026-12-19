package com.jinkoujue.nativeapp.ui

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.data.Archive
import com.jinkoujue.nativeapp.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArchiveScreen(vm: AppViewModel, onOpen: (Archive) -> Unit) {
    val ctx = LocalContext.current
    var archives by remember { mutableStateOf(vm.db.all()) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var editTarget by remember { mutableStateOf<Archive?>(null) }
    var deleteTarget by remember { mutableStateOf<Archive?>(null) }
    var editText by remember { mutableStateOf("") }
    var showAddGroup by remember { mutableStateOf(false) }          // 档案页新增分组弹窗
    var addGroupName by remember { mutableStateOf("") }
    var moveTarget by remember { mutableStateOf<Archive?>(null) }   // 单个档案移到分组
    var showGroupPick by remember { mutableStateOf(false) }         // 分组筛选弹窗
    var showSearch by remember { mutableStateOf(false) }            // 搜索弹窗
    var searchText by remember { mutableStateOf("") }               // 搜索输入框
    var showSort by remember { mutableStateOf(false) }              // 排序弹窗
    val query = vm.archiveQuery                                     // 搜索关键词（提到 VM，双击档案页可清空）
    var sortBy by remember { mutableIntStateOf(vm.archiveSort.value) } // 0=创建时间 1=排盘时间

    LaunchedEffect(refreshTick) { archives = vm.db.all() }

    // 筛选（分组 + 搜索）与排序（创建时间 / 排盘时间，均倒序）
    val shown = archives.filter { vm.archiveGroup.value == "g_all" || it.gid == vm.archiveGroup.value }
        .let { if (query.value.isNotEmpty()) it.filter { a ->
            (a.question + " " + a.gname + " " + a.keText + " " + a.time).contains(query.value, ignoreCase = true)
        } else it }
        .sortedByDescending { if (sortBy == 1) it.time else it.created.toString().padStart(20, '0') }

    Column(Modifier.fillMaxSize().background(BgColor)) {
        // 顶部标题栏右侧三按钮：搜索 / 排序 / 增加分组（导入导出已移到设置页）
        TopTabBar(trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, contentDescription = "搜索", tint = Ink,
                    modifier = Modifier.size(21.dp).clickable { searchText = query.value; showSearch = true })
                Spacer(Modifier.width(16.dp))
                Icon(Icons.Filled.SwapVert, contentDescription = "排序", tint = Ink,
                    modifier = Modifier.size(21.dp).clickable { showSort = true })
                Spacer(Modifier.width(16.dp))
                Icon(Icons.Filled.Add, contentDescription = "增加分组", tint = Ink,
                    modifier = Modifier.size(21.dp).clickable { addGroupName = ""; showAddGroup = true })
            }
        })
        // 分组条与标题栏留出间距，避免分组胶囊贴「花花金口诀」太近（对齐 web .archive-group-bar margin-top）
        Spacer(Modifier.height(20.dp))
        // 分组双交互：横向胶囊快速点选 + 右侧弹窗胶囊查看（与起课页同款缩小尺寸）
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                vm.groups.value.forEach { (gid, name) ->
                    val on = gid == vm.archiveGroup.value
                    Box(
                        Modifier.padding(end = 6.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (on) RedPrimary else CardColor)
                            .border(1.dp, if (on) RedPrimary else Color(0xFFD8D8DC), RoundedCornerShape(11.dp))
                            .clickable { vm.archiveGroup.value = gid }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text(name, fontSize = 12.sp, color = if (on) Color.White else Color(0xFF555555)) }
                }
            }
            val curName = vm.groups.value.firstOrNull { it.first == vm.archiveGroup.value }?.second ?: "全部"
            Box(
                Modifier.padding(start = 6.dp).clip(RoundedCornerShape(11.dp))
                    .background(CardColor)
                    .border(1.dp, Color(0xFFD8D8DC), RoundedCornerShape(11.dp))
                    .clickable { showGroupPick = true }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(curName, fontSize = 12.sp, color = Color(0xFF555555))
                    Spacer(Modifier.width(3.dp))
                    Text("▾", fontSize = 11.sp, color = Color(0xFF888888))
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("暂无课式\n排盘后点击「保存」即可归档", fontSize = 15.sp, color = Color(0xFFB0B0B5), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                items(shown, key = { it.id }) { a ->
                    SwipeArchiveItem(
                        archive = a,
                        onOpen = { vm.loadArchive(a); onOpen(a) },
                        onEdit = { editTarget = a; editText = a.question },
                        onDelete = { deleteTarget = a },
                        onMove = { moveTarget = a }
                    )
                }
            }
        }
    }

    // 编辑弹窗（iOS 风格：标题 + 输入框 + 取消/确定）
    editTarget?.let { target ->
        IosDialog(title = "编辑", onDismiss = { editTarget = null }) {
            OutlinedTextField(
                value = editText, onValueChange = { editText = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), maxLines = 5
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IosButton("取消", RedPrimary, false, Modifier.weight(1f)) { editTarget = null }
                IosButton("确定", RedPrimary, true, Modifier.weight(1f)) {
                    vm.db.update(target.copy(question = editText.trim()))
                    editTarget = null
                    refreshTick++
                    Toast.makeText(ctx, "已修改占问", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    // 删除确认弹窗
    deleteTarget?.let { target ->
        IosDialog(title = "删除", onDismiss = { deleteTarget = null }) {
            Text("确定删除该记录吗？", fontSize = 16.sp, color = Ink, modifier = Modifier.padding(bottom = 12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IosButton("取消", RedPrimary, false, Modifier.weight(1f)) { deleteTarget = null }
                IosButton("确定", RedPrimary, true, Modifier.weight(1f)) {
                    vm.db.delete(target.id)
                    if (vm.currentRecordId.value == target.id) vm.currentRecordId.value = null
                    deleteTarget = null
                    refreshTick++
                    Toast.makeText(ctx, "已删除", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    // 新增分组弹窗（与起课页一致：最多4字、不可重名）
    if (showAddGroup) {
        IosDialog(title = "添加分组(最多4个字)", onDismiss = { showAddGroup = false }) {
            OutlinedTextField(
                value = addGroupName, onValueChange = { addGroupName = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true, maxLines = 1
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IosButton("取消", RedPrimary, false, Modifier.weight(1f)) { showAddGroup = false }
                IosButton("确定", RedPrimary, true, Modifier.weight(1f)) {
                    val name = vm.addGroup(addGroupName)
                    if (name == null) {
                        Toast.makeText(ctx, "名称为空、超过4字或已存在", Toast.LENGTH_SHORT).show()
                    } else {
                        vm.archiveGroup.value = vm.groups.value.last().first // 切到新分组
                        showAddGroup = false
                        Toast.makeText(ctx, "已添加分组：$name", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    // 单个档案移到分组弹窗
    moveTarget?.let { target ->
        CenterDialog("移到分组", onDismiss = { moveTarget = null }) {
            FlowRow {
                vm.groups.value.forEach { (id, name) ->
                    val on = target.gid == id
                    Box(
                        Modifier
                            .padding(end = 10.dp, bottom = 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (on) RedPrimary else CardColor)
                            .border(1.dp, if (on) RedPrimary else Color(0xFFD8D8DC), RoundedCornerShape(18.dp))
                            .clickable {
                                vm.db.update(target.copy(gid = id, gname = name))
                                moveTarget = null
                                refreshTick++
                                Toast.makeText(ctx, "已移到分组「$name」", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(name + if (on) " ✓" else "", fontSize = 14.sp,
                            color = if (on) Color.White else Color(0xFF555555))
                    }
                }
            }
        }
    }
    // 分组筛选弹窗：列出全部分组，点选后筛选（与混合版「选择分组」一致）
    if (showGroupPick) {
        CenterDialog("选择分组", onDismiss = { showGroupPick = false }) {
            FlowRow {
                vm.groups.value.forEach { (id, name) ->
                    val on = vm.archiveGroup.value == id
                    Box(
                        Modifier
                            .padding(end = 10.dp, bottom = 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (on) RedPrimary else CardColor)
                            .border(1.dp, if (on) RedPrimary else Color(0xFFD8D8DC), RoundedCornerShape(18.dp))
                            .clickable {
                                vm.archiveGroup.value = id
                                showGroupPick = false
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(name + if (on) " ✓" else "", fontSize = 14.sp,
                            color = if (on) Color.White else Color(0xFF555555))
                    }
                }
            }
        }
    }
    // 搜索弹窗：占位符「请输入搜索内容」，带搜索键
    if (showSearch) {
        IosDialog(title = "搜索档案", onDismiss = { showSearch = false }) {
            OutlinedTextField(
                value = searchText, onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true, maxLines = 1,
                placeholder = { Text("请输入搜索内容", color = Color(0xFFB0B0B5)) }
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IosButton("取消", RedPrimary, false, Modifier.weight(1f)) { showSearch = false }
                IosButton("搜索", RedPrimary, true, Modifier.weight(1f)) {
                    query.value = searchText.trim()
                    showSearch = false
                }
            }
        }
    }
    // 排序弹窗：当前项提示 + 「创建时间」「排盘时间」，选择即保存偏好
    if (showSort) {
        IosDialog(title = "档案排序", onDismiss = { showSort = false }) {
            Text("当前：" + if (sortBy == 1) "排盘时间" else "创建时间",
                fontSize = 13.sp, color = Muted, modifier = Modifier.padding(bottom = 10.dp))
            listOf(0 to "创建时间", 1 to "排盘时间").forEach { (v, label) ->
                val on = sortBy == v
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (on) RedSoft else CardColor)
                        .border(1.dp, if (on) RedPrimary else LineColor, RoundedCornerShape(12.dp))
                        .clickable {
                            sortBy = v
                            vm.setArchiveSort(v)
                            showSort = false
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, fontSize = 15.sp, color = if (on) RedPrimary else Ink,
                        modifier = Modifier.weight(1f))
                    if (on) Text("✓", fontSize = 15.sp, color = RedPrimary)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SwipeArchiveItem(
    archive: Archive, onOpen: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, onMove: () -> Unit
) {
    var offset by remember { mutableFloatStateOf(0f) }
    val animated by animateFloatAsState(targetValue = offset)
    // 128dp = 12dp 左侧留白(卡片与编辑方块之间的缝隙) + 48 + 10 + 48 + 10 右留白；与 web 的 -128px 对齐
    val actionsWidth = 128.dp
    // 关键：拖拽 offset 是像素，滑出阈值必须按像素算，否则高密度屏上换算后
    // 卡片只滑出一小截，露出半个删除按钮。混合版是逻辑像素，两版对齐需转 px。
    val density = LocalDensity.current
    val actionsPx = with(density) { actionsWidth.toPx() }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF0F0F0))
    ) {
        // 底层编辑/删除按钮：图标各包一个带色圆角小方块，按钮区本身透明不铺底色。
        // 与 web 对齐：12dp 左缝 + 48dp 方块 + 13dp 圆角 + 10dp 间距 + 48dp 方块 + 10dp 右留白 = 128dp。
        Row(
            Modifier.align(Alignment.CenterEnd).width(actionsWidth)
                .padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF8A8A8F))
                    .clickable { onEdit() },
                Alignment.Center
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "编辑", tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(RedPrimary)
                    .clickable { onDelete() },
                Alignment.Center
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "删除", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        // 前景卡片
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = animated }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dx ->
                            offset = (offset + dx).coerceIn(-actionsPx, 0f)
                        },
                        onDragEnd = { offset = if (offset < -actionsPx * 0.42f) -actionsPx else 0f }
                    )
                }
                .clip(RoundedCornerShape(14.dp))
                .background(CardColor)
                .border(1.dp, LineColor, RoundedCornerShape(14.dp))
                .clickable { if (offset < -1f) offset = 0f else onOpen() }
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 需求4：占问不加粗
                Text(archive.question.ifEmpty { "（未填写占问）" }, fontSize = 15.sp,
                    color = Ink, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                // 分组标签：点击切换分组（带 ▾）。底层卡片有拖拽手势，这里加 clickable 须掐断点击冒泡由 Compose 的 clickable 消费。
                Row(
                    Modifier
                        .background(RedSoft, RoundedCornerShape(10.dp))
                        .clickable { onMove() }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(archive.gname, fontSize = 12.sp, color = RedPrimary)
                    Spacer(Modifier.width(2.dp))
                    Text("▾", fontSize = 10.sp, color = RedPrimary)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("${archive.time} · 地分${archive.difeng} · ${archive.boundary}" + if (archive.yuejiang.isEmpty()) "" else "·${archive.yuejiang}",
                fontSize = 12.sp, color = Muted)
        }
    }
}

@Composable
private fun IosDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ScrimDialog(
        onDismiss,
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp)
            .background(Color(0xFFF7F7F8), RoundedCornerShape(16.dp))
            .padding(22.dp)
    ) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(bottom = 10.dp))
        content()
    }
}

@Composable
private fun IosButton(label: String, color: Color, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (filled) {
        Button(onClick = onClick, modifier = modifier.height(46.dp), shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = color)) { Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier.height(46.dp), shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, color)) { Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color) }
    }
}
