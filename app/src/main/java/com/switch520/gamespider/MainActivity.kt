package com.switch520.gamespider

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.switch520.gamespider.ui.DetailScreen
import com.switch520.gamespider.ui.GameViewModel
import com.switch520.gamespider.ui.ListScreen
import com.switch520.gamespider.ui.theme.Switch520Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#191616")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#232425"))
        )
        super.onCreate(savedInstanceState)

        setContent {
            Switch520Theme {
                val vm: GameViewModel = viewModel()
                val detailState = vm.detailState

                if (detailState.summary != null) {
                    BackHandler { vm.closeDetail() }
                    DetailScreen(
                        state = detailState,
                        qrBitmaps = vm.qrBitmaps,
                        optionKey = vm::optionKey,
                        onBack = vm::closeDetail,
                        onRetry = vm::retryDetail,
                        onSaveQr = { option, title ->
                            vm.saveQrToGallery(this@MainActivity, option, title)
                        }
                    )
                } else {
                    ListScreen(
                        state = vm.listState,
                        onQueryInputChange = vm::onQueryInputChange,
                        onSubmitSearch = { vm.submitSearch() },
                        onClearSearch = vm::clearSearch,
                        onSelectSort = vm::selectSortOrder,
                        onRefresh = vm::refresh,
                        onLoadMore = vm::loadNextPage,
                        onGameClick = vm::openGame
                    )
                }
            }
        }
    }
}
