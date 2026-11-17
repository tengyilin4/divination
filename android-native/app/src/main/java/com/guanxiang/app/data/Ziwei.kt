package com.guanxiang.app.data

/** 紫微斗数排盘结果（字段与后端 /api/ziwei/calc 保持一致） */
data class ZiweiResult(
    val solarDate: String,
    val lunarDate: String,
    val chineseDate: String,
    val time: String,
    val timeRange: String,
    val sign: String,
    val zodiac: String,
    val soul: String,
    val body: String,
    val fiveElementsClass: String,
    val palaces: List<ZiweiPalace>,
)

data class ZiweiPalace(
    val index: Int,
    val name: String,
    val heavenlyStem: String,
    val earthlyBranch: String,
    val isBodyPalace: Boolean,
    val majorStars: List<ZiweiStar>,
    val minorStars: List<ZiweiStar>,
    val adjectiveStars: List<ZiweiStar>,
    val changsheng12: String,
)

data class ZiweiStar(
    val name: String,
    val brightness: String,
    val mutagen: String,
)
