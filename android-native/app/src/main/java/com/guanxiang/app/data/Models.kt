package com.guanxiang.app.data

/** 八字排盘返回结构，字段名与后端 JSON 保持一致，Gson 可直接反序列化 */
data class BaziResult(
    val input: BaziInput,
    val solar_time: SolarTime,
    val pillars: List<Pillar>,
    val day_master: DayMaster,
    val zodiac: String,
    val five_elements: Map<String, ElementScore>,
    val strongest: String,
    val weakest: String,
    val ten_gods: Map<String, Int>,
    val shensha: List<Shensha>,
    val luck: Luck,
)

data class BaziInput(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val longitude: Double,
    val gender: String,
    val location: String,
)

data class SolarTime(
    val local: String,
    val true_solar: String,
    val longitude_correction_min: Double,
    val equation_of_time_min: Double,
)

data class Pillar(
    val label: String,
    val stem: String,
    val branch: String,
    val element: String,
    val yin_yang: String,
    val ten_god: String,
    val hidden: List<HiddenStem>,
    val nayin: String,
)

data class HiddenStem(
    val stem: String,
    val element: String,
    val weight: Double,
    val ten_god: String,
)

data class DayMaster(val stem: String, val element: String, val yin_yang: String)

data class ElementScore(val score: Double, val percent: Double)

data class Shensha(val name: String, val pillar: String, val branch: String)

data class Luck(
    val direction: String,
    val start_age: StartAge,
    val start_year: Int,
    val cycles: List<LuckCycle>,
)

data class StartAge(val years: Int, val months: Int, val days: Int)

data class LuckCycle(
    val index: Int,
    val pillar: String,
    val stem: String,
    val branch: String,
    val ten_god: String,
    val start_age: Int,
    val start_year: Int,
)

/** 解梦词条 */
data class DreamItem(
    val id: String,
    val title: String,
    val category: String,
    val keywords: List<String>,
    val traditional: String,
    val psychology: String,
)

/** 历史记录 */
data class ReadingItem(
    val id: Int,
    val type: String,
    val input_data: String,
    val result: String,
    val created_at: String,
    val is_favorite: Int = 0,
)

/** 塔罗牌 */
data class TarotCard(
    val id: Int,
    val name: String,
    val en: String,
    val arcana: String,
    val suit: String,
    val icon: String,
    val keywords: List<String>,
    val meaning: String,
    val upright: String,
    val reversed: String,
)

data class TarotSpread(
    val key: String,
    val name: String,
    val desc: String,
    val positions: List<String>,
)

/** 抽出来的一张牌：牌面 + 位置 + 正逆位 */
data class DrawnCard(
    val card: TarotCard,
    val position: String,
    val reversed: Boolean,
) {
    fun interpretation(): String = if (reversed) card.reversed else card.upright
}
