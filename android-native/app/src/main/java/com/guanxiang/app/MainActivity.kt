package com.guanxiang.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.guanxiang.app.data.Net
import com.guanxiang.app.ui.AssistantScreen
import com.guanxiang.app.ui.AuthScreen
import com.guanxiang.app.ui.BaziScreen
import com.guanxiang.app.ui.C
import com.guanxiang.app.ui.DreamScreen
import com.guanxiang.app.ui.GuanxiangTheme
import com.guanxiang.app.ui.HistoryScreen
import com.guanxiang.app.ui.HomeScreen
import com.guanxiang.app.ui.MingliScreen
import com.guanxiang.app.ui.NightBackground
import com.guanxiang.app.ui.SettingsScreen
import com.guanxiang.app.ui.TarotScreen
import com.guanxiang.app.ui.YinYang
import com.guanxiang.app.ui.ZiweiScreen
import com.guanxiang.app.ui.ZodiacScreen
import com.guanxiang.app.ui.clickableNoRipple

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Net.init(this)

        setContent {
            GuanxiangTheme {
                var loggedIn by remember { mutableStateOf(Net.isLoggedIn()) }
                var route by remember { mutableStateOf("home") }
                var signSel by remember { mutableStateOf("天秤座") }

                NightBackground {
                    if (!loggedIn) {
                        AuthScreen(onLoggedIn = { loggedIn = true; route = "home" })
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                                Box(modifier = Modifier.weight(1f)) {
                                    when (route) {
                                        "zodiac" -> ZodiacScreen(signSel) { signSel = it }
                                        "tarot" -> TarotScreen()
                                        "dream" -> DreamScreen()
                                        "mingli" -> MingliScreen(
                                            onOpenBazi = { route = "bazi" },
                                            onOpenZiwei = { route = "ziwei" },
                                            onOpenHistory = { route = "history" },
                                        )

                                        "settings" -> SettingsScreen(
                                            onOpenHistory = { route = "history" },
                                            onLogout = { loggedIn = false; route = "home" },
                                        )

                                        "bazi" -> BaziScreen(onBack = { route = "mingli" })
                                        "ziwei" -> ZiweiScreen(onBack = { route = "mingli" })
                                        "history" -> HistoryScreen(onBack = { route = "mingli" })
                                        "assistant" -> AssistantScreen(onBack = { route = "home" })
                                        else -> HomeScreen(
                                            onNavigate = { route = it },
                                            onOpenSign = { signSel = it; route = "zodiac" },
                                        )
                                    }
                                }
                                BottomBar(current = tabOf(route)) { route = it }
                            }

                            if (route != "assistant") {
                                FloatingAssistant(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .navigationBarsPadding()
                                        .padding(end = 16.dp, bottom = 86.dp)
                                ) { route = "assistant" }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 子页面归属到对应的底部 Tab */
private fun tabOf(route: String): String = when (route) {
    "bazi", "ziwei", "history" -> "mingli"
    else -> route
}

private data class NavItem(val key: String, val icon: String, val label: String)

private val navItems = listOf(
    NavItem("home", "🏠", "首页"),
    NavItem("zodiac", "⭐", "星座"),
    NavItem("tarot", "🃏", "塔罗"),
    NavItem("dream", "🌙", "解梦"),
    NavItem("mingli", "☯", "命理"),
    NavItem("settings", "⚙", "设置"),
)

@Composable
private fun BottomBar(current: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .background(Color(0xD91A1030), RoundedCornerShape(20.dp))
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navItems.forEach { item ->
            val selected = item.key == current
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(48.dp)
                    .clickableNoRipple { onSelect(item.key) }
                    .padding(vertical = 1.dp),
            ) {
                if (item.icon == "☯") {
                    YinYang(size = 16.dp, light = Color(0xFFD8B4FE), dark = Color(0xFF3B1E6E))
                } else {
                    Text(item.icon, fontSize = 16.sp)
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    item.label,
                    color = if (selected) C.Primary else C.TextDim,
                    fontSize = 9.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .height(2.dp)
                        .width(14.dp)
                        .background(
                            if (selected) C.Primary else Color.Transparent,
                            RoundedCornerShape(1.dp),
                        )
                ) {}
            }
        }
    }
}

/** 右下角 AI 助手浮球 */
@Composable
private fun FloatingAssistant(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .size(48.dp)
            .background(
                Brush.linearGradient(listOf(Color(0xFFA78BFA), Color(0xFF6D28D9))),
                CircleShape
            )
            .clickableNoRipple(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("✦", color = Color.White, fontSize = 20.sp)
    }
}
