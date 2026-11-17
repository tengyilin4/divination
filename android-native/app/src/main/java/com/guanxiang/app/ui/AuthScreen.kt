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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guanxiang.app.data.Net
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(onLoggedIn: () -> Unit) {
    var isRegister by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var server by remember { mutableStateOf(Net.baseUrl) }
    var showServer by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var connState by remember { mutableStateOf(0) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun submit() {
        error = null
        if (username.isBlank() || password.isBlank()) {
            error = "请填写用户名和密码"
            return
        }
        if (isRegister && password != confirm) {
            error = "两次输入的密码不一致"
            return
        }
        Net.setBaseUrl(server)
        loading = true
        scope.launch {
            try {
                if (isRegister) {
                    Net.post("/api/register", mapOf("username" to username.trim(), "password" to password))
                }
                val res = Net.post("/api/login", mapOf("username" to username.trim(), "password" to password))
                val token = res.get("token")?.asString
                val name = res.getAsJsonObject("user")?.get("username")?.asString ?: username
                if (token.isNullOrBlank()) {
                    error = "登录失败：未获取到令牌"
                } else {
                    Net.saveSession(token, name)
                    onLoggedIn()
                }
            } catch (e: Exception) {
                error = Net.friendly(e)
                showServer = true
            } finally {
                loading = false
            }
        }
    }

    NightBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(70.dp))

            YinYang(size = 62.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                "观象",
                color = C.Text,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "观天之道 · 执天之行",
                color = C.TextDim,
                fontSize = 13.sp,
                letterSpacing = 2.sp,
            )

            Spacer(Modifier.height(38.dp))

            GlassCard(modifier = Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TabPill("登录", !isRegister) { isRegister = false; error = null }
                        Spacer(Modifier.width(10.dp))
                        TabPill("注册", isRegister) { isRegister = true; error = null }
                    }

                    Spacer(Modifier.height(20.dp))

                    DarkField(
                        value = username,
                        onValueChange = { username = it },
                        label = "用户名",
                    )
                    Spacer(Modifier.height(12.dp))
                    DarkField(
                        value = password,
                        onValueChange = { password = it },
                        label = "密码",
                        password = true,
                    )
                    if (isRegister) {
                        Spacer(Modifier.height(12.dp))
                        DarkField(
                            value = confirm,
                            onValueChange = { confirm = it },
                            label = "确认密码",
                            password = true,
                        )
                    }

                    if (error != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(error!!, color = C.Rose, fontSize = 12.sp)
                    }

                    Spacer(Modifier.height(20.dp))
                    PrimaryButton(
                        text = if (isRegister) "注 册" else "登 录",
                        modifier = Modifier.fillMaxWidth(),
                        loading = loading,
                    ) { submit() }
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            when (connState) {
                                1 -> C.Green
                                2 -> C.Rose
                                else -> C.TextDim
                            },
                            CircleShape
                        )
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = Net.baseUrl,
                    color = C.TextDim,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (showServer) "收起" else "修改",
                    color = C.Primary,
                    fontSize = 11.sp,
                    modifier = Modifier.clickableNoRipple { showServer = !showServer },
                )
            }

            if (showServer) {
                Spacer(Modifier.height(10.dp))
                DarkField(
                    value = server,
                    onValueChange = { server = it; connState = 0 },
                    label = "http://192.168.x.x:5001",
                    keyboard = KeyboardType.Uri,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(C.Primary.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                            .clickableNoRipple {
                                connState = 0
                                testing = true
                                scope.launch {
                                    Net.setBaseUrl(server)
                                    val ok = Net.health(server)
                                    connState = if (ok) 1 else 2
                                    testing = false
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            if (testing) "检测中…" else "测试连接",
                            color = C.Primary,
                            fontSize = 11.sp,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = when (connState) {
                            1 -> "已连接"
                            2 -> "连接失败"
                            else -> "模拟器请用 10.0.2.2:5001"
                        },
                        color = when (connState) {
                            1 -> C.Green
                            2 -> C.Rose
                            else -> C.TextDim
                        },
                        fontSize = 10.sp,
                    )
                }
            }

            Spacer(Modifier.height(50.dp))
        }
    }
}

@Composable
fun TabPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(96.dp)
            .height(36.dp)
            .clickableNoRipple(onClick)
            .then(
                if (selected) Modifier.background(
                    Color(0xFF6D28D9), RoundedCornerShape(12.dp)
                ) else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) Color.White else C.TextDim,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
fun DarkField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    password: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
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
