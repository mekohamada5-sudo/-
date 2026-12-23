package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.model.LibraryViewMode
import com.example.data.model.MediaKind
import com.example.data.model.SocialPlatform
import com.example.data.util.Formatters
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PlatformBadge
import com.example.ui.components.QualityBadge
import com.example.ui.components.StatMiniCard
import com.example.ui.components.StudioCard
import com.example.ui.components.brandColor
import com.example.ui.components.icon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.VibrantCoral

@Composable
fun LibraryScreen(
    items: List<DownloadEntity>,
    searchQuery: String,
    kindFilter: MediaKind?,
    viewMode: LibraryViewMode,
    selectedItem: DownloadEntity?,
    onSearchChange: (String) -> Unit,
    onKindFilterChange: (MediaKind?) -> Unit,
    onToggleViewMode: () -> Unit,
    onSelectItem: (DownloadEntity?) -> Unit,
    onOpenFile: (DownloadEntity) -> Unit,
    onShareFile: (DownloadEntity) -> Unit,
    onCopySourceUrl: (String) -> Unit,
    onRedownload: (DownloadEntity) -> Unit,
    onDeleteItem: (DownloadEntity, Boolean) -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<DownloadEntity?>(null) }

    val videoCount = remember(items) { items.count { it.mediaKind == MediaKind.VIDEO.id } }
    val imageCount = remember(items) { items.count { it.mediaKind == MediaKind.IMAGE.id } }
    val audioCount = remember(items) { items.count { it.mediaKind == MediaKind.AUDIO.id } }
    val filtered = remember(items, searchQuery, kindFilter) {
        items.filter { entity ->
            val matchKind = kindFilter == null || entity.mediaKind == kindFilter.id
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                entity.title.lowercase().contains(q) ||
                entity.platformId.lowercase().contains(q) ||
                entity.author.lowercase().contains(q) ||
                entity.qualityLabel.lowercase().contains(q)
            matchKind && matchQuery
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.library_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    val totalSize = items.filter { it.totalBytes > 0L }.sumOf { it.totalBytes }
                    Text(
                        text = "${items.size} ملف • ${Formatters.formatBytes(totalSize)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onToggleViewMode,
                    modifier = Modifier.testTag("library_view_toggle"),
                ) {
                    Icon(
                        imageVector = if (viewMode == LibraryViewMode.GRID) {
                            Icons.AutoMirrored.Rounded.ViewList
                        } else {
                            Icons.Rounded.GridView
                        },
                        contentDescription = "تبديل العرض",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (items.isNotEmpty()) {
                // Media breakdown pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatMiniCard(
                        label = "فيديو",
                        value = "$videoCount",
                        accent = VibrantCoral,
                        icon = Icons.Rounded.Videocam,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniCard(
                        label = "صور",
                        value = "$imageCount",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.Image,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniCard(
                        label = "صوت",
                        value = "$audioCount",
                        accent = MintEmerald,
                        icon = Icons.Rounded.Audiotrack,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("library_search_field"),
                    placeholder = { Text(stringResource(R.string.library_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                )

                // Filter chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = kindFilter == null,
                            onClick = { onKindFilterChange(null) },
                            label = { Text(stringResource(R.string.filter_all)) },
                        )
                    }
                    items(MediaKind.entries) { kind ->
                        FilterChip(
                            selected = kindFilter == kind,
                            onClick = { onKindFilterChange(if (kindFilter == kind) null else kind) },
                            leadingIcon = {
                                Icon(kind.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(kind.labelAr) },
                        )
                    }
                }
            }

            when {
                items.isEmpty() -> {
                    EmptyStateView(
                        title = stringResource(R.string.library_empty_title),
                        subtitle = stringResource(R.string.library_empty_subtitle),
                        ctaLabel = "ابدأ التحميل الأول",
                        onCtaClick = onGoHome,
                    )
                }
                filtered.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.library_no_match),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                viewMode == LibraryViewMode.GRID -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 158.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filtered, key = { it.id }) { entity ->
                            LibraryGridCard(
                                entity = entity,
                                onClick = { onSelectItem(entity) },
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filtered, key = { it.id }) { entity ->
                            LibraryListCard(
                                entity = entity,
                                onClick = { onSelectItem(entity) },
                            )
                        }
                    }
                }
            }
        }
    }

    // Item Details & Actions Dialog
    selectedItem?.let { entity ->
        val platform = SocialPlatform.entries.find { it.id == entity.platformId } ?: SocialPlatform.OTHER
        AlertDialog(
            onDismissRequest = { onSelectItem(null) },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlatformBadge(platform = platform, compact = true)
                        QualityBadge(label = entity.qualityLabel, accent = MaterialTheme.colorScheme.primary)
                        QualityBadge(label = entity.extension.uppercase(), accent = MintEmerald)
                    }
                    if (entity.totalBytes > 0L) {
                        Text(
                            text = "الحجم: ${Formatters.formatBytes(entity.totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (entity.relativePath.isNotBlank()) {
                        Text(
                            text = "المسار: ${entity.relativePath}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = Formatters.formatTimestamp(entity.completedAt ?: entity.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ActionRowItem(Icons.Rounded.OpenInNew, stringResource(R.string.action_open)) {
                        onSelectItem(null)
                        onOpenFile(entity)
                    }
                    ActionRowItem(Icons.Rounded.Share, stringResource(R.string.action_share)) {
                        onSelectItem(null)
                        onShareFile(entity)
                    }
                    ActionRowItem(Icons.Rounded.ContentCopy, stringResource(R.string.copy_link)) {
                        onCopySourceUrl(entity.sourceUrl)
                        onSelectItem(null)
                    }
                    ActionRowItem(Icons.Rounded.Refresh, stringResource(R.string.action_redownload)) {
                        onSelectItem(null)
                        onRedownload(entity)
                    }
                    ActionRowItem(
                        icon = Icons.Rounded.Delete,
                        label = stringResource(R.string.action_delete),
                        tint = VibrantCoral,
                    ) {
                        onSelectItem(null)
                        pendingDelete = entity
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onSelectItem(null) }) {
                    Text("إغلاق")
                }
            },
        )
    }

    pendingDelete?.let { entity ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(entity, true)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = VibrantCoral),
                ) {
                    Text(stringResource(R.string.delete_with_file))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(entity, false)
                        pendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete_record_only))
                }
            },
        )
    }
}

