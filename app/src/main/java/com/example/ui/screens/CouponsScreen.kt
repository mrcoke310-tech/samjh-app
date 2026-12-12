package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.CouponRedemption
import com.example.model.NexoraEconomy
import com.example.model.PlanSettings
import com.example.model.PlanTier
import com.example.model.UserProfile
import com.example.ui.components.DiamondWalletPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.FuturisticHudBadge
import com.example.ui.components.Hologram3DHeaderBanner
import com.example.ui.components.Live3DDiamondIcon
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.ui.theme.CelestialAzure
import com.example.ui.theme.DiamondGoldBright
import com.example.ui.theme.EmeraldSuccess
import com.example.viewmodel.CouponRedeemUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun CouponsScreen(
    profile: UserProfile?,
    planSettings: PlanSettings,
    redemptions: List<CouponRedemption>,
    couponUiState: CouponRedeemUiState,
    onRedeemCoupon: (String) -> Unit,
    onClearBanner: () -> Unit,
    onClaim72hBonus: () -> Unit,
    onOpenSettingsShare: () -> Unit,
    onOpenUpgrade: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val tier = PlanTier.fromRaw(profile?.planTier)
    val diamondBalance = profile?.diamondBalance ?: tier.defaultDiamonds
    val totalCouponDiamonds = redemptions.sumOf { it.diamondReward }

    var couponInput by remember { mutableStateOf("") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onClaim72hBonus()
    }

    val lastClaim = profile?.last72hBonusAtMillis ?: 0L
    val now = System.currentTimeMillis()
    val unlockAt = lastClaim + NexoraEconomy.BONUS_72H_INTERVAL_MS
    val isBonusReady = lastClaim == 0L || now >= unlockAt
    val remainingMs = (unlockAt - now).coerceAtLeast(0L)
    val hoursLeft = remainingMs / 3_600_000L
    val minsLeft = (remainingMs % 3_600_000L) / 60_000L

    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
    }

    LiveCyberHorizonBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 900.dp)
                    .align(Alignment.TopCenter)
                    .imePadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "NEXORA COUPONS & REWARDS",
                        title = "Promo Coupons Menu",
                        subtitle = "Enter official Nexora AI coupon codes to unlock instant bonus Diamonds.",
                        accentColor = DiamondGoldBright,
                        steps = listOf("Enter Promo Code", "Verify & Claim ◆", "View Reward Log"),
                        orbSize = 62.dp
                    )
                }

                // Live 3D Diamond Wallet Summary Card
                item {
                    Futuristic3DTiltCard(accentColor = AuroraCyan) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Live3DDiamondIcon(
                                        size = 44.dp,
                                        primaryColor = AuroraCyan,
                                        highlightColor = DiamondGoldBright
                                    )
                                    Column {
                                        Text(
                                            text = "Your Diamond Wallet",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${redemptions.size} coupons redeemed • +$totalCouponDiamonds ◆ earned",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                DiamondWalletPill(
                                    diamonds = diamondBalance,
                                    onClick = onOpenUpgrade
                                )
                            }

                            if (!profile?.lastCouponCode.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AuroraCyan.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ConfirmationNumber,
                                            contentDescription = null,
                                            tint = AuroraCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Latest redeemed code: ${profile?.lastCouponCode}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Redeem Promo Code Card
                item {
                    Futuristic3DTiltCard(accentColor = DiamondGoldBright) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FuturisticHudBadge(
                                text = "REDEEM PROMO CODE",
                                icon = Icons.Rounded.ConfirmationNumber,
                                accentColor = DiamondGoldBright
                            )
                            Text(
                                text = "Got a code from Admin or an event? Paste or type it below (3–24 characters) to add Diamonds instantly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = couponInput,
                                onValueChange = { raw ->
                                    couponInput = raw.uppercase(Locale.US)
                                        .filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }
                                        .take(24)
                                },
                                label = { Text("Enter Coupon Code") },
                                placeholder = { Text("e.g., XYZ50") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null)
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                val clip = clipboard.getText()?.text.orEmpty()
                                                    .trim()
                                                    .uppercase(Locale.US)
                                                    .filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }
                                                    .take(24)
                                                if (clip.isNotEmpty()) {
                                                    couponInput = clip
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste coupon code")
                                        }
                                        if (couponInput.isNotEmpty()) {
                                            IconButton(onClick = { couponInput = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear code")
                                            }
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("coupon_screen_input")
                            )

                            Button(
                                onClick = {
                                    onRedeemCoupon(couponInput)
                                    couponInput = ""
                                },
                                enabled = couponInput.trim().length >= 3 && !couponUiState.isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("coupon_screen_redeem_button")
                            ) {
                                if (couponUiState.isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Verifying Coupon...")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Redeem & Claim Diamonds")
                                }
                            }

                            couponUiState.statusMessage?.let { msg ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (couponUiState.isError) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        EmeraldSuccess.copy(alpha = 0.14f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("coupon_status_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (couponUiState.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (couponUiState.isError) MaterialTheme.colorScheme.error else EmeraldSuccess
                                        )
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (couponUiState.isError) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = onClearBanner) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss message", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Other Free Ways to Earn Diamonds
                item {
                    Futuristic3DTiltCard(accentColor = AuroraJade) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "More Free Diamond Rewards",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "72-Hour Free Diamond Chest (+${planSettings.bonus72hDiamonds} ◆)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isBonusReady) "Ready to claim now!" else "Next chest opens in ${hoursLeft}h ${minsLeft}m",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (!granted) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                return@Button
                                            }
                                        }
                                        onClaim72hBonus()
                                    },
                                    enabled = isBonusReady
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBonusReady) "Claim" else "${hoursLeft}h")
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenSettingsShare,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Nexora AI in Profile Settings (+${planSettings.shareRewardDiamonds} ◆ / day)")
                            }
                        }
                    }
                }

                // Redeemed Coupons History
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = CelestialAzure)
                            Text(
                                text = "Redeemed Coupons History (${redemptions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = onOpenUpgrade) {
                            Text("Get Plans")
                        }
                    }
                }

                if (redemptions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ConfirmationNumber,
                            title = "No Coupons Redeemed Yet",
                            subtitle = "New accounts start with ${planSettings.freeMonthlyDiamonds} Free Diamonds. Enter an active coupon code above to claim extra Diamonds."
                        )
                    }
                } else {
                    items(redemptions, key = { it.code.ifBlank { it.id } }) { item ->
                        val dateText = item.redeemedAt?.toDate()?.let { dateFormatter.format(it) } ?: "Just now"
                        Futuristic3DTiltCard(accentColor = EmeraldSuccess, cornerRadius = 18.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = EmeraldSuccess.copy(alpha = 0.14f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.padding(8.dp).size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = item.code.ifBlank { item.id },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = dateText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = DiamondGoldBright.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, DiamondGoldBright.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "+${item.diamondReward} ◆",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
