package com.guanxiang.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 半透明玻璃卡片 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    if (onClick == null) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = C.Card.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, C.Line),
        ) {
            Box(Modifier.padding(padding)) { content() }
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = C.Card.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, C.Line),
            onClick = onClick,
        ) {
            Box(Modifier.padding(padding)) { content() }
        }
    }
}

/** 主按钮：紫色渐变 */
@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = if (enabled && !loading) {
                        Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDeep))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFF3A2B5C), Color(0xFF33254F)))
                    },
                    shape = RoundedCornerShape(14.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = if (enabled || loading) Color.White else C.TextDim,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** 小节标题 */
@Composable
fun SectionTitle(text: String, trailing: String? = null, onTrailingClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (trailing != null) {
            Text(
                text = trailing,
                color = C.Primary,
                fontSize = 12.sp,
                modifier = if (onTrailingClick != null) Modifier.clickableNoRipple(onTrailingClick) else Modifier,
            )
        }
    }
}

/** 极简 Markdown 渲染：标题 / 加粗 / 无序列表 / 段落 */
@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = C.Text,
    baseSize: Int = 14,
) {
    val lines = text.split("\n")
    Column(modifier) {
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trimEnd()
            val trimmedLine = line.trim()

            // 表格块：连续的 | ... | 行
            if (trimmedLine.startsWith("|") && trimmedLine.endsWith("|") && trimmedLine.length > 2) {
                val rows = mutableListOf<List<String>>()
                while (i < lines.size) {
                    val l = lines[i].trim()
                    if (!l.startsWith("|")) break
                    i++
                    if (l.matches(Regex("^\\|[\\s:|-]+\\|$"))) continue
                    rows.add(l.trim('|').split("|").map { it.trim() })
                }
                if (rows.isNotEmpty()) {
                    MdTable(rows, baseSize)
                    Spacer(Modifier.height(6.dp))
                }
                continue
            }

            when {
                line.isBlank() -> Spacer(Modifier.height(7.dp))

                line.trim().matches(Regex("^[-*_]{3,}$")) -> {
                    Spacer(Modifier.height(9.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
                    Spacer(Modifier.height(9.dp))
                }

                line.startsWith("#### ") || line.startsWith("### ") -> {
                    Text(
                        text = inlineMd(line.substringAfter("### ")),
                        color = C.Gold,
                        fontSize = (baseSize + 1).sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = (baseSize + 8).sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    )
                }

                line.startsWith("## ") || line.startsWith("# ") -> {
                    Text(
                        text = inlineMd(line.trimStart('#').trim()),
                        color = C.Primary,
                        fontSize = (baseSize + 3).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (baseSize + 10).sp,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                    )
                }

                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    Row(modifier = Modifier.padding(vertical = 2.dp)) {
                        Text("·  ", color = C.Primary, fontSize = baseSize.sp)
                        Text(
                            text = inlineMd(line.substring(2)),
                            color = color,
                            fontSize = baseSize.sp,
                            lineHeight = (baseSize + 8).sp,
                        )
                    }
                }

                line.matches(Regex("^\\d+[.、]\\s.*")) -> {
                    val dot = line.indexOfFirst { it == '.' || it == '、' }
                    Row(modifier = Modifier.padding(vertical = 2.dp)) {
                        Text(
                            line.substring(0, dot + 1) + " ",
                            color = C.Primary,
                            fontSize = baseSize.sp,
                        )
                        Text(
                            text = inlineMd(line.substring(dot + 1).trim()),
                            color = color,
                            fontSize = baseSize.sp,
                            lineHeight = (baseSize + 8).sp,
                        )
                    }
                }

                else -> Text(
                    text = inlineMd(line),
                    color = color,
                    fontSize = baseSize.sp,
                    lineHeight = (baseSize + 8).sp,
                    modifier = Modifier.padding(vertical = 1.dp),
                )
            }
            i++
        }
    }
}

/** Markdown 表格：首行当表头 */@Composable
private fun MdTable(rows: List<List<String>>, baseSize: Int) {
    val cols = rows.maxOf { it.size }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x14FFFFFF), RoundedCornerShape(10.dp))
    ) {
        rows.forEachIndexed { r, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (r == 0) C.Primary.copy(alpha = 0.16f) else Color.Transparent)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                for (c in 0 until cols) {
                    Text(
                        text = inlineMd(row.getOrElse(c) { "" }),
                        color = if (r == 0) C.Gold else C.Text,
                        fontSize = (baseSize - 1).sp,
                        lineHeight = (baseSize + 5).sp,
                        fontWeight = if (r == 0) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                    )
                }
            }
            if (r < rows.lastIndex) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
            }
        }
    }
}

/** 处理 **加粗** 与 `代码` 行内标记 */
private fun inlineMd(src: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < src.length) {
        when {
            src.startsWith("**", i) -> {
                val end = src.indexOf("**", i + 2)
                if (end > 0) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.Gold)) {
                        append(src.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(src.substring(i))
                    i = src.length
                }
            }

            src[i] == '`' -> {
                val end = src.indexOf('`', i + 1)
                if (end > 0) {
                    withStyle(SpanStyle(color = C.Green)) {
                        append(src.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(src[i]); i++
                }
            }

            else -> {
                append(src[i]); i++
            }
        }
    }
}

/** 去掉点击涟漪的轻量点击修饰符 */
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.clickable(
    interactionSource = MutableInteractionSource(),
    indication = null,
    onClick = onClick,
)

/**
 * 用 Canvas 绘制的太极图。
 * 不依赖字体里的 ☯ 字符（不同设备渲染差异大，可能变成实心黑圆）。
 */
@Composable
fun YinYang(
    size: Dp,
    light: Color = Color(0xFFEDE7F6),
    dark: Color = Color(0xFF3B1E6E),
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(light, radius = r, center = c)
        drawArc(
            color = dark,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(c.x - r, c.y - r),
            size = Size(r * 2, r * 2),
        )
        drawCircle(dark, radius = r / 2f, center = Offset(c.x, c.y - r / 2f))
        drawCircle(light, radius = r / 2f, center = Offset(c.x, c.y + r / 2f))
        drawCircle(light, radius = r / 6f, center = Offset(c.x, c.y - r / 2f))
        drawCircle(dark, radius = r / 6f, center = Offset(c.x, c.y + r / 2f))
    }
}

/** AI 内容统一免责声明 */
@Composable
fun Disclaimer() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x1AFFC96B), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text("⚠️", fontSize = 11.sp)
        Spacer(Modifier.width(8.dp))
        Text(
            "免责声明：本平台所有命理、星座、塔罗、解梦内容均由 AI 生成，仅供娱乐与自我探索参考，" +
                "请理性看待，勿作为医疗、法律、投资或人生决策依据。",
            color = C.TextDim,
            fontSize = 9.sp,
            lineHeight = 14.sp,
        )
    }
}
