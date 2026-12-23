package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.model.ActiveTransferTelemetry
import com.example.data.model.DownloadSettings
import com.example.data.model.DownloadStatus
import com.example.data.model.SocialPlatform
import com.example.data.network.PlatformDetector
import com.example.data.util.Formatters
import com.example.ui.components.PlatformBadge
import com.example.ui.components.QualityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatMiniCard
import com.example.ui.components.StudioCard
import com.example.ui.components.brandColor
import com.example.ui.components.icon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintEmerald

@Composable
fun HomeScreen(
    urlInput: String,
    isAnalyzing: Boolean,
    errorMessage: String?,
    clipboardUrl: String?,
    settings: DownloadSettings,
    activeQueueCount: Int,
    recentDownloads: List<DownloadEntity>,
    completedCount: Int,
    totalDownloadedBytes: Long,
    activeItem: DownloadEntity?,
    activeTelemetry: ActiveTransferTelemetry?,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onAnalyzeClick: (String) -> Unit,
    onDismissClipboard: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onOpenQueueTab: () -> Unit,
    onOpenLibraryTab: () -> Unit,
    onOpenLibraryItem: (DownloadEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val detectedPlatform = remember(urlInput) {
        val extracted = PlatformDetector.extractFirstUrl(urlInput)
        if (extracted != null) PlatformDetector.detectPlatform(extracted) else null
    }
    var infoPlatform by remember { mutableStateOf<SocialPlatform?>(null) }
    val supportedList = remember {
        listOf(
            SocialPlatform.YOUTUBE,
            SocialPlatform.INSTAGRAM,
            SocialPlatform.FACEBOOK,
            SocialPlatform.TWITTER,
            SocialPlatform.PINTEREST,
            SocialPlatform.TIKTOK,
            SocialPlatform.REDDIT,
            SocialPlatform.VIMEO,
            SocialPlatform.DIRECT,
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_media),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF0B0F19).copy(alpha = 0.25f),
                                        Color(0xFF0B0F19).copy(alpha = 0.65f),
                                        MaterialTheme.colorScheme.background,
                                    )
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFF4F7FC),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            if (activeQueueCount > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(onClick = onOpenQueueTab),
                                ) {
                                    Text(
                                        text = "$activeQueueCount نشط",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.home_hero_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFF8FAFC),
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.home_hero_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1),
                        )
                    }
                }
            }

            // Clipboard Smart Banner
            item {
                AnimatedVisibility(
                    visible = !clipboardUrl.isNullOrBlank() && clipboardUrl != urlInput.trim(),
                    enter = fadeIn() + slideInVertically(),
                ) {
                    if (!clipboardUrl.isNullOrBlank()) {
                        val clipPlatform = PlatformDetector.detectPlatform(clipboardUrl)
                        StudioCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 12.dp),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(clipPlatform.brandColor().copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = clipPlatform.icon(),
                                        contentDescription = null,
                                        tint = clipPlatform.brandColor(),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.clipboard_detected_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = clipboardUrl,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Button(
                                    onClick = { onAnalyzeClick(clipboardUrl) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("clipboard_analyze_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.clipboard_analyze_now),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                IconButton(
                                    onClick = onDismissClipboard,
                                    modifier = Modifier.testTag("clipboard_dismiss_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = stringResource(R.string.action_clear),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main URL Analyzer Card
            item {
                StudioCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = if (detectedPlatform != null) {
                        detectedPlatform.brandColor().copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    cornerRadius = 22.dp,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.url_input_label),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (detectedPlatform != null) {
                                PlatformBadge(platform = detectedPlatform, compact = true)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = onUrlChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("url_input_field"),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.url_input_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Search,
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = { onAnalyzeClick(urlInput) }
                            ),
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (urlInput.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onUrlChange("") },
                                            modifier = Modifier.testTag("url_clear_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = stringResource(R.string.action_clear),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = onPasteClick,
                                            modifier = Modifier.testTag("url_paste_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentPaste,
                                                contentDescription = stringResource(R.string.action_paste),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            },
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onPasteClick,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("home_paste_action_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_paste))
                            }
                            Button(
                                onClick = { onAnalyzeClick(urlInput) },
                                enabled = !isAnalyzing,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("analyze_url_button"),
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.action_analyzing))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.action_analyze),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Active Quick Preferences Strip
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                QuickSettingPill(
                                    icon = Icons.Rounded.HighQuality,
                                    text = settings.defaultVideoQuality.badge,
                                    accent = MaterialTheme.colorScheme.primary,
                                    onClick = onOpenSettingsTab,
                                )
                            }
                            item {
                                QuickSettingPill(
                                    icon = Icons.Rounded.MusicNote,
                                    text = "${settings.defaultAudioFormat.value.uppercase()} • ${settings.defaultAudioBitrate.value}k",
                                    accent = MintEmerald,
                                    onClick = onOpenSettingsTab,
                                )
                            }
                            item {
                                QuickSettingPill(
                                    icon = Icons.Rounded.FolderCopy,
                                    text = settings.folderName,
                                    accent = MaterialTheme.colorScheme.secondary,
                                    onClick = onOpenSettingsTab,
                                )
                            }
                            item {
                                QuickSettingPill(
                                    icon = Icons.Rounded.Tune,
                                    text = if (settings.wifiOnly) "Wi-Fi فقط" else "جميع الشبكات",
                                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = onOpenSettingsTab,
                                )
                            }
                        }
                    }
                }
            }

            // Stats Strip
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatMiniCard(
                        label = "مكتمل",
                        value = "$completedCount",
                        accent = MintEmerald,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniCard(
                        label = "المساحة",
                        value = if (totalDownloadedBytes > 0L) Formatters.formatBytes(totalDownloadedBytes) else "0 MB",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.CloudDone,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Live Active Download Mini Card
            if (activeItem != null) {
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    val downloaded = activeTelemetry?.bytesDownloaded ?: activeItem.downloadedBytes
                    val total = activeTelemetry?.totalBytes ?: activeItem.totalBytes
                    val progress = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else -1f
                    StudioCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenQueueTab)
                            .testTag("home_active_download_card"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = activeItem.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (activeTelemetry != null && activeTelemetry.speedBytesPerSec > 0L) {
                                        Formatters.formatSpeed(activeTelemetry.speedBytesPerSec)
                                    } else {
                                        DownloadStatus.entries.find { it.id == activeItem.status }?.labelAr.orEmpty()
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                            }
                        }
                    }
                }
            }

            // Engine Status Banner
            item {
                Spacer(modifier = Modifier.height(14.dp))
                val hasServer = settings.customApiEndpoint.isNotBlank()
                StudioCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSettingsTab)
                        .testTag("home_engine_banner"),
                    containerColor = if (hasServer) {
                        MintEmerald.copy(alpha = 0.09f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    borderColor = if (hasServer) {
                        MintEmerald.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    cornerRadius = 16.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (hasServer) MintEmerald.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (hasServer) Icons.Rounded.AutoAwesome else Icons.Rounded.Hub,
                                contentDescription = null,
                                tint = if (hasServer) MintEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasServer) {
                                    stringResource(R.string.quick_engine_connected)
                                } else {
                                    stringResource(R.string.quick_engine_banner)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = if (hasServer) "إدارة" else "ربط",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasServer) MintEmerald else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Supported Platforms Row
            item {
                Spacer(modifier = Modifier.height(20.dp))
                SectionHeader(
                    title = stringResource(R.string.supported_platforms),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(supportedList, key = { it.id }) { platform ->
                        PlatformShowcaseCard(
                            platform = platform,
                            onClick = { infoPlatform = platform },
                        )
                    }
                }
            }

            // Recent Downloads
            if (recentDownloads.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    SectionHeader(
                        title = stringResource(R.string.recent_downloads),
                        actionLabel = stringResource(R.string.see_all),
                        onAction = onOpenLibraryTab,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                items(recentDownloads.take(4), key = { it.id }) { entity ->
                    RecentDownloadCard(
                        entity = entity,
                        onClick = { onOpenLibraryItem(entity) },
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp),
                    )
                }
            }
        }
    }

    infoPlatform?.let { platform ->
        AlertDialog(
            onDismissRequest = { infoPlatform = null },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(platform.brandColor().copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = platform.icon(),
                        contentDescription = null,
                        tint = platform.brandColor(),
                    )
                }
            },
            title = {
                Text(
                    text = "${platform.displayNameAr} (${platform.displayNameEn})",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "الأنواع المدعومة: ${platform.supportedHint}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when (platform) {
                            SocialPlatform.DIRECT ->
                                "يدعم التحميل الفوري لأي رابط ينتهي بـ MP4 أو JPG أو PNG أو WebP أو MP3 مع قياس الحجم والسرعة الحقيقية."
                            SocialPlatform.TWITTER ->
                                "يدعم استخراج الفيديوهات والصور مباشرة عبر FxTwitter أو خادم Cobalt اختياري."
                            SocialPlatform.YOUTUBE ->
                                "يجلب بيانات الفيديو وصور الغلاف عالية الدقة مباشرة. لتحميل الفيديو/الصوت بجودات 4K/1080p/MP3 اربط خادم Cobalt من الإعدادات."
                            SocialPlatform.PINTEREST ->
                                "يستخرج الصور الأصلية عالية الدقة ومقاطع الفيديو العامة المتاحة داخل صفحة الـ Pin."
                            else ->
                                "انسخ الرابط أو شاركه من التطبيق مباشرة إلى ميديا برو. للوسائط المحمية أو الفيديو بجودات متعددة، اربط خادم Cobalt من الإعدادات."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { infoPlatform = null }) {
                    Text("حسناً")
                }
            },
        )
    }
}

@Composable
private fun QuickSettingPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlatformShowcaseCard(
    platform: SocialPlatform,
    onClick: () -> Unit,
) {
    val color = platform.brandColor()
    StudioCard(
        modifier = Modifier
            .width(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("platform_card_${platform.id}"),
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = color.copy(alpha = 0.25f),
        cornerRadius = 16.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = platform.icon(),
                    contentDescription = platform.displayNameAr,
                    tint = color,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = platform.displayNameAr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecentDownloadCard(
    entity: DownloadEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val platform = SocialPlatform.entries.find { it.id == entity.platformId } ?: SocialPlatform.OTHER
    StudioCard(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (!entity.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = entity.thumbnailUrl,
                        contentDescription = entity.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                } else {
                    Icon(
                        imageVector = platform.icon(),
                        contentDescription = null,
                        tint = platform.brandColor(),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlatformBadge(platform = platform, compact = true)
                    QualityBadge(label = entity.qualityLabel, accent = MaterialTheme.colorScheme.primary)
                    if (entity.totalBytes > 0L) {
                        Text(
                            text = Formatters.formatBytes(entity.totalBytes),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = MintEmerald,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
