package com.guanxiang.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.guanxiang.app.data.Net
import com.guanxiang.app.data.ReadingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val historyTypes = listOf("全部", "八字", "紫微", "塔罗", "解梦", "星座", "聊天")

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    var type by remember { mutableStateOf("全部") }
    var items by remember { mutableStateOf<List<ReadingItem>>(emptyList()) }
    var total by remember { mutableStateOf(0) }
    var expanded by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(type) {
        withContext(Dispatchers.IO) {
            runCatching {
                val q = if (type == "全部") "/api/history?page_size=30"
                else "/api/history?page_size=30&type=$type"
                val res = Net.get(q)
                val t = object : TypeToken<List<ReadingItem>>() {}.type
                items = Gson().fromJson(res.getAsJsonArray("readings"), t) ?: emptyList()
                total = res.get("total")?.asInt ?: 0
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("←", color = C.TextDim, fontSize = 18.sp, modifier = Modifier.clickableNoRipple(onBack))
            Spacer(Modifier.width(12.dp))
            Text("历史记录", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text("共 $total 条解读记录", color = C.TextDim, fontSize = 11.sp)

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            historyTypes.forEach { t ->
                val on = t == type
                Box(
                    modifier = Modifier
                        .background(
                            if (on) Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDeep))
                            else Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x1FFFFFFF))),
                            RoundedCornerShape(18.dp)
                        )
                        .clickableNoRipple { type = t }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        t,
                        color = if (on) Color.White else C.TextDim,
                        fontSize = 11.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (items.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
                Text("暂无记录", color = C.TextDim, fontSize = 12.sp)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items.forEach { item ->
                    val open = expanded == item.id
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = PaddingValues(14.dp),
                        onClick = { expanded = if (open) null else item.id },
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(C.Primary.copy(alpha = 0.16f), RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(typeIconOf(item.type), fontSize = 13.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.input_data.take(28),
                                        color = C.Text,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "${item.type} · ${item.created_at.take(16)}",
                                        color = C.TextDim,
                                        fontSize = 9.sp,
                                    )
                                }
                                if (item.is_favorite == 1) Text("★", color = C.Gold, fontSize = 13.sp)
                            }
                            if (open) {
                                Spacer(Modifier.height(10.dp))
                                MarkdownText(text = item.result, baseSize = 11)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

private fun typeIconOf(type: String): String = when (type) {
    "八字" -> "☯"
    "紫微" -> "✧"
    "塔罗" -> "🃏"
    "解梦" -> "🌙"
    "星座" -> "⭐"
    "聊天" -> "💬"
    else -> "✦"
}
