package com.switch520.gamespider.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.switch520.gamespider.model.DownloadOption
import com.switch520.gamespider.ui.theme.RiproColors
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    state: DetailUiState,
    qrBitmaps: Map<String, Bitmap>,
    optionKey: (DownloadOption) -> String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSaveQr: suspend (DownloadOption, String) -> Result<String>
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var pendingSaveOption by remember { mutableStateOf<DownloadOption?>(null) }
    var zoomedOption by remember { mutableStateOf<DownloadOption?>(null) }
    var zoomedScreenshot by remember { mutableStateOf<String?>(null) }

    val gameTitle = state.detail?.title ?: state.summary?.title.orEmpty()

    fun triggerSave(option: DownloadOption) {
        scope.launch {
            val result = onSaveQr(option, gameTitle)
            val msg = result.getOrElse { it.message ?: "保存失败" }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val option = pendingSaveOption
        pendingSaveOption = null
        if (granted && option != null) {
            triggerSave(option)
        } else if (!granted) {
            Toast.makeText(context, "需要存储权限才能保存二维码到相册", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestSaveQr(option: DownloadOption) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            triggerSave(option)
            return
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            triggerSave(option)
        } else {
            pendingSaveOption = option
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    fun copyText(label: String, text: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, "已复制$label: $text", Toast.LENGTH_SHORT).show()
    }

    fun openExternalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(context, "无法打开链接", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RiproColors.Background)
    ) {
        Surface(color = RiproColors.Header, shadowElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = RiproColors.TextPrimary
                    )
                }
                Text(
                    text = gameTitle.ifBlank { "游戏详情" },
                    color = RiproColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                state.summary?.url?.let { pageUrl ->
                    IconButton(onClick = { openExternalUrl(pageUrl) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "在浏览器打开",
                            tint = RiproColors.AccentAmber
                        )
                    }
                }
            }
        }

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = RiproColors.AccentAmber)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("正在解析游戏详情与网盘资源...", color = RiproColors.TextSecondary, fontSize = 13.sp)
                    }
                }
            }

            state.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error, color = RiproColors.TextPrimary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRetry,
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

            state.detail != null -> {
                val detail = state.detail
                val gallery = detail.screenshots.ifEmpty {
                    listOfNotNull(state.summary?.coverUrl?.takeIf { it.isNotBlank() })
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                ) {
                    if (gallery.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(gallery) { imgUrl ->
                                Box(
                                    modifier = Modifier
                                        .width(if (gallery.size == 1) 340.dp else 290.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RiproColors.CardSurface)
                                        .clickable { zoomedScreenshot = imgUrl }
                                ) {
                                    AsyncImage(
                                        model = imgUrl,
                                        contentDescription = detail.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    // Title + Metadata Card
                    Surface(
                        color = RiproColors.CardSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RiproColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = detail.title,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 25.sp
                            )

                            val metaItems = buildList {
                                detail.publishedDate?.let { add("发布: $it") }
                                detail.updatedDate?.let { add("更新: $it") }
                            }
                            if (metaItems.isNotEmpty() || detail.categories.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    detail.categories.take(3).forEach { cat ->
                                        Text(
                                            text = cat,
                                            color = RiproColors.AccentAmber,
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .background(
                                                    RiproColors.AccentAmber.copy(alpha = 0.12f),
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    metaItems.forEach { meta ->
                                        Text(
                                            text = meta,
                                            color = RiproColors.TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            if (detail.descriptionParagraphs.isNotEmpty()) {
                                HorizontalDivider(
                                    color = RiproColors.Border,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                                detail.descriptionParagraphs.forEachIndexed { index, para ->
                                    if (index > 0) Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = para,
                                        color = RiproColors.TextPrimary.copy(alpha = 0.9f),
                                        fontSize = 14.sp,
                                        lineHeight = 21.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Black-Gold Download Section matching .bdp-container
                    Surface(
                        color = RiproColors.BdpContainerBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RiproColors.BdpBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(RiproColors.BdpHeaderStart, RiproColors.BdpHeaderEnd)
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "网盘资源下载",
                                        color = RiproColors.BdpGold,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!detail.unzipPassword.isNullOrBlank()) {
                                        Surface(
                                            color = RiproColors.BdpGold.copy(alpha = 0.1f),
                                            border = BorderStroke(1.dp, Color(0xFF54442B)),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.clickable {
                                                copyText("解压密码", detail.unzipPassword)
                                            }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = "解压密码: ${detail.unzipPassword}",
                                                    color = RiproColors.BdpGold,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "复制解压密码",
                                                    tint = RiproColors.BdpGold,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = RiproColors.BdpBorder, thickness = 1.dp)

                            if (detail.downloads.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "未在正文检测到网盘二维码或下载链接",
                                        color = RiproColors.TextSecondary,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = { openExternalUrl(detail.url) },
                                        border = BorderStroke(1.dp, RiproColors.BdpGoldMuted)
                                    ) {
                                        Text("打开原网页查看", color = RiproColors.BdpGold)
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    detail.downloads.forEach { option ->
                                        val qrBitmap = qrBitmaps[optionKey(option)]
                                        DownloadOptionCard(
                                            option = option,
                                            qrBitmap = qrBitmap,
                                            onZoomQr = { zoomedOption = option },
                                            onSaveQr = { requestSaveQr(option) },
                                            onCopyCode = { code -> copyText("提取码", code) },
                                            onCopyLink = { url -> copyText("网盘链接", url) },
                                            onOpenLink = { url -> openExternalUrl(url) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Fullscreen QR preview dialog
    zoomedOption?.let { option ->
        val qrBitmap = qrBitmaps[optionKey(option)]
        Dialog(onDismissRequest = { zoomedOption = null }) {
            Surface(
                color = RiproColors.BdpCardBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RiproColors.BdpGoldMuted)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = option.providerTitle,
                        color = RiproColors.BdpGold,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(240.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = option.providerTitle,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (!option.qrImageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = option.qrImageUrl,
                                    contentDescription = option.providerTitle,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CircularProgressIndicator(color = RiproColors.BdpGold)
                            }
                        }
                    }
                    if (!option.extractCode.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "提取码: ${option.extractCode}",
                            color = RiproColors.BdpGold,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { zoomedOption = null },
                            border = BorderStroke(1.dp, RiproColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("关闭", color = RiproColors.TextPrimary)
                        }
                        Button(
                            onClick = { requestSaveQr(option) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RiproColors.BdpGold,
                                contentColor = Color(0xFF141414)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("保存相册", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Fullscreen Screenshot dialog
    zoomedScreenshot?.let { imgUrl ->
        Dialog(onDismissRequest = { zoomedScreenshot = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .clickable { zoomedScreenshot = null }
            ) {
                AsyncImage(
                    model = imgUrl,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DownloadOptionCard(
    option: DownloadOption,
    qrBitmap: Bitmap?,
    onZoomQr: () -> Unit,
    onSaveQr: () -> Unit,
    onCopyCode: (String) -> Unit,
    onCopyLink: (String) -> Unit,
    onOpenLink: (String) -> Unit
) {
    Surface(
        color = RiproColors.BdpCardBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF262016)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(RiproColors.BdpGoldMuted)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = option.providerTitle,
                    color = Color(0xFFDFD5C6),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // White QR Box matching .bdp-qrcode-box
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(2.dp, RiproColors.BdpGoldMuted.copy(alpha = 0.7f)),
                modifier = Modifier
                    .size(152.dp)
                    .clickable(onClick = onZoomQr)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = option.providerTitle,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (!option.qrImageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = option.qrImageUrl,
                            contentDescription = option.providerTitle,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(
                            color = RiproColors.BdpGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .padding(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "放大二维码",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!option.extractCode.isNullOrBlank()) {
                Surface(
                    color = RiproColors.BdpPwdBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, RiproColors.BdpPwdBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopyCode(option.extractCode) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "提取码: ${option.extractCode}",
                            color = RiproColors.BdpGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "复制提取码",
                            tint = RiproColors.BdpGoldMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else if (!option.note.isNullOrBlank()) {
                Surface(
                    color = RiproColors.BdpPwdBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, RiproColors.BdpPwdBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = option.note,
                        color = Color(0xFF9F9380),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary action: Save QR to Album
            Button(
                onClick = onSaveQr,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RiproColors.BdpGold,
                    contentColor = Color(0xFF141414)
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("保存二维码到相册", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            if (!option.targetUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyLink(option.targetUrl) },
                        border = BorderStroke(1.dp, RiproColors.BdpPwdBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = RiproColors.BdpGoldMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("复制链接", color = RiproColors.BdpGoldMuted, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = { onOpenLink(option.targetUrl) },
                        border = BorderStroke(1.dp, RiproColors.BdpPwdBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = RiproColors.BdpGoldMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("打开网盘", color = RiproColors.BdpGoldMuted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
