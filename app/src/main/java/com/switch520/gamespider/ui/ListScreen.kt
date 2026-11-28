package com.switch520.gamespider.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.switch520.gamespider.R
import com.switch520.gamespider.model.GameSummary
import com.switch520.gamespider.model.SortOrder
import com.switch520.gamespider.ui.theme.RiproColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    state: ListUiState,
    onQueryInputChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectSort: (SortOrder) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onGameClick: (GameSummary) -> Unit
) {
    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 4
        }
    }

    LaunchedEffect(shouldLoadMore, state.hasNextPage, state.isLoadingMore, state.isLoading) {
        if (shouldLoadMore && state.hasNextPage && !state.isLoadingMore && !state.isLoading) {
            onLoadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RiproColors.Background)
    ) {
        // Brand Header matching gamer520.com ripro-dark navbar
        Surface(
            color = RiproColors.Header,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.brand_logo),
                            contentDescription = "Switch520",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = RiproColors.BrandRed.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, RiproColors.BrandRed.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Switch专区",
                                color = Color(0xFFFF6B6E),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.totalPages > 1 || state.items.isNotEmpty()) {
                            Text(
                                text = "第 ${state.currentPage}/${state.totalPages} 页",
                                color = RiproColors.TextSecondary,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "刷新",
                                tint = RiproColors.AccentAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Minimal inline search bar scoped strictly to gameswitch (cat=2)
                Surface(
                    color = RiproColors.Background,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RiproColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = RiproColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (state.queryInput.isEmpty()) {
                                Text(
                                    text = "搜索 Switch 游戏资源...",
                                    color = RiproColors.TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                            BasicTextField(
                                value = state.queryInput,
                                onValueChange = onQueryInputChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = RiproColors.TextPrimary,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = SolidColor(RiproColors.AccentAmber),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        onSubmitSearch()
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (state.queryInput.isNotEmpty() || state.activeQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onClearSearch()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "清除搜索",
                                    tint = RiproColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            color = RiproColors.AccentAmber,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.clickable {
                                focusManager.clearFocus()
                                onSubmitSearch()
                            }
                        ) {
                            Text(
                                text = "搜索",
                                color = Color(0xFF141414),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Website sort bar matching .filter--content
        Surface(color = RiproColors.CardSurface) {
            Column {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SortOrder.entries) { order ->
                        val selected = state.sortOrder == order
                        Surface(
                            color = if (selected) RiproColors.AccentAmber.copy(alpha = 0.16f) else RiproColors.Background,
                            border = BorderStroke(
                                1.dp,
                                if (selected) RiproColors.AccentAmber else RiproColors.Border
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { onSelectSort(order) }
                        ) {
                            Text(
                                text = order.label,
                                color = if (selected) RiproColors.AccentAmber else RiproColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                if (state.activeQuery.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "当前搜索：\"${state.activeQuery}\"",
                            color = RiproColors.BdpGold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "返回全部",
                            color = RiproColors.AccentAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable { onClearSearch() }
                        )
                    }
                }
                HorizontalDivider(color = RiproColors.Border, thickness = 1.dp)
            }
        }

        // Game Grid / List
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.isLoading && state.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = RiproColors.AccentAmber)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "正在加载 Switch 游戏列表...",
                                color = RiproColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                state.error != null && state.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.error,
                                color = RiproColors.TextPrimary,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onRefresh() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RiproColors.AccentAmber,
                                    contentColor = Color(0xFF141414)
                                )
                            ) {
                                Text("重试")
                            }
                        }
                    }
                }

                state.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.VideogameAsset,
                                contentDescription = null,
                                tint = RiproColors.TextSecondary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "未找到相关 Switch 游戏资源",
                                color = RiproColors.TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 300.dp),
                        state = gridState,
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.items, key = { it.url }) { game ->
                            GameGridCard(
                                game = game,
                                onClick = { onGameClick(game) }
                            )
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            PaginationFooter(
                                isLoadingMore = state.isLoadingMore,
                                hasNextPage = state.hasNextPage,
                                error = state.error,
                                onRetry = onLoadMore
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameGridCard(
    game: GameSummary,
    onClick: () -> Unit
) {
    Surface(
        color = RiproColors.CardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, RiproColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF111213))
            ) {
                AsyncImage(
                    model = game.coverUrl,
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(modifier = Modifier.padding(12.dp)) {
                if (game.categories.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        game.categories.take(3).forEach { cat ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(RiproColors.Background, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(RiproColors.AccentOrange)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = cat,
                                    color = RiproColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                Text(
                    text = game.title,
                    color = RiproColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 21.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (game.timeText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = RiproColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = game.timeText,
                            color = RiproColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaginationFooter(
    isLoadingMore: Boolean,
    hasNextPage: Boolean,
    error: String?,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoadingMore -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = RiproColors.AccentAmber,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("加载更多...", color = RiproColors.TextSecondary, fontSize = 13.sp)
                }
            }

            error != null -> {
                Text(
                    text = "$error · 点击重试",
                    color = RiproColors.AccentOrange,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onRetry)
                )
            }

            !hasNextPage -> {
                Text("— 已加载全部结果 —", color = RiproColors.TextSecondary, fontSize = 12.sp)
            }
        }
    }
}
