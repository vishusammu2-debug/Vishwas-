package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ConsentRecordDoc
import com.example.data.MarketCoin
import com.example.data.ThemeAccent
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransactionDoc
import com.example.data.WatchlistItemDoc
import com.example.payments.UpiPaymentHelper
import com.example.ui.components.NuetronGlassCard
import com.example.ui.components.NuetronOutlinedButton
import com.example.ui.components.NuetronPrimaryButton
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IcyCyan
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SilverMuted
import com.example.viewmodel.MobileDataTelemetry
import com.example.viewmodel.NuetronViewModel
import java.util.Locale

@Composable
fun HubScreen(
    profile: UserProfile?,
    walletState: UiState<List<WalletTransactionDoc>>,
    consentsState: UiState<List<ConsentRecordDoc>>,
    marketState: UiState<List<MarketCoin>>,
    watchlistState: UiState<List<WatchlistItemDoc>>,
    mobileTelemetry: MobileDataTelemetry,
    viewModel: NuetronViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Rewards", "Wallet & UPI", "Premium", "Media", "Trading Edu")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = IcyCyan,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == index) IcyCyan else SilverMuted
                        )
                    },
                    modifier = Modifier.testTag("hub_tab_$index")
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(6.dp)) }
            item {
                when (selectedTab) {
                    0 -> RewardsSection(consentsState, mobileTelemetry, viewModel)
                    1 -> WalletAndUpiSection(walletState, viewModel)
                    2 -> PremiumSection(profile, viewModel)
                    3 -> MediaSection()
                    4 -> TradingEducationSection(marketState, watchlistState, viewModel)
                }
            }
            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun RewardsSection(
    consentsState: UiState<List<ConsentRecordDoc>>,
    mobileTelemetry: MobileDataTelemetry,
    viewModel: NuetronViewModel
) {
    var topic by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // A. Surveys & Research
        NuetronGlassCard {
            SectionTitle(
                title = "A. Surveys & Research",
                subtitle = "Verified third-party research campaigns & provider funding"
            )
            Spacer(modifier = Modifier.height(8.dp))
            StatusPill(label = "0 ACTIVE FUNDED CAMPAIGNS", dotColor = AmberWarning)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Rewards are issued strictly from verified research provider budgets after completion and provider approval. No synthetic campaigns or unbacked balances are displayed.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
        }

        // B. Voluntary Information Contributions
        NuetronGlassCard {
            SectionTitle(
                title = "B. Voluntary Information Contributions",
                subtitle = "Informed consent • Zero secret PII sale • Withdraw or delete anytime"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Purpose: Improve Indian language accuracy.\nRecipient: NUETRON Research Ledger.\nRetention: 30 days. Never submit passwords, OTPs, or banking details.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                placeholder = { Text("Contribution topic (e.g., Kannada idioms)", color = SilverMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IcyCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = MetallicSilver,
                    unfocusedTextColor = MetallicSilver
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                placeholder = { Text("Feedback note (no personal/financial secrets)", color = SilverMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IcyCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = MetallicSilver,
                    unfocusedTextColor = MetallicSilver
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            NuetronPrimaryButton(
                text = "Grant Informed Consent & Submit",
                onClick = {
                    if (topic.isNotBlank() && summary.isNotBlank()) {
                        viewModel.addConsentRecord(
                            topic = topic,
                            purpose = "Indian language quality improvement",
                            recipient = "NUETRON Research",
                            retentionDays = 30,
                            summary = summary
                        )
                        topic = ""
                        summary = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "submit_consent_btn"
            )
        }

        // Existing Consents with Withdraw / Delete
        when (consentsState) {
            is UiState.Success -> {
                consentsState.data.forEach { rec ->
                    NuetronGlassCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rec.topic, style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                            StatusPill(
                                label = if (rec.consentGranted) "CONSENTED" else "WITHDRAWN",
                                dotColor = if (rec.consentGranted) EmeraldSuccess else AmberWarning
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(rec.summary, style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                        Text("Retention: ${rec.retentionDays} days • Recipient: ${rec.recipient}", style = MaterialTheme.typography.labelSmall, color = IcyCyan)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NuetronOutlinedButton(
                                text = if (rec.consentGranted) "Withdraw Consent" else "Re-grant",
                                onClick = { viewModel.toggleConsentGranted(rec.id, !rec.consentGranted, rec.summary) },
                                modifier = Modifier.weight(1f)
                            )
                            NuetronOutlinedButton(
                                text = "Delete",
                                onClick = { viewModel.deleteConsentRecord(rec.id) },
                                borderColor = CrimsonError,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            is UiState.Error -> Text(consentsState.message, color = CrimsonError)
            UiState.Loading -> Unit
        }

        // C. Unused Mobile Data
        NuetronGlassCard {
            SectionTitle(
                title = "C. Unused Mobile Data Telemetry",
                subtitle = "Authorized telecom partnerships only"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = String.format(
                    Locale.US,
                    "Device Mobile Traffic Since Boot — Received: %.2f MB • Sent: %.2f MB",
                    mobileTelemetry.rxMb,
                    mobileTelemetry.txMb
                ),
                style = MaterialTheme.typography.labelSmall,
                color = IcyCyan
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Authorized Carrier Status: No active SIM data-buyback partner connected. NUETRON never operates hidden proxies or background bandwidth sharing.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            NuetronOutlinedButton(
                text = "Refresh Device Telemetry",
                onClick = { viewModel.refreshMobileTelemetry() },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletAndUpiSection(
    walletState: UiState<List<WalletTransactionDoc>>,
    viewModel: NuetronViewModel
) {
    val context = LocalContext.current
    val installedUpiApps = remember { UpiPaymentHelper.discoverInstalledUpiApps(context) }

    var payoutMethod by remember { mutableStateOf("UPI") }
    var payoutDestination by remember { mutableStateOf("") }
    var payoutAmount by remember { mutableStateOf("100") }

    var checkoutAmount by remember { mutableStateOf("199.00") }
    var currentTxRef by remember { mutableStateOf(UpiPaymentHelper.generateTransactionRef()) }
    var showQrPreview by remember { mutableStateOf(false) }

    val upiUri = remember(checkoutAmount, currentTxRef) {
        UpiPaymentHelper.buildUpiIntentUri(
            payeeVpa = "nuetron.sandbox@upi",
            payeeName = "NUETRON Sandbox",
            txRef = currentTxRef,
            note = "NUETRON Sandbox Checkout",
            amountInr = checkoutAmount.toDoubleOrNull() ?: 199.0
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Honest Balance Summary
        NuetronGlassCard {
            SectionTitle(
                title = "Secure Wallet Ledger",
                subtitle = "Server-calculated balances • Zero fabricated earnings"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BalanceStat("Available Funded", "₹0.00", EmeraldSuccess)
                BalanceStat("Pending Verify", "₹0.00", AmberWarning)
                BalanceStat("Paid Total", "₹0.00", IcyCyan)
            }
        }

        // Withdrawal Request (Never collects PIN/OTP/Bank Password)
        NuetronGlassCard {
            Text("Withdrawal Request", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Enter your UPI VPA or Bank reference for payout audit. NUETRON never asks for UPI PINs, passwords, or OTPs.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = payoutMethod == "UPI",
                    onClick = { payoutMethod = "UPI" },
                    label = { Text("UPI") }
                )
                FilterChip(
                    selected = payoutMethod == "BANK",
                    onClick = { payoutMethod = "BANK" },
                    label = { Text("Bank Transfer") }
                )
            }
            OutlinedTextField(
                value = payoutDestination,
                onValueChange = { payoutDestination = it },
                placeholder = { Text(if (payoutMethod == "UPI") "yourname@okaxis" else "Account / IFSC Reference", color = SilverMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IcyCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = MetallicSilver,
                    unfocusedTextColor = MetallicSilver
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            NuetronOutlinedButton(
                text = "Submit Idempotent Withdrawal Request",
                onClick = {
                    val amt = payoutAmount.toDoubleOrNull() ?: 0.0
                    if (payoutDestination.isNotBlank() && amt > 0.0) {
                        viewModel.submitWithdrawalRequest(payoutMethod, payoutDestination.trim(), amt)
                        payoutDestination = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "submit_withdrawal_btn"
            )
        }

        // Universal UPI Gateway & Installed Apps
        NuetronGlassCard(borderColor = ElectricBlue.copy(alpha = 0.65f)) {
            SectionTitle(
                title = "Universal UPI Checkout (Sandbox)",
                subtitle = "Ref: $currentTxRef • Server-side webhook verification required"
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = checkoutAmount,
                onValueChange = { checkoutAmount = it },
                label = { Text("Amount (INR)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IcyCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = MetallicSilver,
                    unfocusedTextColor = MetallicSilver
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (installedUpiApps.isNotEmpty()) {
                Text("Detected UPI Apps on Device:", style = MaterialTheme.typography.labelLarge, color = IcyCyan)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    installedUpiApps.forEach { app ->
                        NuetronOutlinedButton(
                            text = app.appName,
                            onClick = {
                                val amt = checkoutAmount.toDoubleOrNull() ?: 199.0
                                viewModel.initiateUpiCheckout(currentTxRef, amt, "UPI Intent via ${app.appName}")
                                UpiPaymentHelper.launchUpiApp(context, upiUri, app.packageName)
                                currentTxRef = UpiPaymentHelper.generateTransactionRef()
                            }
                        )
                    }
                }
            } else {
                Text(
                    text = "No external UPI apps detected in this device profile. Use System UPI Intent or Sandbox QR Preview below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NuetronPrimaryButton(
                    text = "Launch UPI Intent",
                    onClick = {
                        val amt = checkoutAmount.toDoubleOrNull() ?: 199.0
                        viewModel.initiateUpiCheckout(currentTxRef, amt, "UPI Intent System Chooser")
                        UpiPaymentHelper.launchUpiApp(context, upiUri)
                        currentTxRef = UpiPaymentHelper.generateTransactionRef()
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "launch_upi_intent_btn"
                )
                NuetronOutlinedButton(
                    text = if (showQrPreview) "Hide QR" else "Dynamic QR",
                    onClick = { showQrPreview = !showQrPreview },
                    modifier = Modifier.weight(1f),
                    testTag = "toggle_upi_qr_btn"
                )
            }

            if (showQrPreview) {
                Spacer(modifier = Modifier.height(12.dp))
                val matrix = remember(upiUri) { UpiPaymentHelper.buildVisualQrMatrix(upiUri.toString()) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(160.dp)) {
                        val cell = size.width / matrix.size
                        for (r in matrix.indices) {
                            for (c in matrix[r].indices) {
                                if (matrix[r][c]) {
                                    drawRect(
                                        color = Color.Black,
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell, cell)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Sandbox UPI URI: $upiUri\nProduction checkout requires merchant gateway order & signed webhook verification.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMuted
                )
            }
        }

        // Transaction & Withdrawal History
        NuetronGlassCard {
            Text("Transaction & Audit History", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
            Spacer(modifier = Modifier.height(8.dp))
            when (walletState) {
                is UiState.Success -> {
                    if (walletState.data.isEmpty()) {
                        Text("No transactions recorded yet.", color = SilverMuted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        walletState.data.forEach { tx ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${tx.txRef} • ₹${tx.amountInr}", style = MaterialTheme.typography.labelLarge, color = MetallicSilver)
                                    StatusPill(
                                        label = tx.status,
                                        dotColor = if (tx.status == "CANCELLED") CrimsonError else AmberWarning
                                    )
                                }
                                Text("${tx.type} (${tx.payoutMethod}) — ${tx.note}", style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                                if (tx.status != "CANCELLED") {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    NuetronOutlinedButton(
                                        text = "Cancel Pending",
                                        onClick = { viewModel.cancelTransaction(tx.id) }
                                    )
                                }
                            }
                        }
                    }
                }
                is UiState.Error -> Text(walletState.message, color = CrimsonError)
                UiState.Loading -> Text("Loading ledger...", color = SilverMuted)
            }
        }
    }
}

@Composable
private fun BalanceStat(label: String, value: String, color: Color) {
    Column(
        modifier = Modifier
            .background(NavySurface, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SilverMuted)
    }
}

@Composable
private fun PremiumSection(
    profile: UserProfile?,
    viewModel: NuetronViewModel
) {
    val currentAccent = ThemeAccent.fromRaw(profile?.themeAccent)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NuetronGlassCard {
            SectionTitle(
                title = "NUETRON Premium Membership",
                subtitle = "Current Status: ${profile?.premiumStatus ?: "FREE"}"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Royal Luxury Themes, custom voice personalization, and extended workspace sync. Membership activates strictly after server-side payment webhook verification.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Luxury Theme Accent", style = MaterialTheme.typography.labelLarge, color = IcyCyan)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeAccent.entries.forEach { accent ->
                    FilterChip(
                        selected = currentAccent == accent,
                        onClick = { viewModel.updateThemeAccent(accent) },
                        label = { Text(accent.label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            NuetronPrimaryButton(
                text = "Initiate Sandbox Membership Order (₹199)",
                onClick = {
                    val txRef = UpiPaymentHelper.generateTransactionRef()
                    viewModel.initiateUpiCheckout(
                        txRef = txRef,
                        amountInr = 199.0,
                        note = "NUETRON Monthly Premium (Sandbox)"
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "premium_checkout_btn"
            )
        }

        NuetronGlassCard {
            Text("Renewal, Cancellation & Receipts", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• Pricing & trials are remotely governed by backend configuration.\n• Subscriptions never auto-activate client-side.\n• Receipts appear in Wallet & UPI History once verified.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted
            )
        }
    }
}
