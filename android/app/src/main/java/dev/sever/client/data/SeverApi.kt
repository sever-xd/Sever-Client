package dev.sever.client.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

internal data class SeverStyle(
    val color: String, val accent: String, val effect: String,
    val speed: Float, val intensity: Float, val frame: Boolean, val hidden: Boolean
) {
    init {
        val hex = Regex("#?[0-9a-fA-F]{6}")
        require(hex.matches(color) && hex.matches(accent))
        require(speed in .25f..2f && intensity in 0f..1f)
    }
}

internal class SeverSession(val id: String, val token: String)

internal object SeverApi {
    private const val worker = "https://sever-customization-api.sever-xd.workers.dev"
    private const val auth = "https://zgqsidqmikhwotqvceoe.supabase.co/auth/v1"
    // Supabase public client identifier. Permissions are enforced by RLS.
    private const val publishable = "sb_publishable_pvPD0O6i97LMvJVGI82DjQ_Om1QWuoE"
    private val effects = mapOf("Цвет" to "solid", "Градиент" to "gradient", "Неон" to "neon",
        "Огонь" to "fire", "Лёд" to "ice", "Хром" to "chrome", "Радуга" to "rainbow")

    private suspend fun call(url: String, method: String, payload: JSONObject? = null,
                             session: SeverSession? = null) = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.requestMethod = method
            if (url.startsWith(auth)) conn.setRequestProperty("apikey", publishable)
            if (session != null) conn.setRequestProperty("Authorization", "Bearer " + session.token)
            if (payload != null) {
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                conn.outputStream.use { it.write(payload.toString().toByteArray()) }
            }
            if (conn.responseCode == 404 && method == "GET") return@withContext null
            check(conn.responseCode in 200..299)
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally { conn.disconnect() }
    }

    suspend fun login(email: String, password: String, register: Boolean): SeverSession? {
        val path = if (register) "/signup" else "/token?grant_type=password"
        val response = requireNotNull(call(auth + path, "POST", JSONObject()
            .put("email", email.trim()).put("password", password)))
        if (register && !response.has("access_token")) return null
        val id = UUID.fromString(response.getJSONObject("user").getString("id"))
        return SeverSession(id.toString(), response.getString("access_token"))
    }

    suspend fun publish(session: SeverSession, style: SeverStyle) {
        val colors = org.json.JSONArray().put("#" + style.color.removePrefix("#"))
            .put("#" + style.accent.removePrefix("#"))
        val nick = JSONObject().put("colors", colors).put("effect", effects.getValue(style.effect))
            .put("speed", style.speed.toDouble()).put("intensity", style.intensity.toDouble())
        val payload = JSONObject().put("nicknameStyle", nick).put("hideBadge", style.hidden)
            .put("avatarFrame", if (style.frame) "orbit" else JSONObject.NULL)
        call(worker + "/v1/me/appearance", "PUT", payload, session)
    }

    suspend fun restore(session: SeverSession): SeverStyle? {
        val data = call(worker + "/v1/profiles/" + session.id, "GET")?.getJSONObject("appearance") ?: return null
        val nick = data.getJSONObject("nicknameStyle")
        val colors = nick.getJSONArray("colors")
        val rgb = Regex("#[a-fA-F0-9]{6}")
        val color = colors.getString(0).also { require(rgb.matches(it)) }
        val accent = colors.optString(1, color).also { require(rgb.matches(it)) }
        return SeverStyle(color, accent, effects.entries.first { it.value == nick.getString("effect") }.key,
            nick.getDouble("speed").toFloat().coerceIn(.25f, 2f),
            nick.getDouble("intensity").toFloat().coerceIn(0f, 1f),
            data.optString("avatarFrame") == "orbit", data.getBoolean("hideBadge"))
    }
}
