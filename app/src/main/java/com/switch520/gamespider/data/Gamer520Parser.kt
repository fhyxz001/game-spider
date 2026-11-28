package com.switch520.gamespider.data

import com.switch520.gamespider.model.DownloadKind
import com.switch520.gamespider.model.DownloadOption
import com.switch520.gamespider.model.GameDetail
import com.switch520.gamespider.model.GameListPage
import com.switch520.gamespider.model.GameSummary
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object Gamer520Parser {

    private const val BASE_URL = "https://www.gamer520.com"
    private val UNZIP_REGEX = Regex("""解压密码\s*[:：]\s*([^\s|]+)""" )

    fun parseListPage(html: String, requestedPage: Int): GameListPage {
        val doc = Jsoup.parse(html, BASE_URL)
        val articles = doc.select("article.post")
        val items = articles.mapNotNull { parseArticleCard(it) }

        val pagination = doc.selectFirst("ul.page-numbers")
        val currentPage = pagination?.selectFirst(".page-numbers.current")
            ?.text()?.trim()?.toIntOrNull() ?: requestedPage

        val maxPage = pagination?.select("a.page-numbers, span.page-numbers")
            ?.mapNotNull { it.text().trim().toIntOrNull() }
            ?.maxOrNull() ?: currentPage

        val hasNext = pagination?.selectFirst("a.next.page-numbers") != null || currentPage < maxPage

        return GameListPage(
            items = items,
            currentPage = currentPage,
            totalPages = maxOf(currentPage, maxPage),
            hasNextPage = hasNext
        )
    }

    private fun parseArticleCard(article: Element): GameSummary? {
        val titleLink = article.selectFirst("h2.entry-title a") ?: return null
        val url = normalizeUrl(titleLink.attr("href"))
        val title = titleLink.text().trim()
        if (url.isBlank() || title.isBlank()) return null

        val rawId = article.id().removePrefix("post-").trim()
        val id = rawId.ifBlank {
            url.substringAfterLast('/').substringBefore('.').ifBlank { url.hashCode().toString() }
        }

        val img = article.selectFirst(".entry-media img")
        val coverUrl = extractImageUrl(img)

        val categories = article.select(".entry-meta .meta-category a")
            .map { it.text().trim() }
            .filter { it.isNotBlank() && it != "Switch游戏下载" }
            .distinct()

        val timeText = article.selectFirst(".entry-footer .meta-date time")
            ?.text()?.trim().orEmpty()

        return GameSummary(
            id = id,
            title = title,
            url = url,
            coverUrl = coverUrl,
            categories = categories,
            timeText = timeText
        )
    }

    fun parseDetailPage(html: String, pageUrl: String): GameDetail {
        val doc = Jsoup.parse(html, BASE_URL)

        val title = doc.selectFirst("h1.entry-title")?.text()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: doc.title().substringBefore("-Switch520").trim()

        val categories = doc.select(".entry-header .meta-category a")
            .map { it.text().trim() }
            .filter { it.isNotBlank() && it != "Switch游戏下载" }
            .distinct()

        val publishedDate = doc.selectFirst("article time[datetime]")?.text()?.trim()
            ?.takeIf { it.isNotBlank() }

        val updatedDate = doc.select(".widget-pay .list-paybody li")
            .firstOrNull { it.text().contains("最近更新") }
            ?.select("span")?.lastOrNull()?.text()?.trim()

        val contentEl = doc.selectFirst(".entry-content")?.clone()
        val bdpContainer = contentEl?.selectFirst(".bdp-container")

        var unzipPassword: String? = null
        val downloads = mutableListOf<DownloadOption>()

        if (bdpContainer != null) {
            val headerText = bdpContainer.selectFirst(".bdp-header")?.text().orEmpty()
            unzipPassword = UNZIP_REGEX.find(headerText)?.groupValues?.getOrNull(1)?.trim()

            bdpContainer.select(".bdp-card").forEach { card ->
                parseBdpCard(card)?.let { downloads.add(it) }
            }
            bdpContainer.remove()
        }

        if (downloads.isEmpty()) {
            parseWidgetPay(doc)?.let { downloads.add(it) }
        }

        val screenshots = contentEl?.select("img")
            ?.map { extractImageUrl(it) }
            ?.filter { it.isNotBlank() && !it.startsWith("data:") }
            ?.distinct()
            .orEmpty()

        val paragraphs = contentEl?.select("p")
            ?.mapNotNull { p ->
                val text = p.wholeText()
                    .replace("\u00A0", " ")
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
                text.takeIf { it.isNotBlank() && it != "下载在底部" }
            }
            .orEmpty()

        return GameDetail(
            title = title,
            url = normalizeUrl(pageUrl),
            categories = categories,
            publishedDate = publishedDate,
            updatedDate = updatedDate,
            screenshots = screenshots,
            descriptionParagraphs = paragraphs,
            unzipPassword = unzipPassword,
            downloads = downloads
        )
    }

    private fun parseBdpCard(card: Element): DownloadOption? {
        val providerTitle = card.selectFirst(".bdp-card-title")?.text()?.trim().orEmpty()
        if (providerTitle.isBlank()) return null

        val qrImg = card.selectFirst(".bdp-qrcode-box img")
        val qrImageUrl = qrImg?.let { extractImageUrl(it) }?.takeIf { it.isNotBlank() }

        val directLink = card.selectFirst("a[href]")?.attr("href")?.trim()?.takeIf { it.isNotBlank() }
        val decodedQrTarget = qrImageUrl?.let { extractDataParamFromQrUrl(it) }
        val targetUrl = directLink ?: decodedQrTarget

        val pwdBox = card.selectFirst(".bdp-pwd-box")
        val pwdStrong = pwdBox?.selectFirst("strong")?.text()?.trim()?.takeIf { it.isNotBlank() }
        val pwdText = pwdBox?.text()?.trim()?.takeIf { it.isNotBlank() }

        val extractCode = pwdStrong ?: extractPasswordFromText(pwdText)
        val note = if (pwdStrong == null && extractCode == null) pwdText else null

        val kind = detectKind(providerTitle, card.classNames())

        return DownloadOption(
            providerTitle = providerTitle,
            kind = kind,
            qrImageUrl = qrImageUrl,
            targetUrl = targetUrl,
            extractCode = extractCode,
            note = note
        )
    }

    private fun parseWidgetPay(doc: Document): DownloadOption? {
        val widget = doc.selectFirst(".widget-pay") ?: return null
        val goLink = widget.selectFirst("a.go-downblank[href]")?.attr("href")?.trim()
            ?.takeIf { it.isNotBlank() } ?: return null
        val pwdEl = widget.selectFirst(".copypaw")
        val password = pwdEl?.attr("data-clipboard-text")?.trim()?.takeIf { it.isNotBlank() }
            ?: pwdEl?.text()?.trim()?.takeIf { it.isNotBlank() }

        return DownloadOption(
            providerTitle = "网盘高速下载",
            kind = DownloadKind.DIRECT,
            qrImageUrl = null,
            targetUrl = normalizeUrl(goLink),
            extractCode = password,
            note = "点击下载或扫码访问资源页"
        )
    }

    private fun detectKind(title: String, classes: Set<String>): DownloadKind {
        return when {
            "bdp-baidu" in classes || title.contains("百度") -> DownloadKind.BAIDU
            "bdp-quark" in classes || title.contains("夸克") -> DownloadKind.QUARK
            "bdp-xunlei" in classes || title.contains("迅雷") -> DownloadKind.XUNLEI
            title.contains("直链") || title.contains("下载") -> DownloadKind.DIRECT
            else -> DownloadKind.OTHER
        }
    }

    private fun extractImageUrl(img: Element?): String {
        if (img == null) return ""
        val dataSrc = img.attr("data-src").trim()
        if (dataSrc.isNotBlank() && !dataSrc.startsWith("data:")) return normalizeUrl(dataSrc)
        val src = img.attr("src").trim()
        if (src.isNotBlank() && !src.startsWith("data:")) return normalizeUrl(src)
        return ""
    }

    private fun normalizeUrl(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.isBlank() -> ""
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "$BASE_URL$trimmed"
            else -> "$BASE_URL/$trimmed"
        }
    }

    internal fun extractDataParamFromQrUrl(qrUrl: String): String? {
        return try {
            val query = URI(qrUrl).rawQuery ?: return null
            query.split('&')
                .mapNotNull { part ->
                    val idx = part.indexOf('=')
                    if (idx <= 0) null
                    else part.substring(0, idx) to part.substring(idx + 1)
                }
                .firstOrNull { it.first == "data" }
                ?.second
                ?.let { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractPasswordFromText(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val match = Regex("""(?:提取码|密码)\s*[:：]\s*([A-Za-z0-9]+)""").find(text)
        return match?.groupValues?.getOrNull(1)
    }
}
