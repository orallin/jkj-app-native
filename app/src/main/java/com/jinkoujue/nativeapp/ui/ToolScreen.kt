package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScreen(vm: AppViewModel, onCalculated: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("金口诀排盘", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(value = vm.question.value, onValueChange = { vm.question.value = it },
            label = { Text("占问内容") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(value = vm.time.value, onValueChange = { vm.time.value = it },
            label = { Text("起课时间 (YYYY-MM-DD HH:MM)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(14.dp))

        Text("地分", fontSize = 15.sp)
        FlowRowWrap(items = AppViewModel.ZHI_LIST, selected = vm.difeng.value) { vm.difeng.value = it }
        Spacer(Modifier.height(14.dp))

        Text("月将边界", fontSize = 15.sp)
        FlowRowWrap(items = AppViewModel.BOUNDARIES.map { it.second },
            selected = if (vm.boundary.value == "jie") "节气" else "中气") { label ->
            vm.boundary.value = if (label == "节气") "jie" else "zhongqi"
        }
        Spacer(Modifier.height(14.dp))

        Text("昼夜", fontSize = 15.sp)
        FlowRowWrap(items = AppViewModel.DAYNIGHTS.map { it.second },
            selected = AppViewModel.DAYNIGHTS.first { it.first == vm.daynight.value }.second) { label ->
            vm.daynight.value = AppViewModel.DAYNIGHTS.first { it.second == label }.first
        }
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(value = vm.yuejiang.value, onValueChange = { vm.yuejiang.value = it },
            label = { Text("手动月将支（空=自动）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(24.dp))

        Button(onClick = { vm.calculate(); onCalculated() }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("排盘", fontSize = 17.sp)
        }
    }
}

/** 轻量换行 Chip 组，避免依赖 FlowRow 实验 API。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlowRowWrap(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    // 用 Column + Row 手动每 6 个一行
    items.chunked(6).forEach { chunk ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            chunk.forEach { item ->
                val on = item == selected
                FilterChip(selected = on, onClick = { onSelect(item) }, label = { Text(item) })
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
