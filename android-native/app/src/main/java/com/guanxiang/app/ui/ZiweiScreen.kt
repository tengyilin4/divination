package com.guanxiang.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.google.gson.Gson
import com.guanxiang.app.data.Net
import com.guanxiang.app.data.ZiweiPalace
import com.guanxiang.app.data.ZiweiResult
import kotlinx.coroutines.launch

private val shichen = listOf(
    "早子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥", "晚子"
)

/** 十二宫在 4×4 盘面上的位置：按地支顺序 寅→丑 */
private val palaceSlot = mapOf(
    0 to (3 to 0), 1 to (2 to 0), 2 to (1 to 0), 3 to (0 to 0),
    4 to (0 to 1), 5 to (0 to 2), 6 to (0 to 3),
    7 to (1 to 3), 8 to (2 to 3), 9 to (3 to 3),
    10 to (3 to 2), 11 to (3 to 1),
)

@Composable
fun ZiweiScreen(onBack: () -> Unit) {
    var year by remember { mutableStateOf("2004") }
    var month by remember { mutableStateOf("6") }
    var day by remember { mutableStateOf("15") }
    var timeIndex by remember { mutableStateOf(7) }
    var gender by remember { mutableStateOf("male") }

    var result by remember { mutableStateOf<ZiweiResult?>(null) }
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
                    "/api/ziwei/calc",
                    mapOf(
                        "year" to (year.toIntOrNull() ?: 2000),
                        "month" to (month.toIntOrNull() ?: 1),
                        "day" to (day.toIntOrNull() ?: 1),
                        "time_index" to timeIndex,
                        "gender" to gender,
                    )
                )
                result = Gson().fromJson(res.getAsJsonObject("data"), ZiweiResult::class.java)
                aiText = ""
            } catch (e: Exception) {
                error = Net.friendly(e)
            } finally {
                loading = false
            }
        }
    }

    fun askAi() {
        val r = result ?: return
        val stars = r.palaces.joinToString("；") { p ->
            val major = p.majorStars.joinToString("、") { it.name + it.brightness }
            "${p.name}(${p.heavenlyStem}${p.earthlyBranch})：${major.ifBlank { "无主星" }}"
        }
        val prompt = """
            请解读以下紫微斗数命盘：
            阳历：${r.solarDate}　农历：${r.lunarDate}
            四柱：${r.chineseDate}　时辰：${r.time}
            五行局：${r.fiveElementsClass}　命主：${r.soul}　身主：${r.body}
            十二宫：$stars

            请从命宫格局、性格特质、事业财运、感情婚姻、健康建议五个方面分析。
        """.trimIndent()

        aiText = ""
        aiLoading = true
        scope.launch {
            try {
                Net.sse("/api/ai/ziwei", mapOf("prompt" to prompt)).collect { aiText += it }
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
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("←", color = C.TextDim, fontSize = 18.sp, modifier = Modifier.clickableNoRipple(onBack))
            Spacer(Modifier.width(12.dp))
            Text("紫微斗数", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text("十二宫 · 主星辅星 · 五行局", color = C.TextDim, fontSize = 11.sp)

        Spacer(Modifier.height(14.dp))

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZiweiNum(year, { year = it }, "年", Modifier.weight(1.3f))
                    ZiweiNum(month, { month = it }, "月", Modifier.weight(1f))
                    ZiweiNum(day, { day = it }, "日", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("乾造 · 男", gender == "male", Modifier.weight(1f)) { gender = "male" }
                    Pill("坤造 · 女", gender == "female", Modifier.weight(1f)) { gender = "female" }
                }
                Spacer(Modifier.height(12.dp))
                Text("出生时辰", color = C.TextDim, fontSize = 10.sp)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    shichen.forEachIndexed { idx, label ->
                        val on = idx == timeIndex
                        Box(
                            modifier = Modifier
                                .background(
                                    if (on) Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDeep))
                                    else Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x1FFFFFFF))),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickableNoRipple { timeIndex = idx }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                label,
                                color = if (on) Color.White else C.TextDim,
                                fontSize = 11.sp,
                                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }

                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error!!, color = C.Rose, fontSize = 11.sp)
                }

                Spacer(Modifier.height(14.dp))
                PrimaryButton("开始排盘", Modifier.fillMaxWidth(), loading = loading) { calculate() }
            }
        }

        val r = result
        if (r != null) {
            SectionTitle("紫微命盘")

            // 基本信息
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InfoChip("农历 ${r.lunarDate}")
                InfoChip("四柱 ${r.chineseDate}")
                InfoChip("${r.fiveElementsClass}")
                InfoChip("命主 ${r.soul}")
                InfoChip("身主 ${r.body}")
            }

            Spacer(Modifier.height(12.dp))

            ZiweiChart(r)

            Spacer(Modifier.height(8.dp))
            Text(
                "※ 星曜后括号内为庙旺利陷，红色为四化",
                color = C.TextDim,
                fontSize = 9.sp,
            )

            SectionTitle("AI 命盘解读")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    if (aiText.isBlank()) {
                        Text(
                            "结合紫微知识库对这张命盘做格局分析，\n包括命宫主星、事业财运与感情走向。",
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
                        text = if (aiText.isBlank()) "生成 AI 解读" else "重新解读",
                        modifier = Modifier.fillMaxWidth(),
                        loading = aiLoading,
                    ) { askAi() }
                }
            }

            Spacer(Modifier.height(12.dp))
            Disclaimer()
        }

        Spacer(Modifier.height(24.dp))
    }
}

