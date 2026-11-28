package com.switch520.gamespider.model

enum class SortOrder(val queryValue: String, val label: String) {
    DATE("date", "发布日期"),
    MODIFIED("modified", "修改时间"),
    COMMENT_COUNT("comment_count", "评论数量"),
    RAND("rand", "随机"),
    HOT("hot", "热度")
}

data class GameSummary(
    val id: String,
    val title: String,
    val url: String,
    val coverUrl: String,
    val categories: List<String>,
    val timeText: String
)

data class GameListPage(
    val items: List<GameSummary>,
    val currentPage: Int,
    val totalPages: Int,
    val hasNextPage: Boolean
)

enum class DownloadKind {
    BAIDU,
    QUARK,
    XUNLEI,
    DIRECT,
    OTHER
}

data class DownloadOption(
    val providerTitle: String,
    val kind: DownloadKind,
    val qrImageUrl: String?,
    val targetUrl: String?,
    val extractCode: String?,
    val note: String?
)

data class GameDetail(
    val title: String,
    val url: String,
    val categories: List<String>,
    val publishedDate: String?,
    val updatedDate: String?,
    val screenshots: List<String>,
    val descriptionParagraphs: List<String>,
    val unzipPassword: String?,
    val downloads: List<DownloadOption>
)
