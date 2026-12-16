package com.jinkoujue.nativeapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinkoujue.nativeapp.theme.*

/** 设置页：层级与日历/起课/档案一致（底部导航入口）。目前两个入口：档案分组、导入/导出。 */
@Composable
fun SettingsScreen(onBack: () -> Unit, onGroups: () -> Unit, onTransfer: () -> Unit) {
    Column(Modifier.fillMaxSize().background(BgColor)) {
        // 顶部返回 + 居中标题
        Box(
            Modifier.fillMaxWidth().height(52.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onBack() }
                    .padding(10.dp)
            ) {
                Text("‹", fontSize = 30.sp, color = Ink)
            }
            Text("设置", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(CardColor)
        ) {
            SettingRow(Icons.Filled.People, "档案分组", onGroups)
            Box(Modifier.fillMaxWidth().padding(start = 58.dp).height(1.dp).background(LineColor))
            SettingRow(Icons.Filled.Settings, "导入/导出", onTransfer)
        }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
        Text("›", fontSize = 24.sp, color = Muted)
    }
}
