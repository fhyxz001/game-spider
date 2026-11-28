package com.switch520.gamespider.data

import com.switch520.gamespider.model.GameDetail
import com.switch520.gamespider.model.GameListPage
import com.switch520.gamespider.model.SortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class Gamer520Repository(
    val client: OkHttpClient = defaultClient()
) {
    suspend fun fetchGames(
        page: Int,
        order: SortOrder,
        query: String
    ): GameListPage = withContext(Dispatchers.IO) {
        val url = buildListUrl(page = page, order = order, query = query)
        val html = executeGet(url)
        Gamer520Parser.parseListPage(html, requestedPage = page)
    }

    suspend fun fetchGameDetail(url: String): GameDetail = withContext(Dispatchers.IO) {
        val html = executeGet(url)
        Gamer520Parser.parseDetailPage(html, pageUrl = url)
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
            .header("Referer", GAMESWITCH_URL)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("请求失败 (HTTP ${response.code})")
            }
            return response.body?.string() ?: throw IOException("响应内容为空")
        }
    }

    companion object {
        const val GAMESWITCH_URL = "https://www.gamer520.com/gameswitch"
        private const val BASE_URL = "https://www.gamer520.com"
        private const val SWITCH_CATEGORY_ID = 2
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

        fun buildListUrl(page: Int, order: SortOrder, query: String): String {
            val trimmedQuery = query.trim()
            val safePage = page.coerceAtLeast(1)
            return if (trimmedQuery.isEmpty()) {
                val path = if (safePage == 1) "/gameswitch" else "/gameswitch/page/$safePage"
                "$BASE_URL$path?order=${order.queryValue}"
            } else {
                val encoded = URLEncoder.encode(trimmedQuery, StandardCharsets.UTF_8.name())
                val path = if (safePage == 1) "/" else "/page/$safePage"
                "$BASE_URL$path?s=$encoded&cat=$SWITCH_CATEGORY_ID&order=${order.queryValue}"
            }
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
