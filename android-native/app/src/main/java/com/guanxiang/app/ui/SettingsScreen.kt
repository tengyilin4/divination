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
import com.guanxiang.app.data.Net
import com.guanxiang.app.data.ZodiacRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(onOpenHistory: () -> Unit, onLogout: () -> Unit) {
    var birth by remember { mutableStateOf("") }
    var server by remember { mutableStateOf(Net.baseUrl) }
    var editingServer by remember { mutableStateOf(false) }
    var role by remember { mutableStateOf("user") }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                val user = Net.get("/api/user").getAsJsonObject("user")
                birth = user?.get("birth_date")?.asString ?: ""
                role = user?.get("role")?.asString ?: "user"
            }
        }
    }

    val sign = if (birth.length >= 10) ZodiacRepo.fromBirthDate(birth) else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text("设置", color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        Spacer(Modifier.height(16.dp))

        // 账号
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            Brush.linearGradient(listOf(C.Primary, C.PrimaryDeep)),
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (Net.username ?: "观").take(1),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        Net.username ?: "未登录",
                        color = C.Text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (role == "admin") "管理员" else "普通用户",
                        color = C.TextDim,
                        fontSize = 10.sp,
                    )
                }
            }
        }

        SectionTitle("出生日期")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "用于推算你的星座，格式 2004-06-15",
                    color = C.TextDim,
                    fontSize = 10.sp,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = birth,
                    onValueChange = { birth = it.take(10) },
                    placeholder = { Text("YYYY-MM-DD", fontSize = 12.sp, color = C.TextDim) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                if (sign != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "推算星座：${sign.icon} ${sign.name} · ${sign.element}",
                        color = C.Primary,
                        fontSize = 10.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                PrimaryButton("保存", Modifier.fillMaxWidth()) {
                    scope.launch {
                        try {
                            Net.put("/api/user/birth", mapOf("birth_date" to birth))
                            message = "已保存"
                        } catch (e: Exception) {
                            message = Net.friendly(e)
                        }
                    }
                }
            }
        }

        SectionTitle("服务器")
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp), onClick = { editingServer = !editingServer }) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("后端地址", color = C.Text, fontSize = 13.sp)
                    Text(
                        if (editingServer) "收起" else "修改",
                        color = C.Primary,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(Net.baseUrl, color = C.TextDim, fontSize = 10.sp)
                if (editingServer) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = server,
                        onValueChange = { server = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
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
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton("保存地址", Modifier.fillMaxWidth()) {
                        Net.setBaseUrl(server)
                        message = "地址已保存，重新登录后生效"
                    }
                }
            }
        }

        SectionTitle("其他")
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp), onClick = onOpenHistory) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("历史记录", color = C.Text, fontSize = 13.sp)
                Text("›", color = C.TextDim, fontSize = 18.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
            Column {
                Text("关于观象", color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "版本 2.0.0 · 安卓原生客户端\nKotlin + Jetpack Compose\n后端 Flask + SQLite + 大模型 RAG",
                    color = C.TextDim,
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                )
            }
        }

        if (message != null) {
            Spacer(Modifier.height(10.dp))
            Text(message!!, color = C.Green, fontSize = 10.sp)
        }

        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(Color(0x22FF7A90), RoundedCornerShape(14.dp))
                .clickableNoRipple {
                    Net.logout()
                    onLogout()
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("退出登录", color = C.Rose, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(12.dp))
        Disclaimer()
        Spacer(Modifier.height(24.dp))
    }
}
