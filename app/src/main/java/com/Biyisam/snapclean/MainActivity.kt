package com.Biyisam.snapclean

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.android.play.core.review.ReviewManagerFactory
import com.Biyisam.snapclean.ads.AdManager
import com.Biyisam.snapclean.billing.BillingManager
import com.Biyisam.snapclean.data.MediaDeleter
import com.Biyisam.snapclean.data.MediaItem
import com.Biyisam.snapclean.data.MediaScanner
import com.Biyisam.snapclean.ui.GridCleanScreen
import com.Biyisam.snapclean.ui.PaywallScreen
import com.Biyisam.snapclean.ui.SwipeCleanScreen
import com.Biyisam.snapclean.ui.theme.SnapCleanTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize RevenueCat SDK with your Google Play Public API key
        // NOTE: "test_..." is a RevenueCat Test Store key; replace with your "goog_..."
        // Google Play Public API key from RevenueCat Dashboard -> Project Settings -> API Keys
        // once your Google Play app is connected for real Play Store purchases.
        BillingManager.initialize(
            context = applicationContext,
            apiKey = "test_MrtyBzbQiXHCnIcScFijkQlIlmv"
        )

        // Initialize Unified AdManager (Preloads Rewarded and Interstitial ads)
        AdManager.initialize(applicationContext)

        setContent {
            SnapCleanTheme {
                SnapCleanApp()
            }
        }
    }
}

