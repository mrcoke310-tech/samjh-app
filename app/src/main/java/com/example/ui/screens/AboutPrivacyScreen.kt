package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.model.AiFeatureKey
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.Hologram3DHeaderBanner
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.components.SamajhSubTopBar
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.ui.theme.CelestialAzure
import com.example.ui.theme.DiamondGoldBright
import com.example.ui.theme.EmeraldSuccess

@Composable
fun AboutPrivacyScreen(
    onBack: () -> Unit,
    onOpenReportProblem: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current

    Scaffold(
        topBar = {
            SamajhSubTopBar(
                title = strings.featAboutPrivacy,
                subtitle = "Nexora AI Transparency, Security & Privacy Policy",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LiveCyberHorizonBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Hologram3DHeaderBanner(
                        badge = "NEXORA AI • v2.0",
                        title = "About Nexora AI & Privacy Policy",
                        subtitle = "Clear, user-first privacy practices, transparent Diamond pricing, and secure cloud storage.",
                        accentColor = AuroraCyan,
                        steps = listOf("Encrypted Cloud Sync", "Full Data Control", "Transparent Diamonds"),
                        orbSize = 66.dp
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Rounded.Info,
                        title = "About Nexora AI",
                        accentColor = AuroraCyan,
                        paragraphs = listOf(
                            "Nexora AI is an all-in-one productivity, learning, and everyday AI assistant built for English, Urdu, and Roman Urdu speakers.",
                            "Every screen guides you step by step — from document and PDF scanning to interactive quizzes, code debugging, voice chat, daily planning, and smart reminders."
                        )
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Rounded.Diamond,
                        title = "How Nexora Diamonds (◆) Work",
                        accentColor = DiamondGoldBright,
                        paragraphs = listOf(
                            "Every new Google account starts with 60 Free Diamonds (◆ 60). Every plan (Free, Pro, and Premium) uses Nexora Diamonds (◆) plus a generous daily safety cap so heavy tasks and quick questions are balanced fairly:",
                            AiFeatureKey.entries.joinToString("\n") { "• ${it.label}: ${it.diamondCost} Diamonds" },
                            "Earn extra free Diamonds by opening the 72-Hour Free Diamond Chest, sharing Nexora AI from your Profile/Settings (once per day), or redeeming promotional Coupon Codes in the Coupons tab."
                        )
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Rounded.Security,
                        title = "Data We Store & How We Protect It",
                        accentColor = EmeraldSuccess,
                        paragraphs = listOf(
                            "1. Account Info: When you sign in with Google, we store your UID, name, email, and avatar URL to keep your workspace private and synced.",
                            "2. Your Creations: Chats, tasks, reminders, saved library notes, and uploaded payment receipts are stored privately under your account using strict Firebase Security Rules.",
                            "3. Documents & Images: Selected photos and PDFs are analyzed securely for your request. We never sell your personal files or show third-party ads."
                        )
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Rounded.Lock,
                        title = "Permissions We Request",
                        accentColor = CelestialAzure,
                        paragraphs = listOf(
                            "• Microphone (Optional): Used only when you tap the Voice AI orb to speak.",
                            "• Notifications (Optional): Used strictly for your Smart Reminders and 72-Hour Free Diamond Chest alerts.",
                            "• Photo & Document Picker: Uses Android's zero-permission system picker so we only see the exact file or photo you choose."
                        )
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "Your Control & Account Deletion",
                        accentColor = AuroraJade,
                        paragraphs = listOf(
                            "You own your data. At any time, open Profile -> Delete Account to permanently wipe your chats, tasks, reminders, saved library items, and user record.",
                            "For support or bug reports, tap 'Report a Problem' below or inside your Profile screen."
                        )
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { onOpenReportProblem("") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_report_problem_button")
                    ) {
                        Icon(
                            Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(strings.reportProblem)
                    }
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Policy, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Effective Date: 2026 • Nexora AI Mobile Suite",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    title: String,
    accentColor: androidx.compose.ui.graphics.Color,
    paragraphs: List<String>
) {
    Futuristic3DTiltCard(accentColor = accentColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            paragraphs.forEach { para ->
                Text(
                    text = para,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
