package com.guanxiang.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guanxiang.app.data.DrawnCard
import com.guanxiang.app.data.Net
import com.guanxiang.app.data.TarotRepo
import com.guanxiang.app.data.TarotSpread
import kotlinx.coroutines.launch

@Composable
fun TarotScreen() {
    val ctx = LocalContext.current
    remember { TarotRepo.load(ctx); true }

    val spreads = remember { TarotRepo.allSpreads() }
    var spreadKey by remember { mutableStateOf(spreads.firstOrNull()?.key ?: "three") }
    val spread = remember(spreadKey) { TarotRepo.spread(spreadKey) }

    val drawn = remember { mutableStateListOf<DrawnCard>() }
    val flipped = remember { mutableStateListOf<Boolean>() }
    var round by remember { mutableStateOf(0) }

    var aiText by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun shuffle() {
        drawn.clear()
        flipped.clear()
        drawn.addAll(TarotRepo.draw(spread))
        repeat(drawn.size) { flipped.add(false) }
        aiText = ""
        round++
    }

    fun askAi() {
        if (drawn.isEmpty()) return
        val lines = drawn.mapIndexed { i, d ->
            "${d.position}：${d.card.name}（${if (d.reversed) "逆位" else "正位"}）— ${d.interpretation()}"
        }.joinToString("\n")
        val prompt = "我使用的牌阵是「${spread.name}」（${spread.desc}）。\n抽到的牌如下：\n$lines\n\n请按牌位逐一解读，并给出整体建议。"
        aiText = ""
        aiLoading = true
        scope.launch {
            try {
                Net.sse("/api/ai/chat", mapOf("message" to prompt)).collect { delta ->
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
        Spacer(Modifier.height(14.dp))
        Text("塔罗牌", color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("78 张完整牌义 · 正逆位解读", color = C.TextDim, fontSize = 12.sp)

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            spreads.forEach { s ->
                SpreadChip(s, s.key == spreadKey) {
                    spreadKey = s.key
                    drawn.clear(); flipped.clear(); aiText = ""
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(spread.desc, color = C.TextDim, fontSize = 11.sp)

        Spacer(Modifier.height(16.dp))

        if (drawn.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🃏", fontSize = 40.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("静心默想你的问题", color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "牌面会映照你当下的心境与走向",
                        color = C.TextDim,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    PrimaryButton("洗牌抽牌", Modifier.fillMaxWidth()) { shuffle() }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                drawn.forEachIndexed { index, card ->
                    TarotCardView(
                        card = card,
                        revealed = flipped.getOrElse(index) { false },
                        compact = spread.positions.size > 5,
                        onClick = {
                            if (index < flipped.size) flipped[index] = !flipped[index]
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("重新洗牌", Modifier.weight(1f)) { shuffle() }
                PrimaryButton(
                    "AI 解读",
                    Modifier.weight(1f),
                    loading = aiLoading,
                    enabled = flipped.count { it } > 0,
                ) { askAi() }
            }

            if (aiText.isNotBlank()) {
                Spacer(Modifier.height(18.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    MarkdownText(text = aiText + if (aiLoading) " ▌" else "")
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SpreadChip(spread: TarotSpread, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clickable(onClick = onClick)
            .background(
                if (selected) Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDeep))
                else Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x1FFFFFFF))),
                RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            "${spread.name} · ${spread.positions.size}张",
            color = if (selected) Color.White else C.TextDim,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun TarotCardView(
    card: DrawnCard,
    revealed: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = tween(420),
        label = "flip",
    )
    val w = if (compact) 76.dp else 104.dp
    val h = if (compact) 122.dp else 168.dp

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(w)
                .height(h)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (rotation <= 90f) {
                // 牌背
                Box(
                    modifier = Modifier
                        .size(w, h)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF3B1E6E), Color(0xFF1E1040), Color(0xFF4C1D95))
                            ),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("✦", color = C.Gold.copy(alpha = 0.75f), fontSize = if (compact) 20.sp else 26.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("观象", color = C.Gold.copy(alpha = 0.45f), fontSize = 9.sp, letterSpacing = 2.sp)
                    }
                }
            } else {
                // 牌面（用旋转抵消镜像）
                Box(
                    modifier = Modifier
                        .size(w, h)
                        .graphicsLayer { rotationY = 180f }
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2B1C50), Color(0xFF1A1030))
                            ),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(card.card.icon, fontSize = if (compact) 20.sp else 26.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            card.card.name,
                            color = C.Text,
                            fontSize = if (compact) 10.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (card.reversed) "逆位" else "正位",
                            color = if (card.reversed) C.Rose else C.Green,
                            fontSize = 8.sp,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            card.position,
            color = C.TextDim,
            fontSize = 9.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(w),
            maxLines = 2,
        )
    }
}
