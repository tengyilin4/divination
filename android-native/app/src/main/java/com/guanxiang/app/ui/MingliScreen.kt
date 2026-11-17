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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MingliScreen(onOpenBazi: () -> Unit, onOpenZiwei: () -> Unit, onOpenHistory: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text("命理", color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("传统命理 · 排盘推演", color = C.TextDim, fontSize = 11.sp)

        Spacer(Modifier.height(18.dp))

        MingliEntry(
            icon = "☯",
            title = "八字排盘",
            desc = "四柱十神 · 五行大运 · 真太阳时校正",
            tint = C.Primary,
            onClick = onOpenBazi,
        )
        Spacer(Modifier.height(12.dp))
        MingliEntry(
            icon = "✧",
            title = "紫微斗数",
            desc = "十二宫盘 · 主星辅星 · 五行局",
            tint = C.Gold,
            onClick = onOpenZiwei,
        )
        Spacer(Modifier.height(12.dp))
        MingliEntry(
            icon = "📜",
            title = "历史记录",
            desc = "查看历次解读 · 收藏与标签",
            tint = C.Green,
            onClick = onOpenHistory,
        )

        Spacer(Modifier.height(18.dp))
        Disclaimer()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MingliEntry(
    icon: String,
    title: String,
    desc: String,
    tint: Color,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        Brush.linearGradient(listOf(tint.copy(alpha = 0.35f), tint.copy(alpha = 0.12f))),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (icon == "☯") {
                    YinYang(size = 22.dp, light = Color(0xFFD8B4FE), dark = Color(0xFF3B1E6E))
                } else {
                    Text(icon, color = tint, fontSize = 19.sp)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(desc, color = C.TextDim, fontSize = 10.sp)
            }
            Text("›", color = C.TextDim, fontSize = 20.sp)
        }
    }
}
