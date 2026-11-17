package com.guanxiang.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.guanxiang.app.data.FortuneItem
import com.guanxiang.app.data.Net
import com.guanxiang.app.data.ReadingItem
import com.guanxiang.app.data.ZodiacRepo
import com.guanxiang.app.data.ZodiacSign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    onOpenSign: (String) -> Unit,
) {
    val ctx = LocalContext.current
    remember { ZodiacRepo.load(ctx); true }

    var fortunes by remember { mutableStateOf<List<FortuneItem>>(emptyList()) }
    var recent by remember { mutableStateOf<List<ReadingItem>>(emptyList()) }
    var mySign by remember { mutableStateOf<ZodiacSign?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            // 我的星座：优先按资料里的出生日期推算
            runCatching {
                val user = Net.get("/api/user").getAsJsonObject("user")
                val birth = user?.get("birth_date")?.asString
                if (!birth.isNullOrBlank()) mySign = ZodiacRepo.fromBirthDate(birth)
            }
            mySign = mySign ?: ZodiacRepo.byName("天秤座")

            runCatching {
                val res = Net.get("/api/fortune/overview")
                val type = object : TypeToken<List<FortuneItem>>() {}.type
                fortunes = Gson().fromJson(res.getAsJsonArray("items"), type) ?: emptyList()
            }
            runCatching {
                val res = Net.get("/api/history?page_size=3")
                val type = object : TypeToken<List<ReadingItem>>() {}.type
                recent = Gson().fromJson(res.getAsJsonArray("readings"), type) ?: emptyList()
            }
        }
    }

    val mine = fortunes.firstOrNull { it.sign == mySign?.name }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))

        // 顶部品牌行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YinYang(size = 22.dp, light = Color(0xFFD8B4FE), dark = Color(0xFF3B1E6E))
                Spacer(Modifier.width(8.dp))
                Text("观象", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            }
            Text("探索宇宙之道", color = C.TextDim, fontSize = 10.sp)
        }

        Spacer(Modifier.height(14.dp))

        // 星辰指引 banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0x00A78BFA), Color(0x33A78BFA), Color(0x00A78BFA))
                    ),
                    RoundedCornerShape(17.dp)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "✦  星辰指引 · 预知未来  ✦",
                color = Color(0xFFD8CCFF),
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }

        Spacer(Modifier.height(14.dp))

        // 今日星座主卡
        TodaySignCard(
            sign = mySign,
            fortune = mine,
            onClick = { mySign?.let { onOpenSign(it.name) } ?: onNavigate("zodiac") },
        )

        // 全部星座
        SectionHeader("✦ 全部星座今日运势", "查看全部") { onNavigate("zodiac") }
        SignGrid(fortunes) { onOpenSign(it) }

        // 最近记录
        SectionHeader("📜 最近记录", if (recent.isEmpty()) null else "全部") { onNavigate("history") }
        if (recent.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                Text("还没有记录，试试排一次八字或抽三张塔罗牌", color = C.TextDim, fontSize = 11.sp)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recent.forEach { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(C.Primary.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(typeIcon(item.type), fontSize = 14.sp)
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.input_data.take(22), color = C.Text, fontSize = 12.sp, maxLines = 1)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${item.type} · ${item.created_at.take(16)}",
                                    color = C.TextDim,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI 对话入口
        Spacer(Modifier.height(18.dp))
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("✦", color = C.Gold, fontSize = 13.sp)
                    Spacer(Modifier.width(6.dp))
                    Text("AI 对话", color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "你好呀！我是你的 AI 观象助手 🪐 你可以问我关于感情、运势、人际关系等问题，我会为你提供积极的指引和建议～",
                    color = C.TextDim,
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .background(Color(0x1A000000), RoundedCornerShape(19.dp))
                            .clickableNoRipple { onNavigate("assistant") },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            "输入你的问题...",
                            color = C.TextDim,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 14.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .background(
                                Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDeep)),
                                RoundedCornerShape(19.dp)
                            )
                            .clickableNoRipple { onNavigate("assistant") }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("发送", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Disclaimer()
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SectionHeader(title: String, action: String?, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (action != null) {
            Text(
                action,
                color = C.TextDim,
                fontSize = 10.sp,
                modifier = Modifier.clickableNoRipple(onAction),
            )
        }
    }
}

@Composable
private fun TodaySignCard(sign: ZodiacSign?, fortune: FortuneItem?, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF4C1D95), Color(0xFF6D28D9), Color(0xFF3B1E6E))
                ),
                RoundedCornerShape(18.dp)
            )
            .clickableNoRipple(onClick)
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(0x33FFFFFF), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(sign?.icon ?: "♎", color = Color.White, fontSize = 18.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            sign?.name ?: "天秤座",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(sign?.date ?: "9.23 - 10.23", color = Color(0xFFD8B4FE), fontSize = 9.sp)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${fortune?.overall ?: 70}",
                        color = C.Gold,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("今日运势", color = Color(0xFFD8B4FE), fontSize = 9.sp)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                fortune?.summary ?: "今日整体运势平稳向上，适合主动争取想要的机会。",
                color = Color(0xFFEDE7F6),
                fontSize = 11.sp,
                lineHeight = 17.sp,
            )

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("幸运色 ${fortune?.lucky_color ?: "蓝色"}")
                Chip("幸运数字 ${fortune?.lucky_number ?: 4}")
            }
        }
    }
}

@Composable
private fun Chip(text: String) {
    Box(
        modifier = Modifier
            .background(Color(0x26FFFFFF), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, color = Color(0xFFEDE7F6), fontSize = 9.sp)
    }
}

@Composable
private fun SignGrid(fortunes: List<FortuneItem>, onClick: (String) -> Unit) {
    val signs = ZodiacRepo.all()
    val scoreMap = fortunes.associate { it.sign to it.overall }

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        signs.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { sign ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(C.Card.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                            .clickableNoRipple { onClick(sign.name) }
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(C.Primary.copy(alpha = 0.14f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(sign.icon, color = Color(0xFFD8B4FE), fontSize = 15.sp)
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(sign.name, color = C.Text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(2.dp))
                        Text(sign.date, color = C.TextDim, fontSize = 8.sp, maxLines = 1)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${scoreMap[sign.name] ?: 70}分",
                            color = C.Gold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun typeIcon(type: String): String = when (type) {
    "八字" -> "☯"
    "塔罗" -> "🃏"
    "解梦" -> "🌙"
    "聊天" -> "💬"
    "星座" -> "⭐"
    else -> "✦"
}