@Composable
fun SnapCleanApp() {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val scanner = remember { MediaScanner(context.contentResolver) }
    val isPro by BillingManager.isPro.collectAsState()
    val remainingFreeDeletes by BillingManager.remainingFreeDeletes.collectAsState()
    val isRewardedReady by AdManager.isRewardedReady.collectAsState()

    LaunchedEffect(isPro) {
        BillingManager.syncRemainingFreeDeletes(context)
    }

    var hasPermission by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scanStatusText by remember { mutableStateOf("Initializing lightning scan...") }
    var scanProgressFraction by remember { mutableFloatStateOf(0.1f) }
    var scannedFilesCount by remember { mutableIntStateOf(0) }
    var clutterItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var duplicateGroups by remember { mutableStateOf<List<List<MediaItem>>>(emptyList()) }
    var showPaywall by remember { mutableStateOf(false) }
    var showQuotaDialog by remember { mutableStateOf(false) }
    var pendingDeleteBatch by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val totalClutterMB = remember(clutterItems) {
        clutterItems.sumOf { it.sizeBytes } / (1024.0 * 1024.0)
    }

    // System Scoped Storage Trash Confirmation Result
    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            BillingManager.recordFreeDeletes(context, pendingDeleteBatch.size)
            val deletedIds = pendingDeleteBatch.map { it.id }.toSet()
            clutterItems = clutterItems.filter { !deletedIds.contains(it.id) }
            duplicateGroups = duplicateGroups.map { grp -> grp.filter { !deletedIds.contains(it.id) } }.filter { it.size > 1 }
            pendingDeleteBatch = emptyList()

            Toast.makeText(context, "Storage freed successfully!", Toast.LENGTH_SHORT).show()

            activity?.let { act ->
                // Show Interstitial Ad (for free users, with 3-minute cooldown), then prompt In-App Review
                AdManager.showInterstitialIfEligible(
                    activity = act,
                    isPro = isPro,
                    onAfterAd = {
                        val reviewManager = ReviewManagerFactory.create(act)
                        reviewManager.requestReviewFlow().addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                reviewManager.launchReviewFlow(act, task.result)
                            }
                        }
                    }
                )
            }
        }
    }

    fun startGalleryScan() {
        scope.launch {
            isScanning = true
            scanStatusText = "Scanning storage & WhatsApp folders..."
            scanProgressFraction = 0.2f

            val allMedia = scanner.scanGallery { progress ->
                scanStatusText = progress.phase
                scanProgressFraction = progress.fraction
                scannedFilesCount = progress.itemsCount
            }

            scanStatusText = "Filtering WhatsApp & screenshot clutter..."
            scanProgressFraction = 0.75f
            val folderClutter = scanner.filterHighClutterFolders(allMedia)

            scanStatusText = "Checking duplicate candidates..."
            scanProgressFraction = 0.9f
            val duplicatesFound = scanner.findDuplicates(allMedia) { progress ->
                scanStatusText = progress.phase
                scanProgressFraction = progress.fraction
            }
            duplicateGroups = duplicatesFound
            val duplicates = duplicatesFound.flatten()

            clutterItems = (folderClutter + duplicates).distinctBy { it.id }
            scanProgressFraction = 1f
            isScanning = false

            // Show Paywall right after scan "Aha!" moment if clutter was found and user is not Pro
            if (!isPro && clutterItems.isNotEmpty()) {
                showPaywall = true
            }
        }
    }

    // Runtime Storage Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermission = permissions.values.any { it }
        if (hasPermission) {
            startGalleryScan()
        }
    }

    LaunchedEffect(Unit) {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(perms)
    }

    // Retry loading rewarded ad automatically if user hits free limit and ad isn't ready yet
    LaunchedEffect(showQuotaDialog) {
        if (showQuotaDialog && !isPro && !isRewardedReady) {
            AdManager.loadRewardedAd(context)
        }
    }

    // Free Quota Exceeded Dialog (Pro vs. Rewarded Video Ad)
    if (showQuotaDialog && !isPro) {
        AlertDialog(
            onDismissRequest = { showQuotaDialog = false },
            icon = { Icon(Icons.Default.CleaningServices, contentDescription = null) },
            title = {
                Text(
                    "Daily Free Limit Reached",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Free users can clean up to 15 files per day. Unlock unlimited ad-free cleaning with Pro, or watch a short video to unlock +25 bonus cleanups.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showQuotaDialog = false
                        showPaywall = true
                    }
                ) {
                    Text("Go Unlimited (Pro)")
                }
            },
            dismissButton = {
                if (isRewardedReady && activity != null) {
                    OutlinedButton(
                        onClick = {
                            showQuotaDialog = false
                            AdManager.showRewardedAd(
                                activity = activity,
                                onRewardEarned = {
                                    BillingManager.grantBonusFreeDeletes(context, 25)
                                    Toast.makeText(
                                        context,
                                        "+25 Free Cleanups Unlocked!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    if (pendingDeleteBatch.isNotEmpty()) {
                                        MediaDeleter.requestDelete(
                                            context = context,
                                            uris = pendingDeleteBatch.map { it.uri },
                                            deleteLauncher = deleteLauncher
                                        )
                                    }
                                },
                                onAdClosedOrUnavailable = {
                                    showPaywall = true
                                }
                            )
                        }
                    ) {
                        Text("Watch Video (+25 Free)")
                    }
                } else {
                    TextButton(onClick = { showQuotaDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    when {
        isScanning -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(28.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(52.dp),
                            strokeWidth = 4.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Lightning Scan in Progress",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = scanStatusText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { scanProgressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (scannedFilesCount > 0) {
                            Text(
                                text = "Indexed $scannedFilesCount items across gallery & WhatsApp",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "100% on-device â€¢ No cloud uploads",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        showPaywall && !isPro -> {
            PaywallScreen(
                clutterFoundMB = totalClutterMB,
                onDismiss = { showPaywall = false },
                onPurchaseSuccess = { showPaywall = false }
            )
        }

        hasPermission -> {
            GridCleanScreen(
                items = clutterItems,
                duplicateGroups = duplicateGroups,
                isPro = isPro,
                remainingFreeDeletes = remainingFreeDeletes,
                onUpgradeClick = { showPaywall = true },
                onRescanRequested = { startGalleryScan() },
                onConfirmBatchDelete = { selectedTrash ->
                    val remainingQuota = BillingManager.getRemainingFreeDeletes(context)
                    if (!isPro && selectedTrash.size > remainingQuota) {
                        pendingDeleteBatch = selectedTrash
                        showQuotaDialog = true
                    } else {
                        pendingDeleteBatch = selectedTrash
                        MediaDeleter.requestDelete(
                            context = context,
                            uris = selectedTrash.map { it.uri },
                            deleteLauncher = deleteLauncher
                        )
                    }
                }
            )
        }

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Storage Permission Required",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "SnapClean needs access to your photos and videos to find duplicate photos, old screenshots, and WhatsApp clutter offline. Zero files leave your phone.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    arrayOf(
                                        Manifest.permission.READ_MEDIA_IMAGES,
                                        Manifest.permission.READ_MEDIA_VIDEO
                                    )
                                } else {
                                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                                }
                                permissionLauncher.launch(perms)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Grant Access to Scan")
                        }
                    }
                }
            }
        }
    }
}
