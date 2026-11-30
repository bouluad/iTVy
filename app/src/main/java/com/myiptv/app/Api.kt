package com.myiptv.app

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

enum class Kind { LIVE, MOVIE, SERIES }

data class Item(val id: String, val title: String, val image: String?, val url: String = "")

data class Category(
    @SerializedName("category_id") val id: String?,
    @SerializedName("category_name") val name: String?
)

data class LiveRow(
    @SerializedName("stream_id") val id: Int,
    val name: String?,
    @SerializedName("stream_icon") val icon: String?
)

data class VodRow(
    @SerializedName("stream_id") val id: Int,
    val name: String?,
    @SerializedName("stream_icon") val icon: String?,
    @SerializedName("container_extension") val ext: String?
)

data class SeriesRow(
    @SerializedName("series_id") val id: Int,
    val name: String?,
    val cover: String?
)

data class Episode(
    val id: String,
    val title: String?,
    @SerializedName("episode_num") val num: Int?,
    @SerializedName("container_extension") val ext: String?
)

class Session(ctx: Context) {
    private val p = ctx.getSharedPreferences("iptv", Context.MODE_PRIVATE)
    val url: String get() = p.getString("url", "") ?: ""
    val user: String get() = p.getString("user", "") ?: ""
    val pass: String get() = p.getString("pass", "") ?: ""

    fun save(url: String, user: String, pass: String) {
        p.edit().putString("url", url).putString("user", user).putString("pass", pass).apply()
    }

    fun clear() {
        p.edit().clear().apply()
    }

    fun client(): XtreamClient? =
        if (url.isNotBlank() && user.isNotBlank() && pass.isNotBlank()) XtreamClient(url, user, pass) else null
}

class XtreamClient(baseUrl: String, val user: String, val pass: String) {
    val base: String = baseUrl.trim().trimEnd('/').let { if (it.startsWith("http")) it else "http://$it" }
    private val u = Uri.encode(user)
    private val p = Uri.encode(pass)
    private val http = OkHttpClient()
    private val gson = Gson()

    private fun api(action: String?, extra: String = ""): String =
        "$base/player_api.php?username=$u&password=$p" + (if (action != null) "&action=$action" else "") + extra

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).header("User-Agent", "VLC/3.0.18 LibVLC/3.0.18").build()
        http.newCall(req).execute().use {
            if (!it.isSuccessful) error("Server error ${it.code}")
            it.body?.string() ?: ""
        }
    }

    private suspend inline fun <reified T> list(action: String, extra: String = ""): List<T> {
        val type = TypeToken.getParameterized(List::class.java, T::class.java).type
        return gson.fromJson<List<T>>(get(api(action, extra)), type) ?: emptyList()
    }

    suspend fun login(): Boolean {
        val o = JsonParser.parseString(get(api(null))).asJsonObject
        val auth = o.getAsJsonObject("user_info")?.get("auth")
        return auth != null && auth.asString == "1"
    }

    suspend fun categories(k: Kind): List<Category> = list(
        when (k) {
            Kind.LIVE -> "get_live_categories"
            Kind.MOVIE -> "get_vod_categories"
            Kind.SERIES -> "get_series_categories"
        }
    )

    suspend fun items(k: Kind, cat: String): List<Item> {
        val extra = if (cat.isEmpty()) "" else "&category_id=$cat"
        return when (k) {
            Kind.LIVE -> list<LiveRow>("get_live_streams", extra).map {
                Item(it.id.toString(), it.name ?: "", it.icon, "$base/live/$u/$p/${it.id}.m3u8")
            }
            Kind.MOVIE -> list<VodRow>("get_vod_streams", extra).map {
                Item(it.id.toString(), it.name ?: "", it.icon, "$base/movie/$u/$p/${it.id}.${it.ext ?: "mp4"}")
            }
            Kind.SERIES -> list<SeriesRow>("get_series", extra).map {
                Item(it.id.toString(), it.name ?: "", it.cover)
            }
        }
    }

    private val cache = mutableMapOf<Kind, List<Item>>()

    suspend fun all(k: Kind): List<Item> =
        cache[k] ?: withContext(Dispatchers.Default) { items(k, "") }.also { cache[k] = it }

    suspend fun seasons(seriesId: String): Map<String, List<Episode>> {
        val o = JsonParser.parseString(get(api("get_series_info", "&series_id=$seriesId"))).asJsonObject
        val e = o.get("episodes")
        if (e == null || !e.isJsonObject) return emptyMap()
        val type = TypeToken.getParameterized(List::class.java, Episode::class.java).type
        return e.asJsonObject.entrySet().associate {
            it.key to (gson.fromJson<List<Episode>>(it.value, type) ?: emptyList())
        }
    }

    fun episodeUrl(e: Episode): String = "$base/series/$u/$p/${e.id}.${e.ext ?: "mp4"}"
}
