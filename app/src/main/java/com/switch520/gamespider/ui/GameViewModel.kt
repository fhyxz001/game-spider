package com.switch520.gamespider.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.switch520.gamespider.data.Gamer520Repository
import com.switch520.gamespider.model.DownloadOption
import com.switch520.gamespider.model.GameDetail
import com.switch520.gamespider.model.GameSummary
import com.switch520.gamespider.model.SortOrder
import com.switch520.gamespider.util.QrCodeHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class ListUiState(
    val items: List<GameSummary> = emptyList(),
    val queryInput: String = "",
    val activeQuery: String = "",
    val sortOrder: SortOrder = SortOrder.DATE,
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null
)

data class DetailUiState(
    val summary: GameSummary? = null,
    val detail: GameDetail? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class GameViewModel(
    private val repository: Gamer520Repository = Gamer520Repository()
) : ViewModel() {

    var listState by mutableStateOf(ListUiState())
        private set

    var detailState by mutableStateOf(DetailUiState())
        private set

    val qrBitmaps = mutableStateMapOf<String, Bitmap>()

    private var listJob: Job? = null
    private var detailJob: Job? = null

    init {
        loadFirstPage()
    }

    fun onQueryInputChange(value: String) {
        listState = listState.copy(queryInput = value)
    }

    fun submitSearch(query: String = listState.queryInput) {
        val trimmed = query.trim()
        listState = listState.copy(queryInput = trimmed, activeQuery = trimmed)
        loadFirstPage()
    }

    fun clearSearch() {
        if (listState.queryInput.isEmpty() && listState.activeQuery.isEmpty()) return
        listState = listState.copy(queryInput = "", activeQuery = "")
        loadFirstPage()
    }

    fun selectSortOrder(order: SortOrder) {
        if (listState.sortOrder == order && order != SortOrder.RAND) return
        listState = listState.copy(sortOrder = order)
        loadFirstPage()
    }

    fun refresh() {
        loadFirstPage(isRefresh = true)
    }

    fun loadFirstPage(isRefresh: Boolean = false) {
        listJob?.cancel()
        listJob = viewModelScope.launch {
            listState = if (isRefresh) {
                listState.copy(isRefreshing = true, error = null)
            } else {
                listState.copy(isLoading = true, isRefreshing = false, error = null, items = emptyList())
            }
            try {
                val result = repository.fetchGames(
                    page = 1,
                    order = listState.sortOrder,
                    query = listState.activeQuery
                )
                listState = listState.copy(
                    items = result.items,
                    currentPage = result.currentPage,
                    totalPages = result.totalPages,
                    hasNextPage = result.hasNextPage,
                    isLoading = false,
                    isRefreshing = false,
                    error = null
                )
            } catch (e: Exception) {
                listState = listState.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = e.message ?: "加载列表失败，请检查网络"
                )
            }
        }
    }

    fun loadNextPage() {
        val current = listState
        if (current.isLoading || current.isRefreshing || current.isLoadingMore || !current.hasNextPage) {
            return
        }
        val nextPage = current.currentPage + 1
        listJob = viewModelScope.launch {
            listState = listState.copy(isLoadingMore = true, error = null)
            try {
                val result = repository.fetchGames(
                    page = nextPage,
                    order = listState.sortOrder,
                    query = listState.activeQuery
                )
                val merged = (listState.items + result.items).distinctBy { it.url }
                listState = listState.copy(
                    items = merged,
                    currentPage = result.currentPage,
                    totalPages = maxOf(listState.totalPages, result.totalPages),
                    hasNextPage = result.hasNextPage,
                    isLoadingMore = false,
                    error = null
                )
            } catch (e: Exception) {
                listState = listState.copy(
                    isLoadingMore = false,
                    error = e.message ?: "加载下一页失败"
                )
            }
        }
    }

    fun openGame(summary: GameSummary) {
        detailJob?.cancel()
        qrBitmaps.clear()
        detailState = DetailUiState(summary = summary, detail = null, isLoading = true, error = null)
        detailJob = viewModelScope.launch {
            try {
                val detail = repository.fetchGameDetail(summary.url)
                detailState = detailState.copy(detail = detail, isLoading = false, error = null)
                prepareQrBitmaps(detail.downloads)
            } catch (e: Exception) {
                detailState = detailState.copy(
                    isLoading = false,
                    error = e.message ?: "加载游戏详情失败"
                )
            }
        }
    }

    fun retryDetail() {
        detailState.summary?.let { openGame(it) }
    }

    fun closeDetail() {
        detailJob?.cancel()
        qrBitmaps.clear()
        detailState = DetailUiState()
    }

    private fun prepareQrBitmaps(downloads: List<DownloadOption>) {
        downloads.forEach { option ->
            val key = optionKey(option)
            if (qrBitmaps.containsKey(key)) return@forEach
            viewModelScope.launch {
                val bitmap = QrCodeHelper.loadOrGenerateQrBitmap(
                    client = repository.client,
                    targetUrl = option.targetUrl,
                    qrImageUrl = option.qrImageUrl
                )
                if (bitmap != null) {
                    qrBitmaps[key] = bitmap
                }
            }
        }
    }

    suspend fun saveQrToGallery(
        context: Context,
        option: DownloadOption,
        gameTitle: String
    ): Result<String> {
        val key = optionKey(option)
        val rawQr = qrBitmaps[key] ?: QrCodeHelper.loadOrGenerateQrBitmap(
            client = repository.client,
            targetUrl = option.targetUrl,
            qrImageUrl = option.qrImageUrl
        ) ?: return Result.failure(IllegalStateException("二维码尚未就绪，请稍候重试"))

        qrBitmaps[key] = rawQr
        val cardBitmap = QrCodeHelper.buildShareableCardBitmap(
            qrBitmap = rawQr,
            providerTitle = option.providerTitle,
            extractCode = option.extractCode
        )
        val cleanTitle = gameTitle.substringBefore('|').trim()
        return QrCodeHelper.saveBitmapToGallery(
            context = context,
            bitmap = cardBitmap,
            fileNamePrefix = "${cleanTitle}_${option.providerTitle}"
        ).map { "已保存 ${option.providerTitle} 二维码到相册" }
    }

    fun optionKey(option: DownloadOption): String {
        return "${option.providerTitle}|${option.targetUrl.orEmpty()}|${option.qrImageUrl.orEmpty()}"
    }
}
