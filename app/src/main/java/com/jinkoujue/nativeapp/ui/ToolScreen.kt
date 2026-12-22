package com.jinkoujue.nativeapp.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScreen(vm: AppViewModel, onCalculated: () -> Unit) {
    val ctx = LocalContext.current
    var sheet by remember { mutableStateOf("") } // time/difeng/number/jiang/daynight/benming/gender/group

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(BgColor)) {
        TopTabBar()
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {

            // 分组横条
            GroupBar(vm.groups.value, vm.groupId.value, onSelect = { vm.groupId.value = it }) { sheet = "group" }
            Spacer(Modifier.height(12.dp))

            // 占问栏 + 字数统计 + 清空
            FieldCard {
                OutlinedTextField(
                    value = vm.form.question.value,
                    onValueChange = { if (it.length <= 3000) vm.form.question.value = it },
                    placeholder = { Text("请输入问题", fontSize = 14.sp, color = Color(0xFFB0B0B5)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp)
                )
                Text("⊗", fontSize = 20.sp, color = Color(0xFFBBBBBB), modifier = Modifier.clickable { vm.form.question.value = "" })
            }
            // 需求5：计数改为「档案数 / ♾️」，前面是当前档案总数，♾️ 固定
            Text("${vm.archives.value.size} / ♾️", fontSize = 13.sp, color = Color(0xFFA8A8AD),
                modifier = Modifier.padding(top = 8.dp, end = 6.dp, bottom = 8.dp).align(Alignment.End))

            // 时间栏 + 刷新按钮
            FieldCard(onClick = { sheet = "time" }) {
                Text(vm.form.time.value, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Text("⟳", fontSize = 20.sp, color = Color(0xFF777777), modifier = Modifier.clickable {
                    vm.form.time.value = vm.nowStr()
                    Toast.makeText(ctx, "已刷新为当前时间", Toast.LENGTH_SHORT).show()
                })
            }
            Spacer(Modifier.height(18.dp))

            // 选择行：地分 / 数字地分
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectField("地分选择", vm.form.difeng.value, Modifier.weight(1f)) { sheet = "difeng" }
                MiniField("数字地分", Modifier.width(118.dp)) { sheet = "number" }
            }
            Spacer(Modifier.height(14.dp))
            // 换将 / 本命
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectField("换将选择", vm.boundaryLabel(vm.form.boundary.value) + if (vm.form.yuejiang.value.isEmpty()) "" else "·${vm.form.yuejiang.value}", Modifier.weight(1f)) { sheet = "jiang" }
                MiniField("本命", Modifier.width(118.dp), vm.form.benming.value.ifEmpty { "空" }) { sheet = "benming" }
            }
            Spacer(Modifier.height(14.dp))
            // 昼夜 / 性别
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectField("昼夜选择", vm.daynightLabel(vm.form.daynight.value), Modifier.weight(1f)) { sheet = "daynight" }
                MiniField("性别", Modifier.width(118.dp), vm.form.gender.value.ifEmpty { "空" }) { sheet = "gender" }
            }
            Spacer(Modifier.height(26.dp))

            // 重置 / 排盘
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlineButton("重置", { vm.resetForm(); Toast.makeText(ctx, "已重置", Toast.LENGTH_SHORT).show() }, Modifier.weight(1f))
                PrimaryButton("排盘", {
                    vm.resultFrom.value = "tool"
                    vm.currentRecordId.value = null
                    vm.loadNotesIntoUi()
                    vm.calculate()
                    onCalculated()
                }, Modifier.weight(1f))
            }
        }
    }

    // ---------- 弹窗 ----------
    when (sheet) {
        "time" -> TimeSheet(vm, onDismiss = { sheet = "" })
        "difeng", "jiang", "daynight", "benming", "gender" -> ChoiceSheet(vm, sheet) { sheet = "" }
        "number" -> NumberDialog(onDismiss = { sheet = "" }, onPick = { z ->
            vm.form.difeng.value = z
            Toast.makeText(ctx, "地分 $z", Toast.LENGTH_SHORT).show()
        })
        "group" -> GroupDialog(onDismiss = { sheet = "" }, onAdd = { name ->
            val added = vm.addGroup(name)
            Toast.makeText(ctx, if (added != null) "已添加分组：$added" else "名称无效或已存在", Toast.LENGTH_SHORT).show()
        })
    }
}

