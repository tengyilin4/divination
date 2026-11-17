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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.guanxiang.app.data.FortuneItem
import com.guanxiang.app.data.Net
import com.guanxiang.app.data.ZodiacRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val periods = listOf(
    "day" to "今日",
    "week" to "本周",
    "month" to "本月",
    "year" to "今年",
)

@Composable
fun ZodiacScreen(selected: String, onSelect: (String) -> Unit) {
    val ctx = LocalContext.current
    remember { ZodiacRepo.load(ctx); true }

    var period by remember { mutableStateOf("day") }
    var fortune by remember { mutableStateOf<FortuneItem?>(null) }
    var loading by remember { mutableStateOf(false) }
    var aiText by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val sign = ZodiacRepo.byName(selected)
    val detail = ZodiacRepo.detailOf(selected)

    LaunchedEffect(selected, period) {
        loading = true
        aiText = ""
        withContext(Dispatchers.IO) {
            runCatching {
                val res = Net.get("/api/fortune/period?sign=$selected&period=$period")
                fortune = Gson().fromJson(res.getAsJsonObject("data"), FortuneItem::class.java)
            }
        }
        loading = false
    }

    fun askAi() {
        aiText = ""
        aiLoading = true
        scope.launch {
            try {
                Net.sse(
                    "/api/ai/zodiac",
                    mapOf(
                        "sign" to selected,
                        "birth_date" to (sign?.date ?: ""),
                        "element" to (sign?.element ?: ""),
                    )
                ).collect { aiText += it }
            } catch (e: Exception) {
                aiText += "\n\n[解读中断] ${Net.friendly(e)}"
            } finally {
                aiLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text("星座运势", color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("十二星座 · 每日更新", color = C.TextDim, fontSize = 11.sp)

        Spacer(Modifier.height(14.dp))

        // 星座选择
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ZodiacRepo.all().forEach { s ->
                val on = s.name == selected
                Column(
                    modifier = Modifier
                        .background(
                            if (on) Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDeep))
                            else Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x1FFFFFFF))),
                            RoundedCornerShape(14.dp)
                        )
                        .clickableNoRipple { onSelect(s.name) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(s.icon, color = if (on) Color.White else C.TextDim, fontSize = 15.sp)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        s.name.removeSuffix("座"),
                        color = if (on) Color.White else C.TextDim,
                        fontSize = 9.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 主运势卡
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF4C1D95), Color(0xFF6D28D9), Color(0xFF3B1E6E))
                    ),
                    RoundedCornerShape(20.dp)
                )
                .padding(18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x33FFFFFF), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(sign?.icon ?: "♎", color = Color.White, fontSize = 21.sp)
                        }
                        Spacer(Modifier.width(11.dp))
                        Column {
                            Text(
                                selected,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${sign?.date ?: ""} · ${sign?.element ?: ""}",
                                color = Color(0xFFD8B4FE),
                                fontSize = 9.sp,
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${fortune?.overall ?: "--"}",
                            color = C.Gold,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            fortune?.period_label ?: "今日",
                            color = Color(0xFFD8B4FE),
                            fontSize = 9.sp,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 周期切换
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    periods.forEach { (key, label) ->
                        val on = key == period
                        Box(
                            modifier = Modifier
                                .background(
                                    if (on) Color(0x40FFFFFF) else Color(0x1AFFFFFF),
                                    RoundedCornerShape(9.dp)
                                )
                                .clickableNoRipple { period = key }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                label,
                                color = if (on) Color.White else Color(0xCCD8B4FE),
                                fontSize = 10.sp,
                                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    fortune?.summary ?: "正在获取运势…",
                    color = Color(0xFFEDE7F6),
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                )

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .background(Color(0x26FFFFFF), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text("幸运色 ${fortune?.lucky_color ?: "-"}", color = Color(0xFFEDE7F6), fontSize = 9.sp)
                    }
                    Box(
                        modifier = Modifier
                            .background(Color(0x26FFFFFF), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text("幸运数字 ${fortune?.lucky_number ?: "-"}", color = Color(0xFFEDE7F6), fontSize = 9.sp)
                    }
                }
            }
        }

        // 四项分数
        SectionTitle("运势指数")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                val s = fortune?.scores
                ScoreBar("爱情", s?.love ?: 0, Color(0xFFFF7A90))
                ScoreBar("事业", s?.career ?: 0, C.Primary)
                ScoreBar("财运", s?.wealth ?: 0, C.Gold)
                ScoreBar("健康", s?.health ?: 0, C.Green)
            }
        }

        // 性格特质
        if (sign != null && sign.traits.isNotEmpty()) {
            SectionTitle("性格特质")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sign.traits.entries.forEach { (k, v) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(k, color = C.Text, fontSize = 11.sp, modifier = Modifier.width(64.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .background(Color(0x22FFFFFF), RoundedCornerShape(4.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((v / 100f).coerceIn(0.03f, 1f))
                                        .height(7.dp)
                                        .background(
                                            Brush.horizontalGradient(listOf(C.Primary, C.Gold)),
                                            RoundedCornerShape(4.dp)
                                        )
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("$v", color = C.TextDim, fontSize = 10.sp, modifier = Modifier.width(22.dp))
                        }
                    }
                }
            }

            if (detail != null) {
                SectionTitle("性格解读")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(detail.personality, color = C.Text, fontSize = 12.sp, lineHeight = 20.sp)
                }
            }
        }

        // AI 深度分析
        SectionTitle("AI 深度分析")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                if (aiText.isBlank()) {
                    Text(
                        "结合占星学对 $selected 做性格、运势与开运建议的深度分析。",
                        color = C.TextDim,
                        fontSize = 11.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                } else {
                    MarkdownText(text = aiText + if (aiLoading) " ▌" else "", baseSize = 12)
                    Spacer(Modifier.height(12.dp))
                }
                PrimaryButton(
                    text = if (aiText.isBlank()) "生成 AI 分析" else "重新分析",
                    modifier = Modifier.fillMaxWidth(),
                    loading = aiLoading,
                ) { askAi() }
            }
        }

        Spacer(Modifier.height(12.dp))
        Disclaimer()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ScoreBar(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.Text, fontSize = 11.sp, modifier = Modifier.width(34.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .background(Color(0x22FFFFFF), RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value / 100f).coerceIn(0.02f, 1f))
                    .height(7.dp)
                    .background(color, RoundedCornerShape(4.dp))
            )
        }
        Spacer(Modifier.width(9.dp))
        Text("$value", color = C.TextDim, fontSize = 10.sp, modifier = Modifier.width(22.dp))
    }
}
