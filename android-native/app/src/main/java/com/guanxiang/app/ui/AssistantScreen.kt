package com.guanxiang.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guanxiang.app.data.Net
import kotlinx.coroutines.launch

data class ChatMsg(val role: String, val content: String)

@Composable
fun AssistantScreen(onBack: () -> Unit) {
    val messages = remember { mutableStateListOf<ChatMsg>() }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var conversationId by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages.size, messages.lastOrNull()?.content) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || sending) return
        input = ""
        messages.add(ChatMsg("user", text))
        messages.add(ChatMsg("assistant", ""))
        sending = true

        scope.launch {
            try {
                val body = mutableMapOf<String, Any?>("message" to text)
                conversationId?.let { body["conversation_id"] = it }
                Net.sse("/api/ai/chat", body).collect { delta ->
                    val last = messages.lastIndex
                    messages[last] = messages[last].copy(content = messages[last].content + delta)
                }
                if (messages.last().content.isBlank()) {
                    messages[messages.lastIndex] = ChatMsg("assistant", "（没有收到回复，请稍后再试）")
                }
            } catch (e: Exception) {
                val last = messages.lastIndex
                messages[last] = ChatMsg(
                    "assistant",
                    messages[last].content.ifBlank { "" } + "\n\n[连接失败] ${e.message}"
                )
            } finally {
                sending = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "←",
                color = C.TextDim,
                fontSize = 18.sp,
                modifier = Modifier.clickableNoRipple(onBack),
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        Brush.linearGradient(listOf(C.Primary, C.PrimaryDeep)),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                YinYang(size = 20.dp, light = Color.White, dark = Color(0xFF3B1E6E))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("观象 AI 助手", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (sending) "正在思考…" else "在线 · 可多轮追问",
                    color = if (sending) C.Gold else C.Green,
                    fontSize = 10.sp,
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        YinYang(size = 54.dp, light = Color(0xFFD8B4FE), dark = Color(0xFF3B1E6E))
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "你好，我是观象助手",
                            color = C.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "可以问我关于感情、运势、人际关系的问题，\n我会结合传统命理给你一些思路。",
                            color = C.TextDim,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
            items(messages.size) { index ->
                val msg = messages[index]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.role == "user") Arrangement.End else Arrangement.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .background(
                                if (msg.role == "user") Color(0xFF5B21B6) else C.Card.copy(alpha = 0.8f),
                                RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (msg.role == "user") 16.dp else 4.dp,
                                    bottomEnd = if (msg.role == "user") 4.dp else 16.dp,
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        if (msg.content.isBlank() && sending) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.5.dp,
                                    color = C.Primary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("正在解读…", color = C.TextDim, fontSize = 12.sp)
                            }
                        } else {
                            MarkdownText(
                                text = msg.content,
                                color = if (msg.role == "user") Color.White else C.Text,
                                baseSize = 13,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("输入你的问题…", fontSize = 13.sp, color = C.TextDim) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(22.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() }),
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
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        Brush.linearGradient(listOf(C.Primary, C.PrimaryDeep)),
                        RoundedCornerShape(16.dp)
                    )
                    .clickableNoRipple { send() },
                contentAlignment = Alignment.Center,
            ) {
                Text("↑", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
