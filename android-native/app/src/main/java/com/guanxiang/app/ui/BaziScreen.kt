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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guanxiang.app.data.BaziResult
import com.guanxiang.app.data.Net
import com.guanxiang.app.data.Pillar
import com.google.gson.Gson
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Composable
fun BaziScreen(onBack: () -> Unit) {
    var year by remember { mutableStateOf("2004") }
    var month by remember { mutableStateOf("6") }
    var day by remember { mutableStateOf("15") }
    var hour by remember { mutableStateOf("14") }
    var minute by remember { mutableStateOf("30") }
    var gender by remember { mutableStateOf("male") }
    var longitude by remember { mutableStateOf("110.3") }

    var result by remember { mutableStateOf<BaziResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var aiText by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    fun calculate() {
        error = null
        loading = true
        scope.launch {
            try {
                val res = Net.post(
                    "/api/bazi/calc",
                    mapOf(
                        "year" to (year.toIntOrNull() ?: 2000),
                        "month" to (month.toIntOrNull() ?: 1),
                        "day" to (day.toIntOrNull() ?: 1),
                        "hour" to (hour.toIntOrNull() ?: 0),
                        "minute" to (minute.toIntOrNull() ?: 0),
                        "longitude" to (longitude.toDoubleOrNull() ?: 120.0),
                        "gender" to gender,
                        "location" to "",
                    )
                )
                result = Gson().fromJson(res.getAsJsonObject("data"), BaziResult::class.java)
                aiText = ""
            } catch (e: Exception) {
                error = e.message ?: "排盘失败"
            } finally {
                loading = false
            }
        }
    }

    fun askAi() {
        val r = result ?: return
        val prompt = buildPrompt(r, gender)
        aiText = ""
        aiLoading = true
        scope.launch {
            try {
                Net.sse("/api/ai/bazi", mapOf("prompt" to prompt)).collect { delta ->
                    aiText += delta
                }
            } catch (e: Exception) {
                aiText += "\n\n[解读中断] ${e.message}"
            } finally {
                aiLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("←", color = C.TextDim, fontSize = 18.sp, modifier = Modifier.clickableNoRipple(onBack))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("八字命理", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                Text("节气定月 · 真太阳时校正 · 十神大运", color = C.TextDim, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(18.dp))

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("出生信息", color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(year, { year = it }, "年", Modifier.weight(1.3f))
                    NumField(month, { month = it }, "月", Modifier.weight(1f))
                    NumField(day, { day = it }, "日", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(hour, { hour = it }, "时", Modifier.weight(1f))
                    NumField(minute, { minute = it }, "分", Modifier.weight(1f))
                    NumField(longitude, { longitude = it }, "出生地经度", Modifier.weight(1.6f), allowDot = true)
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GenderPill("乾造 · 男", gender == "male", Modifier.weight(1f)) { gender = "male" }
                    GenderPill("坤造 · 女", gender == "female", Modifier.weight(1f)) { gender = "female" }
                }

                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error!!, color = C.Rose, fontSize = 12.sp)
                }

                Spacer(Modifier.height(16.dp))
                PrimaryButton("开始排盘", Modifier.fillMaxWidth(), loading = loading) { calculate() }
            }
        }

        val r = result
        if (r != null) {
            SectionTitle("四柱命盘")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                r.pillars.forEach { p -> PillarCard(p, Modifier.weight(1f)) }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat("日主", "${r.day_master.stem}${r.day_master.element}", Modifier.weight(1f))
                MiniStat("生肖", r.zodiac, Modifier.weight(1f))
                MiniStat("大运", r.luck.direction, Modifier.weight(1f))
            }

            SectionTitle("五行力量")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("木", "火", "土", "金", "水").forEach { e ->
                        val s = r.five_elements[e]
                        if (s != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(e, color = elementColor(e), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .background(Color(0x22FFFFFF), RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((s.percent / 100.0).coerceIn(0.02, 1.0).toFloat())
                                            .height(8.dp)
                                            .background(elementColor(e), RoundedCornerShape(4.dp))
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "${s.percent}%",
                                    color = C.TextDim,
                                    fontSize = 11.sp,
                                    modifier = Modifier.width(44.dp),
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "最旺：${r.strongest}    最弱：${r.weakest}",
                        color = C.TextDim,
                        fontSize = 11.sp,
                    )
                }
            }

            SectionTitle("大运排盘")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                r.luck.cycles.forEach { c ->
                    Column(
                        modifier = Modifier
                            .width(62.dp)
                            .background(C.Card.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${c.start_age}岁", color = C.TextDim, fontSize = 9.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(c.stem, color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(c.branch, color = C.Primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(c.ten_god, color = C.TextDim, fontSize = 9.sp, maxLines = 1)
                    }
                }
            }

            if (r.shensha.isNotEmpty()) {
                SectionTitle("神煞")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    r.shensha.forEach { s ->
                        Box(
                            modifier = Modifier
                                .background(C.Primary.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text("${s.name} · ${s.pillar}", color = C.Text, fontSize = 11.sp)
                        }
                    }
                }
            }

            SectionTitle("AI 深度解读")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    if (aiText.isBlank() && !aiLoading) {
                        Text(
                            "结合命理知识库（RAG 检索）对这张命盘做整体解读，\n包括性格、事业、感情与近期走势。",
                            color = C.TextDim,
                            fontSize = 12.sp,
                            lineHeight = 20.sp,
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                    if (aiText.isNotBlank()) {
                        MarkdownText(text = aiText + if (aiLoading) " ▌" else "")
                        Spacer(Modifier.height(12.dp))
                    }
                    PrimaryButton(
                        text = if (aiText.isBlank()) "生成 AI 解读" else "重新解读",
                        modifier = Modifier.fillMaxWidth(),
                        loading = aiLoading,
                    ) { askAi() }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Disclaimer()
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun NumField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    allowDot: Boolean = false,
) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val filtered = input.filter { it.isDigit() || (allowDot && it == '.') }
            onChange(filtered.take(6))
        },
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDot) KeyboardType.Decimal else KeyboardType.Number
        ),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedTextColor = C.Text,
            unfocusedTextColor = C.Text,
            focusedBorderColor = C.Primary,
            unfocusedBorderColor = C.Line,
            focusedLabelColor = C.Primary,
            unfocusedLabelColor = C.TextDim,
            cursorColor = C.Primary,
            focusedContainerColor = Color(0x1A000000),
            unfocusedContainerColor = Color(0x1A000000),
        ),
    )
}

