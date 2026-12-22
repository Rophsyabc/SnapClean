package com.Biyisam.snapclean.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PackageType
import com.Biyisam.snapclean.billing.BillingManager

data class PaywallPlan(
    val id: String,
    val title: String,
    val price: String,
    val badge: String,
    val isTrial: Boolean,
    val packageType: PackageType,
    val originalPackage: Package? = null
)

@Composable
fun PaywallScreen(
    clutterFoundMB: Double,
    onDismiss: () -> Unit,
    onPurchaseSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val packages by BillingManager.packages.collectAsState()
    val isLoadingOfferings by BillingManager.isLoadingOfferings.collectAsState()
    val offeringsError by BillingManager.offeringsError.collectAsState()

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

    // Ensure Google Play offerings are fetched whenever the Paywall opens
    LaunchedEffect(Unit) {
        if (packages.isEmpty()) {
            BillingManager.fetchOfferings()
        }
    }

    // Map live RevenueCat / Google Play packages or show reference tiers while loading
    val displayedPlans = remember(packages) {
        if (packages.isNotEmpty()) {
            val sortedPackages = packages.sortedBy { pkg ->
                when (pkg.packageType) {
                    PackageType.ANNUAL -> 0
                    PackageType.WEEKLY -> 1
                    PackageType.LIFETIME -> 2
                    else -> 3
                }
            }
            sortedPackages.map { pkg ->
                val badge = when (pkg.packageType) {
                    PackageType.ANNUAL -> "MOST POPULAR â€¢ 3-DAY FREE TRIAL"
                    PackageType.LIFETIME -> "PAY ONCE â€¢ OWN FOREVER"
                    PackageType.WEEKLY -> "3-DAY FREE TRIAL"
                    else -> ""
                }
                val defaultTitle = when (pkg.packageType) {
                    PackageType.ANNUAL -> "Annual Access"
                    PackageType.WEEKLY -> "Weekly Access"
                    PackageType.LIFETIME -> "Lifetime Unlock"
                    else -> "Pro Plan"
                }
                PaywallPlan(
                    id = pkg.identifier,
                    title = pkg.product.title.substringBefore("(").trim().ifEmpty { defaultTitle },
                    price = pkg.product.price.formatted,
                    badge = badge,
                    isTrial = pkg.packageType == PackageType.ANNUAL || pkg.packageType == PackageType.WEEKLY,
                    packageType = pkg.packageType,
                    originalPackage = pkg
                )
            }
        } else {
            listOf(
                PaywallPlan(
                    id = "\$rc_annual",
                    title = "Annual Access",
                    price = "$14.99 / yr",
                    badge = "MOST POPULAR â€¢ 3-DAY FREE TRIAL",
                    isTrial = true,
                    packageType = PackageType.ANNUAL,
                    originalPackage = null
                ),
                PaywallPlan(
                    id = "\$rc_weekly",
                    title = "Weekly Access",
                    price = "$2.99 / wk",
                    badge = "3-DAY FREE TRIAL",
                    isTrial = true,
                    packageType = PackageType.WEEKLY,
                    originalPackage = null
                ),
                PaywallPlan(
                    id = "\$rc_lifetime",
                    title = "Lifetime Unlock",
                    price = "$19.99",
                    badge = "PAY ONCE â€¢ OWN FOREVER",
                    isTrial = false,
                    packageType = PackageType.LIFETIME,
                    originalPackage = null
                )
            )
        }
    }

    var selectedPlan by remember { mutableStateOf<PaywallPlan?>(null) }

    LaunchedEffect(displayedPlans) {
        val currentId = selectedPlan?.id
        val matching = if (currentId != null) displayedPlans.find { it.id == currentId } else null
        selectedPlan = matching
            ?: displayedPlans.find { it.badge.contains("MOST POPULAR") }
            ?: displayedPlans.firstOrNull()
    }

    fun launchPurchase(pkg: Package) {
        val hostActivity = activity
        if (hostActivity == null) {
            errorMessage = "Unable to launch Google Play Billing from this screen."
            return
        }
        isLoading = true
        errorMessage = null
        BillingManager.purchasePackage(
            activity = hostActivity,
            pkg = pkg,
            onSuccess = {
                isLoading = false
                Toast.makeText(context, "Welcome to SnapClean Pro!", Toast.LENGTH_SHORT).show()
                onPurchaseSuccess()
            },
            onCancelled = {
                isLoading = false
            },
            onError = { msg ->
                isLoading = false
                errorMessage = msg
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Close / Continue Limited
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        "Continue Limited (Free)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Value Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "âš¡ SNAPCLEAN PRO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = when {
                        clutterFoundMB >= 1024 -> String.format("Free Up %.2f GB Clutter", clutterFoundMB / 1024.0)
                        clutterFoundMB > 0.1 -> String.format("Free Up %.1f MB Clutter", clutterFoundMB)
                        else -> "Unlock Unlimited Pro Access"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Unlimited duplicate photo & WhatsApp cleanup â€¢ 100% Offline & Private",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pro Features List
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaywallFeatureRow("Unlimited duplicate & burst shot removal")
                    PaywallFeatureRow("WhatsApp, Telegram & social media scrubber")
                    PaywallFeatureRow("Bulk screenshot & screen recording cleaner")
                    PaywallFeatureRow("100% Ad-free experience forever")
                    PaywallFeatureRow("100% On-device privacy (zero cloud uploads)")
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Plan status notice when fetching live Google Play offerings
            if (packages.isEmpty() && isLoadingOfferings) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Loading live Google Play prices...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3-Tier Plan Cards
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                displayedPlans.forEach { plan ->
                    val isSelected = plan.id == selectedPlan?.id

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLoading) {
                                selectedPlan = plan
                                errorMessage = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (plan.badge.isNotEmpty()) {
                                    Text(
                                        text = plan.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = plan.price,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // CTA Button + Policy Links
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                val displayError = errorMessage ?: if (packages.isEmpty() && !isLoadingOfferings) offeringsError else null
                displayError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Button(
                    onClick = {
                        val plan = selectedPlan ?: return@Button
                        val livePkg = plan.originalPackage
                        if (livePkg != null) {
                            launchPurchase(livePkg)
                        } else {
                            // Retry fetching live Google Play / RevenueCat packages first
                            isLoading = true
                            errorMessage = null
                            BillingManager.fetchOfferings { success ->
                                if (success) {
                                    val latestPackages = BillingManager.packages.value
                                    val matched = latestPackages.find { it.identifier == plan.id }
                                        ?: latestPackages.find { it.packageType == plan.packageType }
                                        ?: latestPackages.firstOrNull()
                                    if (matched != null) {
                                        launchPurchase(matched)
                                    } else {
                                        isLoading = false
                                        errorMessage = "Plan unavailable in Google Play right now. Please try again."
                                    }
                                } else {
                                    isLoading = false
                                    errorMessage = BillingManager.offeringsError.value
                                        ?: "Unable to load Google Play plans. Check your connection and Play Store setup."
                                }
                            }
                        }
                    },
                    enabled = !isLoading && selectedPlan != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Connecting to Store...")
                    } else {
                        val buttonText = when (selectedPlan?.packageType) {
                            PackageType.ANNUAL, PackageType.WEEKLY -> "Start 3-Day Free Trial"
                            PackageType.LIFETIME -> "Unlock Lifetime Access"
                            else -> "Subscribe Now"
                        }
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Continue Free (15 files/day)", style = MaterialTheme.typography.labelLarge)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        enabled = !isLoading,
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            BillingManager.restorePurchases(context) { restored, err ->
                                isLoading = false
                                if (restored) {
                                    Toast.makeText(context, "Purchases restored!", Toast.LENGTH_SHORT).show()
                                    onPurchaseSuccess()
                                } else {
                                    errorMessage = err ?: "No active subscription found to restore."
                                }
                            }
                        }
                    ) {
                        Text("Restore Purchases", style = MaterialTheme.typography.labelMedium)
                    }

                    if (packages.isEmpty()) {
                        TextButton(
                            enabled = !isLoading && !isLoadingOfferings,
                            onClick = {
                                errorMessage = null
                                BillingManager.fetchOfferings()
                            }
                        ) {
                            Text("Reload Plans", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Google Play Compliance Required: Links to Privacy Policy & Terms
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Privacy Policy",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://snapclean-privacy.pages.dev"))
                                context.startActivity(intent)
                            }
                            .padding(4.dp)
                    )
                    Text(" â€¢ ", color = MaterialTheme.colorScheme.outline)
                    Text(
                        text = "Terms of Use",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://snapclean-privacy.pages.dev/terms"))
                                context.startActivity(intent)
                            }
                            .padding(4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PaywallFeatureRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
