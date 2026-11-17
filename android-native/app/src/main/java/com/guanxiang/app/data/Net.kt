package com.guanxiang.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ApiException(message: String) : IOException(message)

/**
 * 与 Flask 后端通信的极简客户端。
 * 只用 JDK 自带的 HttpURLConnection，不引入 OkHttp / Retrofit，
 * 这样包体更小，也便于在答辩时讲清楚底层 HTTP 与 SSE 的处理。
 */
object Net {

    private const val PREFS = "guanxiang"

    /** 默认指向同一局域网内的后端；登录页可修改 */
    private const val DEFAULT_BASE = "http://192.168.1.99:5001"

    var baseUrl: String = DEFAULT_BASE
        private set

    var token: String? = null
        private set

    var username: String? = null
        private set

    private lateinit var ctx: Context
    private val gson = Gson()

    fun init(context: Context) {
        ctx = context.applicationContext
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        baseUrl = sp.getString("baseUrl", DEFAULT_BASE) ?: DEFAULT_BASE
        token = sp.getString("token", null)
        username = sp.getString("username", null)
    }

    fun setBaseUrl(url: String) {
        baseUrl = url.trim().trimEnd('/').ifBlank { DEFAULT_BASE }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("baseUrl", baseUrl).apply()
    }

    fun saveSession(newToken: String?, name: String?) {
        token = newToken
        username = name
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("token", newToken).putString("username", name).apply()
    }

    fun logout() = saveSession(null, null)

    fun isLoggedIn(): Boolean = !token.isNullOrBlank()

    private fun open(path: String): HttpURLConnection {
        val conn = URL(baseUrl + path).openConnection() as HttpURLConnection
        conn.connectTimeout = 12_000
        conn.readTimeout = 180_000
        conn.setRequestProperty("Accept", "application/json")
        token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
        return conn
    }

    private fun readError(code: Int, text: String): String {
        val msg = runCatching {
            JsonParser.parseString(text).asJsonObject.get("error")?.asString
        }.getOrNull()
        return msg ?: "请求失败（HTTP $code）"
    }

    /** 把底层网络异常翻译成用户看得懂的话 */
    fun friendly(e: Throwable): String {
        val raw = e.message ?: ""
        return when {
            e is ApiException -> raw
            raw.contains("failed to connect", true) ||
                raw.contains("Connection refused", true) ||
                raw.contains("ECONNREFUSED", true) -> "无法连接服务器，请确认后端已启动、地址填写正确"

            raw.contains("timeout", true) || raw.contains("timed out", true) ->
                "连接超时，请检查手机与电脑是否在同一网络"

            raw.contains("Unable to resolve host", true) ->
                "域名解析失败，请检查服务器地址"

            raw.contains("Cleartext", true) ->
                "该地址不允许明文 HTTP 访问"

            else -> "网络异常：${raw.take(60)}"
        }
    }

    /** 探测后端是否可用，用于登录页的「测试连接」 */
    suspend fun health(base: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(base.trim().trimEnd('/') + "/api/health").openConnection() as HttpURLConnection
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.requestMethod = "GET"
            val ok = conn.responseCode == 200
            conn.disconnect()
            ok
        }.getOrDefault(false)
    }


    suspend fun get(path: String): JsonObject = withContext(Dispatchers.IO) {
        val conn = open(path)
        conn.requestMethod = "GET"
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() } ?: "{}"
        if (code !in 200..299) throw ApiException(readError(code, text))
        JsonParser.parseString(text).asJsonObject
    }

    suspend fun post(path: String, body: Map<String, Any?>): JsonObject =
        send("POST", path, body)

    suspend fun put(path: String, body: Map<String, Any?>): JsonObject =
        send("PUT", path, body)

    private suspend fun send(method: String, path: String, body: Map<String, Any?>): JsonObject =
        withContext(Dispatchers.IO) {
            val conn = open(path)
            conn.requestMethod = method
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.outputStream.use { it.write(gson.toJson(body).toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: "{}"
            if (code !in 200..299) throw ApiException(readError(code, text))
            JsonParser.parseString(text).asJsonObject
        }

    /**
     * 调用后端 SSE 接口，逐块吐出文本。
     * 后端把上游的 OpenAI 流式响应转成 `data: {"content": "..."}` 行。
     */
    fun sse(path: String, body: Map<String, Any?>): Flow<String> = flow {
        val conn = open(path)
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.setRequestProperty("Accept", "text/event-stream")
        conn.outputStream.use { it.write(gson.toJson(body).toByteArray(Charsets.UTF_8)) }

        val code = conn.responseCode
        if (code !in 200..299) {
            val text = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
            throw ApiException(readError(code, text))
        }

        conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val payload = line.substring(5).trim()
                if (payload == "[DONE]") break
                val obj = runCatching {
                    JsonParser.parseString(payload).asJsonObject
                }.getOrNull() ?: continue
                if (obj.has("error")) throw ApiException(obj.get("error").asString)
                if (obj.has("content")) emit(obj.get("content").asString)
            }
        }
    }.flowOn(Dispatchers.IO)
}
