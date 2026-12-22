package com.Biyisam.snapclean.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.Biyisam.snapclean.data.MediaItem

enum class ClutterTab(val label: String) {
    ALL("All Clutter"),
    WHATSAPP("WhatsApp"),
    DUPLICATES("Duplicates"),
    SCREENSHOTS("Screenshots"),
    VIDEOS("Large Videos")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GridCleanScreen(
    items: List<MediaItem>,
    duplicateGroups: List<List<MediaItem>>,
    isPro: Boolean = false,
    remainingFreeDeletes: Int = 15,
    onUpgradeClick: () -> Unit = {},
    onConfirmBatchDelete: (List<MediaItem>) -> Unit,
    onRescanRequested: () -> Unit = {}
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(ClutterTab.ALL) }
    var isGridView by remember { mutableStateOf(true) }
    val selectedItemIds = remember { mutableStateMapOf<Long, MediaItem>() }
    var previewItem by remember { mutableStateOf<MediaItem?>(null) }

    // Filter items based on selected category tab
    val filteredItems = remember(activeTab, items, duplicateGroups) {
        when (activeTab) {
            ClutterTab.ALL -> items
            ClutterTab.WHATSAPP -> items.filter {
                it.bucketName.contains("WhatsApp", ignoreCase = true) ||
                it.bucketName.contains("Telegram", ignoreCase = true)
            }
            ClutterTab.DUPLICATES -> duplicateGroups.flatten().distinctBy { it.id }
            ClutterTab.SCREENSHOTS -> items.filter {
                it.bucketName.contains("Screenshots", ignoreCase = true) ||
                it.bucketName.contains("Screen recordings", ignoreCase = true)
            }
            ClutterTab.VIDEOS -> items.filter { it.isVideo || it.sizeBytes > 15 * 1024 * 1024 }
        }
    }

    val selectedCount = selectedItemIds.size
    val selectedTotalBytes = selectedItemIds.values.sumOf { it.sizeBytes }
    val selectedTotalMB = selectedTotalBytes / (1024.0 * 1024.0)

    val currentTabAllSelected = remember(filteredItems, selectedItemIds) {
        filteredItems.isNotEmpty() && filteredItems.all { selectedItemIds.containsKey(it.id) }
    }

    // Smart Auto-Select logic
    fun autoSelectRecommended() {
        when (activeTab) {
            ClutterTab.DUPLICATES -> {
                // In duplicate groups, keep 1 original (the first one) and select all other copies
                duplicateGroups.forEach { group ->
                    if (group.size > 1) {
                        group.drop(1).forEach { dup ->
                            selectedItemIds[dup.id] = dup
                        }
                    }
                }
            }
            ClutterTab.SCREENSHOTS -> {
                // Select all screenshots
                filteredItems.forEach { selectedItemIds[it.id] = it }
            }
            ClutterTab.WHATSAPP -> {
                // Select forwarded WhatsApp clutter
                filteredItems.forEach { selectedItemIds[it.id] = it }
            }
            else -> {
                // Auto select all duplicate copies + screenshots
                duplicateGroups.forEach { group ->
                    if (group.size > 1) {
                        group.drop(1).forEach { dup -> selectedItemIds[dup.id] = dup }
                    }
                }
                items.filter { it.bucketName.contains("Screenshots", ignoreCase = true) }.forEach {
                    selectedItemIds[it.id] = it
                }
            }
        }
    }

