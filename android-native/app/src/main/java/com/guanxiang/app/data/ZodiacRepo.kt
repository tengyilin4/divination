package com.guanxiang.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken

data class ZodiacSign(
    val name: String,
    val icon: String,
    val date: String,
    val element: String,
    val traits: Map<String, Int>,
)

data class ZodiacDetail(
    val personality: String,
    val fortune: String,
    val love: String,
    val career: String,
)

data class FortuneScores(val love: Int, val career: Int, val wealth: Int, val health: Int)

data class FortuneItem(
    val sign: String,
    val period: String,
    val period_label: String,
    val range: String,
    val overall: Int,
    val summary: String,
    val lucky_color: String,
    val lucky_number: Int,
    val scores: FortuneScores,
)

/** 12 星座元数据 + 性格文案，全部离线内置 */
object ZodiacRepo {

    private var signs: List<ZodiacSign> = emptyList()
    private var detail: Map<String, ZodiacDetail> = emptyMap()

    /** 按出生月日判断星座：(起始月, 起始日, 星座名) */
    private val boundaries = listOf(
        Triple(1, 20, "水瓶座"),
        Triple(2, 19, "双鱼座"),
        Triple(3, 21, "白羊座"),
        Triple(4, 20, "金牛座"),
        Triple(5, 21, "双子座"),
        Triple(6, 22, "巨蟹座"),
        Triple(7, 23, "狮子座"),
        Triple(8, 23, "处女座"),
        Triple(9, 23, "天秤座"),
        Triple(10, 24, "天蝎座"),
        Triple(11, 23, "射手座"),
        Triple(12, 22, "摩羯座"),
    )

    fun load(ctx: Context) {
        if (signs.isNotEmpty()) return
        val raw = ctx.assets.open("zodiac.json").bufferedReader().use { it.readText() }
        val root = Gson().fromJson(raw, JsonObject::class.java)

        val signType = object : TypeToken<List<ZodiacSign>>() {}.type
        signs = Gson().fromJson(root.getAsJsonArray("signs"), signType)

        val detailType = object : TypeToken<Map<String, ZodiacDetail>>() {}.type
        detail = Gson().fromJson(root.getAsJsonObject("detail"), detailType)
    }

    fun all(): List<ZodiacSign> = signs

    fun byName(name: String): ZodiacSign? = signs.firstOrNull { it.name == name }

    fun detailOf(name: String): ZodiacDetail? = detail[name]

    /** 从 yyyy-MM-dd 推算星座 */
    fun fromBirthDate(birth: String): ZodiacSign? {
        val parts = birth.split("-")
        if (parts.size < 3) return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].take(2).toIntOrNull() ?: return null
        var name = "摩羯座"
        for ((m, d, n) in boundaries) {
            if (month > m || (month == m && day >= d)) name = n else break
        }
        return byName(name)
    }
}
