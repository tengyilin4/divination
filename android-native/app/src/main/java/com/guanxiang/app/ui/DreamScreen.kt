package com.guanxiang.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.guanxiang.app.data.DreamItem
import com.guanxiang.app.data.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val categories = listOf("全部", "动物", "人物", "自然", "生活", "情绪", "物品", "场景", "身体")

@Composable
fun DreamScreen() {
    var keyword by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("全部") }
    var items by remember { mutableStateOf<List<DreamItem>>(emptyList()) }
    var total by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<DreamItem?>(null) }

    suspend fun load() {
        loading = true
        withContext(Dispatchers.IO) {
            runCatching {
                val q = buildString {
                    append("/api/dreams?page=1&page_size=20")
                    if (keyword.isNotBlank()) append("&keyword=${java.net.URLEncoder.encode(keyword, "UTF-8")}")
                    if (category != "全部") append("&category=${java.net.URLEncoder.encode(category, "UTF-8")}")
                }
                val res = Net.get(q)
                val type = object : TypeToken<List<DreamItem>>() {}.type
                items = Gson().fromJson(res.getAsJsonArray("items"), type) ?: emptyList()
                total = res.get("total")?.asInt ?: 0
            }
        }
        loading = false
    }

    LaunchedEffect(keyword, category) {
        if (keyword.isNotBlank()) delay(320)
        load()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text("周公解梦", color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("315 条词条 · BM25 检索增强", color = C.TextDim, fontSize = 12.sp)

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = keyword,
            onValueChange = { keyword = it },
            placeholder = { Text("梦见什么？试试「蛇」「水」「考试」", fontSize = 12.sp, color = C.TextDim) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = C.Text,
                unfocusedTextColor = C.Text,
                focusedBorderColor = C.Primary,
                unfocusedBorderColor = C.Line,
                cursorColor = C.Primary,
                focusedContainerColor = Color(0x1A000000),
                unfocusedContainerColor = Color(0x1A000000),
            ),
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            categories.forEach { c ->
                val selectedChip = c == category
                Box(
                    modifier = Modifier
                        .clickableNoRipple { category = c }
                        .background(
                            if (selectedChip) Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDeep))
                            else Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x1FFFFFFF))),
                            RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        c,
                        color = if (selectedChip) Color.White else C.TextDim,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("共 $total 条词条", color = C.TextDim, fontSize = 11.sp)
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items.forEach { item ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                    onClick = { selected = item },
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .background(C.Primary.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(item.category, color = C.Primary, fontSize = 9.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(item.title, color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            item.traditional,
                            color = C.TextDim,
                            fontSize = 11.sp,
                            lineHeight = 18.sp,
                            maxLines = 2,
                        )
                    }
                }
            }
        }

        if (items.isEmpty() && !loading) {
            Spacer(Modifier.height(40.dp))
            Text(
                "没有找到相关词条",
                color = C.TextDim,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(28.dp))
    }

    selected?.let { item ->
        DreamDetailDialog(item = item, onDismiss = { selected = null })
    }
}

@Composable
private fun DreamDetailDialog(item: DreamItem, onDismiss: () -> Unit) {
    var aiText by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun askAi() {
        aiText = ""
        aiLoading = true
        scope.launch {
            try {
                Net.sse("/api/ai/dream", mapOf("dream" to item.title.replace("梦见", ""))).collect { d ->
                    aiText += d
                }
            } catch (e: Exception) {
                aiText += "\n\n[解读中断] ${e.message}"
            } finally {
                aiLoading = false
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .background(C.BgMid, RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.title, color = C.Text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .background(C.Primary.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(item.category, color = C.Primary, fontSize = 9.sp)
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    item.keywords.joinToString(" · "),
                    color = C.TextDim,
                    fontSize = 10.sp,
                )

                Spacer(Modifier.height(16.dp))
                Text("传统解梦", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(item.traditional, color = C.Text, fontSize = 13.sp, lineHeight = 21.sp)

                Spacer(Modifier.height(16.dp))
                Text("心理分析", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(item.psychology, color = C.Text, fontSize = 13.sp, lineHeight = 21.sp)

                Spacer(Modifier.height(18.dp))

                if (aiText.isNotBlank()) {
                    MarkdownText(text = aiText + if (aiLoading) " ▌" else "", baseSize = 13)
                    Spacer(Modifier.height(14.dp))
                }

                PrimaryButton(
                    text = if (aiText.isBlank()) "AI 深度解读" else "重新解读",
                    modifier = Modifier.fillMaxWidth(),
                    loading = aiLoading,
                ) { askAi() }

                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickableNoRipple(onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("关闭", color = C.TextDim, fontSize = 13.sp)
                }
            }
        }
    }
}