@Composable
private fun LibraryGridCard(
    entity: DownloadEntity,
    onClick: () -> Unit,
) {
    val platform = SocialPlatform.entries.find { it.id == entity.platformId } ?: SocialPlatform.OTHER
    val model = entity.localUri?.takeIf { entity.mediaKind == MediaKind.IMAGE.id } ?: entity.thumbnailUrl
    StudioCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("library_grid_item_${entity.id}"),
        cornerRadius = 16.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (!model.isNullOrBlank()) {
                    AsyncImage(
                        model = model,
                        contentDescription = entity.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                } else {
                    Icon(
                        imageVector = platform.icon(),
                        contentDescription = null,
                        tint = platform.brandColor(),
                        modifier = Modifier.size(34.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    QualityBadge(label = entity.qualityLabel, accent = MaterialTheme.colorScheme.primary)
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = platform.displayNameAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = platform.brandColor(),
                        maxLines = 1,
                    )
                    Text(
                        text = if (entity.totalBytes > 0L) Formatters.formatBytes(entity.totalBytes) else entity.extension.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryListCard(
    entity: DownloadEntity,
    onClick: () -> Unit,
) {
    val platform = SocialPlatform.entries.find { it.id == entity.platformId } ?: SocialPlatform.OTHER
    val model = entity.localUri?.takeIf { entity.mediaKind == MediaKind.IMAGE.id } ?: entity.thumbnailUrl
    StudioCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("library_list_item_${entity.id}"),
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (!model.isNullOrBlank()) {
                    AsyncImage(
                        model = model,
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
                    Text(
                        text = if (entity.totalBytes > 0L) Formatters.formatBytes(entity.totalBytes) else entity.extension.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "خيارات",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActionRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = tint, fontWeight = FontWeight.Medium)
    }
}
