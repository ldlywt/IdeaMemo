package com.ldlywt.note.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

// 与移动端一致的橙色主题
private val Orange = Color(0xFFE0651A)
private val Cream = Color(0xFFFFF3E6)
private val Ink = Color(0xFF2B1A0E)

private data class SampleNote(val title: String, val body: String, val tag: String, val time: String)

// 示例数据（第一阶段原型，尚未接真实数据层）
private val sampleNotes = listOf(
    SampleNote("灵感来了，随手就记下", "桌面版第一阶段原型：左侧边栏、中间卡片列表、右侧详情预览。后续接真实数据层后，这里就是你的全部笔记。", "碎碎记", "刚刚"),
    SampleNote("4.0 大改版记录", "全新详情页、渲染式 Markdown 编辑、AI 聊天界面、标签快速定位。数据在自己手里。", "工作", "昨天"),
    SampleNote("周末计划", "爬山、买菜、把桌面版原型跑起来打包 exe 试试。", "生活点滴", "周六"),
    SampleNote("读书摘抄", "把想法写下来，它就不再只是想法了。#标签 让碎片也能被找回。", "读书", "上周"),
)

private data class NavItem(val label: String, val icon: ImageVector)

private val navItems = listOf(
    NavItem("全部笔记", Icons.Outlined.NoteAlt),
    NavItem("标签", Icons.Outlined.Label),
    NavItem("日历", Icons.Outlined.CalendarMonth),
    NavItem("统计", Icons.Outlined.BarChart),
    NavItem("设置", Icons.Outlined.Settings),
)

fun main() = application {
    val state = rememberWindowState(size = DpSize(1100.dp, 750.dp))
    Window(onCloseRequest = ::exitApplication, title = "IdeaMemo", state = state) {
        MaterialTheme(
            colorScheme = lightColorScheme(primary = Orange, background = Cream, surface = Color.White, onSurface = Ink)
        ) {
            App()
        }
    }
}

@Composable
private fun App() {
    var selectedNav by remember { mutableStateOf(0) }
    var selectedNote by remember { mutableStateOf(sampleNotes.first()) }
    Row(Modifier.fillMaxSize().background(Cream)) {
        // 左侧边栏
        Column(
            Modifier.width(210.dp).fillMaxHeight().background(Color.White).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("IdeaMemo", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Orange)
            Text("桌面版 · 原型", fontSize = 12.sp, color = Color.Gray)
            Spacer(Modifier.height(16.dp))
            navItems.forEachIndexed { i, item ->
                val selected = i == selectedNav
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (selected) Cream else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { selectedNav = i }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(item.icon, contentDescription = item.label, tint = if (selected) Orange else Color.Gray, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(item.label, color = if (selected) Orange else Ink, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("示例数据 · 未接数据层", fontSize = 11.sp, color = Color.Gray)
        }
        // 中间卡片列表
        Column(Modifier.width(360.dp).fillMaxHeight().padding(16.dp)) {
            Text(navItems[selectedNav].label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(12.dp))
            if (selectedNav == 0) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(sampleNotes) { note ->
                        Card(
                            Modifier.fillMaxWidth().clickable { selectedNote = note },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (note == selectedNote) 4.dp else 1.dp)
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(note.title, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1)
                                Spacer(Modifier.height(4.dp))
                                Text(note.body, color = Color.DarkGray, fontSize = 13.sp, maxLines = 2)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(50), color = Cream) {
                                        Text("#${note.tag}", color = Orange, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(note.time, fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("「${navItems[selectedNav].label}」后续阶段实现", color = Color.Gray)
                }
            }
        }
        // 右侧详情预览
        Card(
            Modifier.weight(1f).fillMaxHeight().padding(top = 16.dp, end = 16.dp, bottom = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(24.dp)) {
                Surface(shape = RoundedCornerShape(50), color = Cream) {
                    Text("#${selectedNote.tag}", color = Orange, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text(selectedNote.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(6.dp))
                Text(selectedNote.time, fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(16.dp))
                Text(selectedNote.body, fontSize = 15.sp, lineHeight = 24.sp, color = Ink)
            }
        }
    }
}