/** 传统 4×4 十二宫盘面，中间 2×2 放基本信息 */
@Composable
private fun ZiweiChart(r: ZiweiResult) {
    val byIndex = r.palaces.associateBy { it.index }

    @Composable
    fun cell(index: Int, modifier: Modifier = Modifier) {
        val p = byIndex[index]
        Box(
            modifier = modifier
                .height(96.dp)
                .background(C.Card.copy(alpha = 0.72f))
                .border(0.5.dp, C.Line)
                .padding(4.dp)
        ) {
            if (p != null) PalaceCell(p)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, C.Line, RoundedCornerShape(10.dp))
    ) {
        Row(Modifier.fillMaxWidth()) {
            cell(3, Modifier.weight(1f))
            cell(4, Modifier.weight(1f))
            cell(5, Modifier.weight(1f))
            cell(6, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                cell(2, Modifier.fillMaxWidth())
                cell(1, Modifier.fillMaxWidth())
            }
            CenterBox(r, Modifier.weight(2f))
            Column(Modifier.weight(1f)) {
                cell(7, Modifier.fillMaxWidth())
                cell(8, Modifier.fillMaxWidth())
            }
        }
        Row(Modifier.fillMaxWidth()) {
            cell(0, Modifier.weight(1f))
            cell(11, Modifier.weight(1f))
            cell(10, Modifier.weight(1f))
            cell(9, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CenterBox(r: ZiweiResult, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(192.dp)
            .background(Color(0x33A78BFA))
            .padding(10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("紫微斗数", color = C.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text(r.solarDate, color = C.Text, fontSize = 9.sp)
        Spacer(Modifier.height(3.dp))
        Text(r.lunarDate, color = C.TextDim, fontSize = 9.sp)
        Spacer(Modifier.height(8.dp))
        Text(r.fiveElementsClass, color = C.Primary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text("命主 ${r.soul}　身主 ${r.body}", color = C.TextDim, fontSize = 8.sp)
        Spacer(Modifier.height(3.dp))
        Text("${r.time}（${r.timeRange}）", color = C.TextDim, fontSize = 8.sp)
    }
}

@Composable
private fun PalaceCell(p: ZiweiPalace) {
    Column(modifier = Modifier.fillMaxSize()) {
        // 主星
        p.majorStars.forEach { s ->
            Row {
                Text(s.name, color = C.Gold, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                if (s.brightness.isNotBlank()) {
                    Text(s.brightness, color = C.TextDim, fontSize = 7.sp, modifier = Modifier.padding(start = 1.dp))
                }
                if (s.mutagen.isNotBlank()) {
                    Text(s.mutagen, color = C.Rose, fontSize = 7.sp, modifier = Modifier.padding(start = 1.dp))
                }
            }
        }
        // 辅星
        val minor = p.minorStars.take(3).joinToString(" ") { it.name }
        if (minor.isNotBlank()) {
            Text(minor, color = Color(0xFFB9A9E0), fontSize = 7.sp, lineHeight = 10.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                p.name + if (p.isBodyPalace) "·身" else "",
                color = if (p.name == "命宫") C.Primary else C.Text,
                fontSize = 8.sp,
                fontWeight = if (p.name == "命宫") FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
            )
            Text("${p.heavenlyStem}${p.earthlyBranch}", color = C.TextDim, fontSize = 7.sp)
        }
    }
}

@Composable
private fun InfoChip(text: String) {
    Box(
        modifier = Modifier
            .background(C.Card.copy(alpha = 0.8f), RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text, color = C.TextDim, fontSize = 9.sp)
    }
}

@Composable
private fun ZiweiNum(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onChange(input.filter { it.isDigit() }.take(4)) },
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(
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
private fun Pill(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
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
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
        )
    }
}
