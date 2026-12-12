package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LibraryItemType
import com.example.ui.components.Futuristic3DTiltCard
import com.example.ui.components.FuturisticHudBadge
import com.example.ui.components.Hologram3DHeaderBanner
import com.example.ui.components.LiveCyberHorizonBackground
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.ui.theme.CelestialAzure
import com.example.ui.theme.DiamondGoldBright
import com.example.ui.theme.EmeraldSuccess
import com.example.utils.DocumentProcessor
import java.text.DecimalFormat
import kotlin.math.max

data class GstCalculationSummary(
    val modeIsExclusive: Boolean,
    val currency: String,
    val unitAmount: Double,
    val quantity: Int,
    val discountPercent: Double,
    val gstRate: Double,
    val grossSubtotal: Double,
    val discountAmount: Double,
    val netAmount: Double,
    val gstAmount: Double,
    val halfTaxSplit: Double,
    val totalAmount: Double
)

fun computeGstBreakdown(
    unitAmount: Double,
    quantity: Int,
    discountPercent: Double,
    gstRate: Double,
    isExclusive: Boolean,
    currency: String
): GstCalculationSummary {
    val safeUnit = max(0.0, unitAmount)
    val safeQty = max(1, quantity)
    val safeDiscountPct = discountPercent.coerceIn(0.0, 99.9)
    val safeRate = gstRate.coerceIn(0.0, 100.0)

    val grossSubtotal = safeUnit * safeQty
    val discountAmount = grossSubtotal * (safeDiscountPct / 100.0)
    val afterDiscount = (grossSubtotal - discountAmount).coerceAtLeast(0.0)

    val netAmount: Double
    val gstAmount: Double
    val totalAmount: Double
    if (isExclusive) {
        netAmount = afterDiscount
        gstAmount = netAmount * (safeRate / 100.0)
        totalAmount = netAmount + gstAmount
    } else {
        totalAmount = afterDiscount
        val divisor = 1.0 + (safeRate / 100.0)
        netAmount = if (divisor > 0.0) totalAmount / divisor else totalAmount
        gstAmount = (totalAmount - netAmount).coerceAtLeast(0.0)
    }
    return GstCalculationSummary(
        modeIsExclusive = isExclusive,
        currency = currency,
        unitAmount = safeUnit,
        quantity = safeQty,
        discountPercent = safeDiscountPct,
        gstRate = safeRate,
        grossSubtotal = grossSubtotal,
        discountAmount = discountAmount,
        netAmount = netAmount,
        gstAmount = gstAmount,
        halfTaxSplit = gstAmount / 2.0,
        totalAmount = totalAmount
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GstCalculatorScreen(
    onSaveToLibrary: (LibraryItemType, String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val formatter = remember { DecimalFormat("#,##0.00") }

    var isExclusiveMode by remember { mutableStateOf(true) }
    var amountInput by remember { mutableStateOf("1000") }
    var quantity by remember { mutableIntStateOf(1) }
    var discountInput by remember { mutableStateOf("0") }
    var gstRateInput by remember { mutableStateOf("18") }
    var selectedCurrency by remember { mutableStateOf("PKR") }
    val history = remember { mutableStateListOf<GstCalculationSummary>() }

    val currencies = listOf("PKR", "INR", "USD", "AED", "SAR", "EUR")
    val quickRates = listOf("3", "5", "12", "16", "17", "18", "25")
    val quickDiscounts = listOf("0", "5", "10", "15", "20")

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val parsedDiscount = discountInput.toDoubleOrNull() ?: 0.0
    val parsedRate = gstRateInput.toDoubleOrNull() ?: 0.0

    val summary = remember(parsedAmount, quantity, parsedDiscount, parsedRate, isExclusiveMode, selectedCurrency) {
        computeGstBreakdown(
            unitAmount = parsedAmount,
            quantity = quantity,
            discountPercent = parsedDiscount,
            gstRate = parsedRate,
            isExclusive = isExclusiveMode,
            currency = selectedCurrency
        )
    }

    fun formatMoney(value: Double): String = "${summary.currency} ${formatter.format(value)}"

    fun buildInvoiceText(s: GstCalculationSummary): String = buildString {
        appendLine("Nexora AI • GST Tax Invoice Breakdown")
        appendLine("Mode: ${if (s.modeIsExclusive) "Add GST (Exclusive)" else "Remove GST (Inclusive)"}")
        appendLine("Unit Price: ${s.currency} ${formatter.format(s.unitAmount)} x ${s.quantity}")
        if (s.discountPercent > 0.0) {
            appendLine("Subtotal: ${s.currency} ${formatter.format(s.grossSubtotal)}")
            appendLine("Discount (${formatter.format(s.discountPercent)}%): -${s.currency} ${formatter.format(s.discountAmount)}")
        }
        appendLine("Net / Taxable Amount: ${s.currency} ${formatter.format(s.netAmount)}")
        appendLine("GST (${formatter.format(s.gstRate)}%): ${s.currency} ${formatter.format(s.gstAmount)}")
        appendLine("50/50 Split: ${s.currency} ${formatter.format(s.halfTaxSplit)} + ${s.currency} ${formatter.format(s.halfTaxSplit)}")
        appendLine("Final Total Amount: ${s.currency} ${formatter.format(s.totalAmount)}")
    }.trim()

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
                        badge = "FREE UTILITY • 0 ◆",
                        title = "Smart GST Calculator",
                        subtitle = "Calculate exclusive or inclusive GST, discounts, quantities, and instant invoice summaries offline.",
                        accentColor = EmeraldSuccess,
                        steps = listOf("Pick Add/Remove GST", "Set Rate & Qty", "Copy or Save Invoice"),
                        orbSize = 62.dp
                    )
                }

                // Mode & Currency Card
                item {
                    Futuristic3DTiltCard(accentColor = AuroraCyan) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Calculation Mode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = isExclusiveMode,
                                    onClick = { isExclusiveMode = true },
                                    label = { Text("+ Add GST (Exclusive)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("gst_mode_add")
                                )
                                FilterChip(
                                    selected = !isExclusiveMode,
                                    onClick = { isExclusiveMode = false },
                                    label = { Text("- Remove GST (Inclusive)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("gst_mode_remove")
                                )
                            }

                            Text(
                                text = "Currency",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                currencies.forEach { cur ->
                                    FilterChip(
                                        selected = selectedCurrency == cur,
                                        onClick = { selectedCurrency = cur },
                                        label = { Text(cur) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Inputs Card
                item {
                    Futuristic3DTiltCard(accentColor = CelestialAzure) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '.' }
                                    if (filtered.count { it == '.' } <= 1 && filtered.length <= 14) {
                                        amountInput = filtered
                                    }
                                },
                                label = {
                                    Text(if (isExclusiveMode) "Base / Net Amount ($selectedCurrency)" else "Total / MRP Amount ($selectedCurrency)")
                                },
                                placeholder = { Text("Enter amount") },
                                leadingIcon = { Icon(Icons.Rounded.Calculate, contentDescription = null) },
                                trailingIcon = {
                                    if (amountInput.isNotEmpty()) {
                                        IconButton(onClick = { amountInput = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear amount")
                                        }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gst_amount_input")
                            )

                            // Quantity & Discount Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "Quantity",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            IconButton(
                                                onClick = { if (quantity > 1) quantity-- },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                                            }
                                            Text(
                                                text = "$quantity",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(
                                                onClick = { if (quantity < 9999) quantity++ },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = discountInput,
                                    onValueChange = { raw ->
                                        val filtered = raw.filter { it.isDigit() || it == '.' }
                                        if (filtered.count { it == '.' } <= 1 && filtered.length <= 5) {
                                            discountInput = filtered
                                        }
                                    },
                                    label = { Text("Discount %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("gst_discount_input")
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickDiscounts.forEach { d ->
                                    FilterChip(
                                        selected = discountInput == d,
                                        onClick = { discountInput = d },
                                        label = { Text(if (d == "0") "No Disc" else "$d% Off") }
                                    )
                                }
                            }

                            Text(
                                text = "GST Tax Rate (%)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                quickRates.forEach { rate ->
                                    FilterChip(
                                        selected = gstRateInput == rate,
                                        onClick = { gstRateInput = rate },
                                        label = { Text("$rate%") },
                                        modifier = Modifier.testTag("gst_rate_chip_$rate")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = gstRateInput,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '.' }
                                    if (filtered.count { it == '.' } <= 1 && filtered.length <= 5) {
                                        gstRateInput = filtered
                                    }
                                },
                                label = { Text("Custom GST Rate (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gst_rate_input")
                            )
                        }
                    }
                }

                // Live Results Card
                item {
                    Futuristic3DTiltCard(accentColor = EmeraldSuccess, cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FuturisticHudBadge(
                                    text = if (isExclusiveMode) "GST ADDED" else "GST EXTRACTED",
                                    icon = Icons.Rounded.Calculate,
                                    accentColor = EmeraldSuccess
                                )
                                TextButton(
                                    onClick = {
                                        amountInput = "1000"
                                        quantity = 1
                                        discountInput = "0"
                                        gstRateInput = "18"
                                        isExclusiveMode = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset")
                                }
                            }

                            Text(
                                text = "Final Total Amount",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(summary.totalAmount),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldSuccess,
                                modifier = Modifier.testTag("gst_total_result")
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                            GstBreakdownRow("Gross ($quantity x ${formatMoney(summary.unitAmount)})", formatMoney(summary.grossSubtotal))
                            if (summary.discountAmount > 0.0) {
                                GstBreakdownRow("Discount (${formatter.format(summary.discountPercent)}%)", "- ${formatMoney(summary.discountAmount)}")
                            }
                            GstBreakdownRow("Net / Taxable Amount", formatMoney(summary.netAmount), highlight = !isExclusiveMode)
                            GstBreakdownRow(
                                "GST Tax (${formatter.format(summary.gstRate)}%)",
                                formatMoney(summary.gstAmount),
                                highlight = true
                            )
                            GstBreakdownRow(
                                "50/50 Tax Split",
                                "${formatMoney(summary.halfTaxSplit)} + ${formatMoney(summary.halfTaxSplit)}"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(buildInvoiceText(summary)))
                                        onNotify("GST breakdown copied!")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                OutlinedButton(
                                    onClick = {
                                        DocumentProcessor.shareText(
                                            context,
                                            "GST Invoice (${formatter.format(summary.gstRate)}%)",
                                            buildInvoiceText(summary)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (summary.grossSubtotal > 0.0) {
                                            history.add(0, summary)
                                            if (history.size > 12) history.removeAt(history.lastIndex)
                                            onNotify("Added to session GST history")
                                        }
                                    },
                                    enabled = summary.grossSubtotal > 0.0,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Log", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = {
                                        if (summary.grossSubtotal > 0.0) {
                                            history.add(0, summary)
                                            if (history.size > 12) history.removeAt(history.lastIndex)
                                        }
                                        val modeTag = if (summary.modeIsExclusive) "Add GST" else "Remove GST"
                                        onSaveToLibrary(
                                            LibraryItemType.DOCUMENT,
                                            "GST ($modeTag ${formatter.format(summary.gstRate)}%): ${formatMoney(summary.totalAmount)}",
                                            buildInvoiceText(summary)
                                        )
                                    },
                                    enabled = summary.grossSubtotal > 0.0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("gst_save_library_button")
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                if (history.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Calculations (${history.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { history.clear() }) {
                                Text("Clear")
                            }
                        }
                    }

                    items(history) { entry ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, AuroraJade.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    isExclusiveMode = entry.modeIsExclusive
                                    selectedCurrency = entry.currency
                                    amountInput = entry.unitAmount.toString().removeSuffix(".0")
                                    quantity = entry.quantity
                                    discountInput = entry.discountPercent.toString().removeSuffix(".0")
                                    gstRateInput = entry.gstRate.toString().removeSuffix(".0")
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (entry.modeIsExclusive) "+" else "-"} ${formatter.format(entry.gstRate)}% GST • Qty ${entry.quantity}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Net: ${entry.currency} ${formatter.format(entry.netAmount)} • Tax: ${entry.currency} ${formatter.format(entry.gstAmount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = DiamondGoldBright.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${entry.currency} ${formatter.format(entry.totalAmount)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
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

@Composable
private fun GstBreakdownRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlight) AuroraCyan else MaterialTheme.colorScheme.onSurface
        )
    }
}