@Composable
private fun GenderPill(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clickableNoRipple(onClick)
            .background(
                if (selected) Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDeep))
                else Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0x22FFFFFF))),
                RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) Color.White else C.TextDim,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun PillarCard(p: Pillar, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(C.Card.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(p.label, color = C.TextDim, fontSize = 10.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            p.stem,
            color = elementColor(p.element),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            p.branch,
            color = elementColor(p.element).copy(alpha = 0.82f),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(p.ten_god, color = C.Gold, fontSize = 9.sp, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(p.nayin, color = C.TextDim, fontSize = 8.sp, maxLines = 1)
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(C.Card.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(label, color = C.TextDim, fontSize = 10.sp)
    }
}

private fun buildPrompt(r: BaziResult, gender: String): String {
    val pillars = r.pillars.joinToString(" ") { it.stem + it.branch }
    val elements = r.five_elements.entries.joinToString("、") { "${it.key}${it.value.percent}%" }
    val luck = r.luck.cycles.take(5).joinToString("、") { "${it.start_age}岁${it.pillar}" }
    val shensha = r.shensha.joinToString("、") { "${it.name}(${it.pillar})" }.ifBlank { "无" }
    return """
        请解读以下八字命盘：
        出生：${r.input.year}年${r.input.month}月${r.input.day}日 ${r.input.hour}时${r.input.minute}分（${if (gender == "male") "男" else "女"}）
        真太阳时：${r.solar_time.true_solar}
        四柱：$pillars
        日主：${r.day_master.stem}${r.day_master.element}（${r.day_master.yin_yang}）
        生肖：${r.zodiac}
        五行分布：$elements（最旺 ${r.strongest}，最弱 ${r.weakest}）
        大运（${r.luck.direction}，${r.luck.start_age.years}岁起运）：$luck
        神煞：$shensha

        请从性格特质、事业财运、感情婚姻、健康建议四个方面分析，并给出近期运势提示。
    """.trimIndent()
}