    // Fullscreen photo preview dialog on long-press
    previewItem?.let { item ->
        Dialog(onDismissRequest = { previewItem = null }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewModel = remember(item.uri, item.isVideo) {
                            if (item.isVideo) {
                                ImageRequest.Builder(context)
                                    .data(item.uri)
                                    .decoderFactory(VideoFrameDecoder.Factory())
                                    .videoFrameMillis(1000)
                                    .allowHardware(false)
                                    .crossfade(true)
                                    .build()
                            } else {
                                ImageRequest.Builder(context)
                                    .data(item.uri)
                                    .crossfade(true)
                                    .build()
                            }
                        }

                        AsyncImage(
                            model = previewModel,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (item.isVideo) {
                            IconButton(
                                onClick = {
                                    val playIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(item.uri, "video/*")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    try {
                                        context.startActivity(playIntent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "No video player found", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = "Play Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${item.bucketName} â€¢ ${formatFileSize(item.sizeBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (item.isVideo) {
                        Button(
                            onClick = {
                                val playIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(item.uri, "video/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                try {
                                    context.startActivity(playIntent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "No video player found", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play Full Video")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { previewItem = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Close")
                        }

                        val isSel = selectedItemIds.containsKey(item.id)
                        Button(
                            onClick = {
                                if (isSel) selectedItemIds.remove(item.id) else selectedItemIds[item.id] = item
                                previewItem = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isSel) "Deselect" else "Select to Delete")
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Storage Banner & Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Storage Queued to Free",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (selectedTotalMB >= 1024) {
                                String.format("%.2f GB", selectedTotalMB / 1024.0)
                            } else {
                                String.format("%.1f MB", selectedTotalMB)
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        if (isPro) {
                            Text(
                                text = "Pro Unlimited Active â€¢ Ad-Free",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = "$remainingFreeDeletes free cleanups left today â€¢ Tap Go Pro",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable { onUpgradeClick() }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isPro) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = "Pro Active",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "PRO",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onUpgradeClick,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Icon(
                                    Icons.Default.WorkspacePremium,
                                    contentDescription = "Upgrade to Pro",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Go Pro",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Switch between Grid view and Swipe Deck
                        FilledTonalIconButton(onClick = { isGridView = !isGridView }) {
                            Icon(
                                if (isGridView) Icons.Default.ViewCarousel else Icons.Default.GridView,
                                contentDescription = "Toggle View"
                            )
                        }

                        IconButton(onClick = onRescanRequested) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescan")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Category Tabs
                ScrollableTabRow(
                    selectedTabIndex = activeTab.ordinal,
                    edgePadding = 0.dp,
                    divider = {}
                ) {
                    ClutterTab.values().forEach { tab ->
                        val count = when (tab) {
                            ClutterTab.ALL -> items.size
                            ClutterTab.WHATSAPP -> items.count { it.bucketName.contains("WhatsApp", true) || it.bucketName.contains("Telegram", true) }
                            ClutterTab.DUPLICATES -> duplicateGroups.flatten().distinctBy { it.id }.size
                            ClutterTab.SCREENSHOTS -> items.count { it.bucketName.contains("Screenshot", true) }
                            ClutterTab.VIDEOS -> items.count { it.isVideo || it.sizeBytes > 15 * 1024 * 1024 }
                        }

                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            text = {
                                Text(
                                    text = "${tab.label} ($count)",
                                    fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }
        }

        // Action Toolbar (Select All, Auto-Select)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredItems.size} items in category",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Smart Auto-Select Button
                    FilledTonalButton(
                        onClick = { autoSelectRecommended() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Auto-Select", style = MaterialTheme.typography.labelMedium)
                    }

                    // Select All / Deselect All Button
                    OutlinedButton(
                        onClick = {
                            if (currentTabAllSelected) {
                                filteredItems.forEach { selectedItemIds.remove(it.id) }
                            } else {
                                filteredItems.forEach { selectedItemIds[it.id] = it }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = if (currentTabAllSelected) "Deselect All" else "Select All",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Main Content: Grid Mode vs. Swipe Deck Mode
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (filteredItems.isEmpty()) {
                // Empty state for this category
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Clean! No items here",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "All items in this category are organized or deleted.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (isGridView) {
                // 3-Column Multi-Select Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val isSelected = selectedItemIds.containsKey(item.id)

                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (isSelected) {
                                            selectedItemIds.remove(item.id)
                                        } else {
                                            selectedItemIds[item.id] = item
                                        }
                                    },
                                    onLongClick = {
                                        previewItem = item
                                    }
                                )
                        ) {
                            val imageModel = remember(item.uri, item.isVideo) {
                                if (item.isVideo) {
                                    ImageRequest.Builder(context)
                                        .data(item.uri)
                                        .decoderFactory(VideoFrameDecoder.Factory())
                                        .videoFrameMillis(1000)
                                        .allowHardware(false)
                                        .crossfade(true)
                                        .build()
                                } else {
                                    ImageRequest.Builder(context)
                                        .data(item.uri)
                                        .crossfade(true)
                                        .build()
                                }
                            }

                            AsyncImage(
                                model = imageModel,
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Dark overlay when selected
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.35f))
                                )
                            }

                            // Selection Checkbox Badge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                                    .background(
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // Video Badge
                            if (item.isVideo) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Black.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            "VIDEO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // File Size Badge at Bottom
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(4.dp)
                            ) {
                                Text(
                                    text = formatFileSize(item.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Secondary Fallback: Swipe Deck Mode for quick 1-by-1 review
                SwipeCleanScreen(
                    items = filteredItems,
                    onConfirmBatchDelete = onConfirmBatchDelete,
                    onRescanRequested = onRescanRequested
                )
            }
        }

        // Sticky Bottom Deletion Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        val selectedList = selectedItemIds.values.toList()
                        if (selectedList.isNotEmpty()) {
                            onConfirmBatchDelete(selectedList)
                        }
                    },
                    enabled = selectedCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedCount > 0) {
                            "Delete Selected ($selectedCount items â€¢ ${formatFileSize(selectedTotalBytes)})"
                        } else {
                            "Select Items to Delete"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 * 1024 -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.1f KB", bytes / 1024.0)
    }
}
