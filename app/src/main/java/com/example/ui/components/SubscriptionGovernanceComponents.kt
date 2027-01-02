// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.data.local.LimitPeriodType
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.data.repository.SubscriptionDurationInput
import com.example.data.repository.addDurationToEpoch
import com.example.data.repository.calculateSubscriptionRateEstimate
import com.example.data.repository.computeDurationDays
import com.example.util.Formatters

internal fun formatWhatsAppDigits(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return when {
        digits.isBlank() -> ""
        digits.startsWith("0") && digits.length == 11 -> "234" + digits.drop(1)
        else -> digits
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerPaymentAndRatesCard(
    config: SubscriptionPaymentConfig,
    session: UserSession? = null,
    nowEpoch: Long = System.currentTimeMillis(),
    defaultExpandedCalculator: Boolean = false,
    onRefreshSettings: (() -> Unit)? = null,
    onEditOwnerSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    var showCalculator by remember { mutableStateOf(defaultExpandedCalculator) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("owner_payment_and_rates_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Owner Payment, Support & Rates",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val updatedLabel = if (config.updatedAtEpoch > 0L) {
                            " • Updated ${Formatters.formatDate(config.updatedAtEpoch)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "Official subscription fees, bank account & step-by-step guide$updatedLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onEditOwnerSettings != null) {
                        TextButton(
                            onClick = onEditOwnerSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_owner_settings_shortcut_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                    }
                    if (onRefreshSettings != null) {
                        IconButton(
                            onClick = onRefreshSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_owner_payment_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh owner payment info and rates",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (copiedLabel != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$copiedLabel copied to clipboard.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (session != null && !session.isAdmin && (session.customPlanPriceNgn != null || session.adminNotes.isNotBlank())) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscriber_owner_terms_box")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Your Assigned Plan Details",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        session.customPlanPriceNgn?.let { customFee ->
                            Text(
                                text = "Agreed Package Fee: ${Formatters.formatNaira(customFee)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (session.adminNotes.isNotBlank()) {
                            Text(
                                text = "Owner Note: ${session.adminNotes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (!config.hasAnyPublicInfo()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (onEditOwnerSettings != null) {
                            "No Owner contact, bank account, instructions, or rates published yet. Tap Edit or open the Owner & Rates tab to configure them."
                        } else {
                            "Owner contact, bank account, and rate details have not been published yet. Tap the refresh icon when online to fetch updates."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                // Contact Numbers (Phone + WhatsApp)
                if (config.hasContactInfo()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Owner Contact & WhatsApp",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (config.ownerContactPhone.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Call,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text("Call Phone", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(config.ownerContactPhone, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(config.ownerContactPhone))
                                                copiedLabel = "Owner phone number"
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("copy_owner_phone_btn")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy owner phone")
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                val safeTel = com.example.util.SafeGuards.buildSafeTelUri(config.ownerContactPhone)
                                                if (safeTel != null) {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(safeTel)))
                                                    }
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("owner_call_btn")
                                        ) {
                                            Text("Call")
                                        }
                                    }
                                }
                            }
                        }

                        if (config.ownerWhatsAppNumber.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Forum,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text("WhatsApp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(config.ownerWhatsAppNumber, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(config.ownerWhatsAppNumber))
                                                copiedLabel = "Owner WhatsApp number"
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("copy_owner_whatsapp_btn")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy WhatsApp number")
                                        }
                                        Button(
                                            onClick = {
                                                val safeUrl = com.example.util.SafeGuards.buildSafeWhatsAppUrl(config.ownerWhatsAppNumber)
                                                if (safeUrl != null) {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                                    }
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("owner_whatsapp_btn")
                                        ) {
                                            Text("WhatsApp")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bank Account Card
                if (config.hasBankInfo()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_bank_details_box")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Subscription Payment Bank Account",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (config.ownerBankName.isNotBlank()) {
                                    Text(
                                        text = "Bank: ${config.ownerBankName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (config.ownerAccountNumber.isNotBlank()) {
                                    Text(
                                        text = config.ownerAccountNumber,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (config.ownerAccountName.isNotBlank()) {
                                    Text(
                                        text = "Account Name: ${config.ownerAccountName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (config.ownerAccountNumber.isNotBlank()) {
                                FilledTonalButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(config.ownerAccountNumber))
                                        copiedLabel = "Account number (${config.ownerAccountNumber})"
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("copy_owner_account_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }

                // Owner Step-by-Step Instructions
                if (config.ownerPaymentInstructions.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_payment_instructions_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Checklist,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Step-by-Step Payment & Renewal Guide",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = config.ownerPaymentInstructions,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            // Published Subscription Rates Schedule (always visible so users can inspect exact per-day / per-vertical / per-quote rates)
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subscription Rate Schedule",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { showCalculator = !showCalculator },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_rate_calculator_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (showCalculator) "Hide Calculator" else "Check Plan Cost")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val timeRateLabel = "Per ${config.rateTimeUnit.shortDisplay(config.rateTimeCustomDays)}"
                    val timeRateAmount = config.effectiveTimeUnitAmountNgn()
                    RateMetricPill(
                        label = timeRateLabel,
                        value = if (timeRateAmount > 0.0) Formatters.formatNaira(timeRateAmount) else "Not set",
                        testTag = "rate_display_day"
                    )
                    RateMetricPill(
                        label = "Per Vertical",
                        value = if (config.ratePerVerticalNgn > 0.0) Formatters.formatNaira(config.ratePerVerticalNgn) else "Not set",
                        testTag = "rate_display_vertical"
                    )
                    val packQty = if (config.quotesPerRateUnit <= 1) "Per Quote" else "Per ${config.quotesPerRateUnit} Quotes"
                    val packLabel = "$packQty (${config.rateQuotePeriod.shortChipLabel(config.rateQuoteCustomDays)})"
                    RateMetricPill(
                        label = packLabel,
                        value = if (config.ratePerQuoteNgn > 0.0) Formatters.formatNaira(config.ratePerQuoteNgn) else "Not set",
                        testTag = "rate_display_quote"
                    )
                }

                AnimatedVisibility(visible = showCalculator) {
                    SubscriptionRateCheckerPanel(
                        config = config,
                        initialVerticals = session?.enabledTrades()?.size ?: 1,
                        initialMaxQuotes = session?.maxQuotes ?: 25,
                        initialQuotePeriod = session?.quoteLimitPeriod ?: config.rateQuotePeriod,
                        initialQuoteCustomDays = session?.quoteLimitCustomDays ?: config.rateQuoteCustomDays,
                        nowEpoch = nowEpoch
                    )
                }
            }
        }
    }
}

@Composable
private fun RateMetricPill(
    label: String,
    value: String,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionRateCheckerPanel(
    config: SubscriptionPaymentConfig,
    initialVerticals: Int = 1,
    initialMaxQuotes: Int = 25,
    initialQuotePeriod: LimitPeriodType = config.rateQuotePeriod,
    initialQuoteCustomDays: Int = config.rateQuoteCustomDays,
    nowEpoch: Long = System.currentTimeMillis()
) {
    var years by remember { mutableIntStateOf(0) }
    var months by remember { mutableIntStateOf(1) }
    var weeks by remember { mutableIntStateOf(0) }
    var days by remember { mutableIntStateOf(0) }
    val maxTradeCount = com.example.domain.model.TradeType.entries.size
    var verticalCount by remember(initialVerticals) { mutableIntStateOf(initialVerticals.coerceIn(1, maxTradeCount)) }
    var unlimitedQuotes by remember(initialMaxQuotes) { mutableStateOf(initialMaxQuotes < 0) }
    var quotesCount by remember(initialMaxQuotes) {
        mutableIntStateOf(if (initialMaxQuotes > 0) initialMaxQuotes else 25)
    }
    var quotePeriod by remember(initialQuotePeriod) { mutableStateOf(initialQuotePeriod) }
    var quoteCustomDays by remember(initialQuoteCustomDays) {
        mutableIntStateOf(initialQuoteCustomDays.coerceIn(1, 3650))
    }

    val targetEpoch = remember(nowEpoch, years, months, weeks, days) {
        addDurationToEpoch(nowEpoch, years = years, months = months, weeks = weeks, days = days)
    }
    val totalDays = remember(nowEpoch, targetEpoch) {
        computeDurationDays(nowEpoch, targetEpoch)
    }
    val estimate = remember(config, totalDays, verticalCount, unlimitedQuotes, quotesCount, quotePeriod, quoteCustomDays) {
        calculateSubscriptionRateEstimate(
            config = config,
            durationDays = totalDays,
            verticalCount = verticalCount,
            maxQuotes = if (unlimitedQuotes) -1 else quotesCount,
            quoteLimitPeriod = quotePeriod,
            quoteLimitCustomDays = quoteCustomDays
        )
    }
    val durationSummary = SubscriptionDurationInput(years, months, weeks, days).formattedLabel()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rate_checker_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Plan Fee & Limit Checker",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Combine Years, Months, Weeks & Days with verticals and quote quota cadence to check your renewal fee:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            DurationUnitsGrid(
                years = years,
                months = months,
                weeks = weeks,
                days = days,
                onChanged = { y, m, w, d ->
                    years = y
                    months = m
                    weeks = w
                    days = d
                },
                testTagPrefix = "checker_dur"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallDigitInputField(
                    label = "Verticals (1–$maxTradeCount)",
                    value = verticalCount,
                    onValueChange = { verticalCount = it.coerceIn(1, maxTradeCount) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("checker_verticals_input")
                )
                if (!unlimitedQuotes) {
                    SmallDigitInputField(
                        label = "Quotes Limit",
                        value = quotesCount,
                        onValueChange = { quotesCount = it.coerceAtLeast(0) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checker_quotes_input")
                    )
                }
                FilterChip(
                    selected = unlimitedQuotes,
                    onClick = { unlimitedQuotes = !unlimitedQuotes },
                    label = { Text("Unlimited") },
                    modifier = Modifier.testTag("checker_unlimited_quotes_chip")
                )
            }

            if (!unlimitedQuotes) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quote Quota Period",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LimitPeriodType.entries.forEach { period ->
                            FilterChip(
                                selected = quotePeriod == period,
                                onClick = { quotePeriod = period },
                                label = { Text(period.shortLabel) },
                                modifier = Modifier.testTag("checker_quote_period_${period.name.lowercase()}")
                            )
                        }
                    }
                    if (quotePeriod == LimitPeriodType.CUSTOM_DAYS) {
                        SmallDigitInputField(
                            label = "Custom Period Days (1–3650)",
                            value = quoteCustomDays,
                            onValueChange = { quoteCustomDays = it.coerceIn(1, 3650) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checker_quote_custom_days_input")
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$durationSummary (${estimate.durationDays} days • Ends ${Formatters.formatDate(targetEpoch)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Days (${estimate.durationDays}d): ${Formatters.formatNaira(estimate.daysCostNgn)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Verticals (${estimate.verticalCount}): ${Formatters.formatNaira(estimate.verticalsCostNgn)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (estimate.hasUnlimitedQuotes) {
                            "Quotes (Unlimited): ${Formatters.formatNaira(estimate.quotesCostNgn)}"
                        } else {
                            "Quotes (${estimate.maxQuotes} ${quotePeriod.displaySuffix(quoteCustomDays)} • ${estimate.quotePackCount} pack(s)): ${Formatters.formatNaira(estimate.quotesCostNgn)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimated Renewal Total",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Formatters.formatNaira(estimate.totalEstimatedNgn),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("checker_total_fee_text")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlexibleDurationBuilderPanel(
    selectedEndEpoch: Long,
    currentSavedEndEpoch: Long = selectedEndEpoch,
    nowEpoch: Long = System.currentTimeMillis(),
    showApplyFromToggle: Boolean = false,
    onEndEpochChange: (Long) -> Unit,
    testTagPrefix: String = "sub_dur"
) {
    var years by remember { mutableIntStateOf(0) }
    var months by remember { mutableIntStateOf(0) }
    var weeks by remember { mutableIntStateOf(0) }
    var days by remember { mutableIntStateOf(0) }
    var extendFromCurrent by remember { mutableStateOf(showApplyFromToggle && currentSavedEndEpoch > nowEpoch) }

    fun applyCombined(y: Int, m: Int, w: Int, d: Int, fromCurrent: Boolean) {
        if (y <= 0 && m <= 0 && w <= 0 && d <= 0) return
        val base = if (showApplyFromToggle && fromCurrent) {
            maxOf(currentSavedEndEpoch, nowEpoch)
        } else {
            nowEpoch
        }
        onEndEpochChange(addDurationToEpoch(base, years = y, months = m, weeks = w, days = d))
    }

    val durationInput = SubscriptionDurationInput(years, months, weeks, days)
    val previewBase = if (showApplyFromToggle && extendFromCurrent) maxOf(currentSavedEndEpoch, nowEpoch) else nowEpoch
    val totalComputedDays = computeDurationDays(previewBase, selectedEndEpoch)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_panel")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Flexible Duration (Combine Years, Months, Weeks & Days)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            if (showApplyFromToggle) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = !extendFromCurrent,
                        onClick = {
                            extendFromCurrent = false
                            applyCombined(years, months, weeks, days, fromCurrent = false)
                        },
                        label = { Text("From Today", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_base_today")
                    )
                    FilterChip(
                        selected = extendFromCurrent,
                        onClick = {
                            extendFromCurrent = true
                            applyCombined(years, months, weeks, days, fromCurrent = true)
                        },
                        label = { Text("From Current End", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_base_current")
                    )
                }
            }

            DurationUnitsGrid(
                years = years,
                months = months,
                weeks = weeks,
                days = days,
                onChanged = { y, m, w, d ->
                    years = y
                    months = m
                    weeks = w
                    days = d
                    applyCombined(y, m, w, d, extendFromCurrent)
                },
                testTagPrefix = testTagPrefix
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AssistChip(
                    onClick = {
                        weeks += 1
                        applyCombined(years, months, weeks, days, extendFromCurrent)
                    },
                    label = { Text("+1 Wk") },
                    modifier = Modifier.testTag("${testTagPrefix}_add_1w")
                )
                AssistChip(
                    onClick = {
                        months += 1
                        applyCombined(years, months, weeks, days, extendFromCurrent)
                    },
                    label = { Text("+1 Mo") },
                    modifier = Modifier.testTag("${testTagPrefix}_add_1m")
                )
                AssistChip(
                    onClick = {
                        years += 1
                        applyCombined(years, months, weeks, days, extendFromCurrent)
                    },
                    label = { Text("+1 Yr") },
                    modifier = Modifier.testTag("${testTagPrefix}_add_1y")
                )
                AssistChip(
                    onClick = {
                        years = 0
                        months = 0
                        weeks = 0
                        days = 0
                        onEndEpochChange(currentSavedEndEpoch)
                    },
                    label = { Text("Clear") },
                    modifier = Modifier.testTag("${testTagPrefix}_clear")
                )
            }

            val summaryLine = if (!durationInput.isZero()) {
                "Added: ${durationInput.formattedLabel()} • Ends ${Formatters.formatDate(selectedEndEpoch)} ($totalComputedDays d)"
            } else {
                "Selected end: ${Formatters.formatDate(selectedEndEpoch)} (${computeDurationDays(nowEpoch, selectedEndEpoch)}d from today)"
            }
            Text(
                text = summaryLine,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("${testTagPrefix}_summary")
            )
        }
    }
}

@Composable
private fun DurationUnitsGrid(
    years: Int,
    months: Int,
    weeks: Int,
    days: Int,
    onChanged: (years: Int, months: Int, weeks: Int, days: Int) -> Unit,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallDigitInputField(
                label = "Years",
                value = years,
                onValueChange = { onChanged(it.coerceIn(0, 20), months, weeks, days) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_years_input")
            )
            SmallDigitInputField(
                label = "Months",
                value = months,
                onValueChange = { onChanged(years, it.coerceIn(0, 120), weeks, days) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_months_input")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallDigitInputField(
                label = "Weeks",
                value = weeks,
                onValueChange = { onChanged(years, months, it.coerceIn(0, 520), days) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_weeks_input")
            )
            SmallDigitInputField(
                label = "Days",
                value = days,
                onValueChange = { onChanged(years, months, weeks, it.coerceIn(0, 3650)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_days_input")
            )
        }
    }
}

@Composable
private fun SmallDigitInputField(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember(value) { mutableStateOf(if (value <= 0) "" else value.toString()) }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }
            text = digits
            onValueChange(digits.toIntOrNull() ?: 0)
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { Text("0") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}
