package com.guanxiang.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken

/** 从 assets/tarot.json 读取 78 张牌与牌阵定义（离线可用） */
object TarotRepo {

    private var cards: List<TarotCard> = emptyList()
    private var spreads: List<TarotSpread> = emptyList()

    fun load(ctx: Context) {
        if (cards.isNotEmpty()) return
        val raw = ctx.assets.open("tarot.json").bufferedReader().use { it.readText() }
        val root = Gson().fromJson(raw, JsonObject::class.java)

        val cardType = object : TypeToken<List<TarotCard>>() {}.type
        cards = Gson().fromJson(root.getAsJsonArray("cards"), cardType)

        val spreadObj = root.getAsJsonObject("spreads")
        spreads = spreadObj.entrySet().map { (key, value) ->
            val o = value.asJsonObject
            val posType = object : TypeToken<List<String>>() {}.type
            TarotSpread(
                key = key,
                name = o.get("name").asString,
                desc = o.get("desc").asString,
                positions = Gson().fromJson(o.getAsJsonArray("positions"), posType),
            )
        }
    }

    fun deck(): List<TarotCard> = cards

    fun allSpreads(): List<TarotSpread> = spreads

    fun spread(key: String): TarotSpread =
        spreads.firstOrNull { it.key == key } ?: spreads.first()

    /** 洗牌后按牌阵抽牌，不重复；正逆位独立随机 */
    fun draw(spread: TarotSpread, seed: Long = System.currentTimeMillis()): List<DrawnCard> {
        val rnd = java.util.Random(seed)
        val picked = cards.shuffled(rnd).take(spread.positions.size)
        return picked.mapIndexed { index, card ->
            DrawnCard(
                card = card,
                position = spread.positions[index],
                reversed = rnd.nextBoolean(),
            )
        }
    }
}