@Composable
private fun SelectField(label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    FieldCard(modifier, onClick) {
        Text(label, fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
private fun MiniField(label: String, modifier: Modifier, value: String = "", onClick: () -> Unit) {
    FieldCard(modifier, onClick) {
        Text(if (value.isEmpty()) label else "$label：$value", fontSize = 15.sp, color = Color(0xFF333333))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceSheet(vm: AppViewModel, kind: String, onDismiss: () -> Unit) {
    // 起课页的选择只改起课表单 form；不触发结果页重排（排盘时统一 calculate）。
    // 选择后立即关闭；换将的节气/中气切换不关闭，选支后才关闭。
    val f = vm.form
    when (kind) {
        "difeng" -> BottomSheet(onDismiss) {
            SheetTitleRow("地分选择", f.difeng.value)
            ZhiGrid(f.difeng.value, onSelect = {
                f.difeng.value = it; onDismiss()
            })
        }
        "jiang" -> BottomSheet(onDismiss) {
            SheetTitleRow("换将", vm.boundaryLabel(f.boundary.value) + if (f.yuejiang.value.isEmpty()) "" else "·${f.yuejiang.value}")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceChip("节气", f.boundary.value == "jie", { f.boundary.value = "jie" }, Modifier.weight(1f))
                ChoiceChip("中气", f.boundary.value == "zhongqi", { f.boundary.value = "zhongqi" }, Modifier.weight(1f))
            }
            ZhiGrid(f.yuejiang.value, onSelect = {
                f.yuejiang.value = if (f.yuejiang.value == it) "" else it
                onDismiss()
            })
        }
        "daynight" -> BottomSheet(onDismiss) {
            SheetTitleRow("昼夜", vm.daynightLabel(f.daynight.value))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppViewModel.DAYNIGHTS.forEach { (v, label) ->
                    ChoiceChip(label, f.daynight.value == v, {
                        f.daynight.value = v; onDismiss()
                    }, Modifier.weight(1f))
                }
            }
        }
        "benming" -> BottomSheet(onDismiss) {
            SheetTitleRow("本命", f.benming.value.ifEmpty { "空" })
            ZhiGrid(f.benming.value, includeEmpty = true, onSelect = {
                f.benming.value = it; onDismiss()
            })
        }
        "gender" -> BottomSheet(onDismiss) {
            SheetTitleRow("性别", f.gender.value.ifEmpty { "空" })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("" to "空", "男" to "男", "女" to "女").forEach { (v, label) ->
                    ChoiceChip(label, f.gender.value == v, {
                        f.gender.value = v; onDismiss()
                    }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun NumberDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    CenterDialog("数字地分", onDismiss) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input, onValueChange = { input = it.filter { c -> c.isDigit() } },
                placeholder = { Text("请输入5位数字", fontSize = 14.sp) },
                modifier = Modifier.weight(1f), singleLine = true
            )
            Button(
                onClick = { input = (10000..99999).random().toString() },
                modifier = Modifier.height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardColor),
                shape = RoundedCornerShape(10.dp)
            ) { Text("🎲", fontSize = 20.sp) }
        }
        Text("数字除 12 取余：子=1 丑=2 … 戌=11 亥=0", fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onDismiss, Modifier.weight(1f)) { Text("取消", color = RedPrimary) }
            Button(onClick = {
                val n = input.toIntOrNull() ?: return@Button
                val r = Math.floorMod(n, 12)
                val idx = if (r == 0) 11 else r - 1
                onPick(AppViewModel.ZHI_LIST[idx])
                onDismiss()
            }, Modifier.weight(1f), shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) { Text("确定") }
        }
    }
}

@Composable
private fun GroupDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    CenterDialog("添加分组(最多4个字)", onDismiss) {
        OutlinedTextField(
            value = input, onValueChange = { if (it.length <= 4) input = it },
            placeholder = { Text("请输入分组名称", fontSize = 14.sp) },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onDismiss, Modifier.weight(1f)) { Text("取消", color = RedPrimary) }
            Button(onClick = { onAdd(input); onDismiss() }, Modifier.weight(1f), shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)) { Text("确定") }
        }
    }
}
