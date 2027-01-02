// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LimitPeriodType
import com.example.data.local.computeLimitWindowBounds
import com.example.data.repository.AdminAccountFilter
import com.example.data.repository.AdminAccountStatus
import com.example.data.repository.AdminDashboardStats
import com.example.data.repository.ManagedUserAccount
import com.example.data.repository.SubscriptionPlanTier
import com.example.ui.components.LocationPinSummaryCard
import com.example.ui.components.PlanTierBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.TradeAccentColor
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassSoft
import com.example.util.Formatters

@Composable
fun AdminKpiGrid(
    stats: AdminDashboardStats,
    selectedFilter: AdminAccountFilter,
    onSelectFilter: (AdminAccountFilter) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compact = maxWidth < 560.dp
        val tiles = listOf(
            KpiSpec(
                title = "Registered",
                value = stats.totalRegistered.toString(),
                subtitle = "${stats.artisanCount} Art. • ${stats.engineerCount} Eng. • ${stats.sellerCount} Sel.",
                icon = Icons.Default.Groups,
                accent = MaterialTheme.colorScheme.primary,
                filter = AdminAccountFilter.ALL
            ),
            KpiSpec(
                title = "Active",
                value = stats.activeCount.toString(),
                subtitle = "Valid access",
                icon = Icons.Default.VerifiedUser,
                accent = MaterialTheme.colorScheme.primary,
                filter = AdminAccountFilter.ACTIVE
            ),
            KpiSpec(
                title = "Expiring / Exp.",
                value = stats.expiringOrExpiredCount.toString(),
                subtitle = "<= 7d, limit hit, or exp.",
                icon = Icons.Default.Schedule,
                accent = BrassGold,
                filter = AdminAccountFilter.EXPIRING_OR_EXPIRED
            ),
            KpiSpec(
                title = "Suspended",
                value = stats.suspendedCount.toString(),
                subtitle = "Paused access",
                icon = Icons.Default.PauseCircle,
                accent = MaterialTheme.colorScheme.error,
                filter = AdminAccountFilter.SUSPENDED
            )
        )

        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile(tiles[0], selectedFilter == tiles[0].filter, { onSelectFilter(tiles[0].filter) }, Modifier.weight(1f))
                    AdminKpiTile(tiles[1], selectedFilter == tiles[1].filter, { onSelectFilter(tiles[1].filter) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile(tiles[2], selectedFilter == tiles[2].filter, { onSelectFilter(tiles[2].filter) }, Modifier.weight(1f))
                    AdminKpiTile(tiles[3], selectedFilter == tiles[3].filter, { onSelectFilter(tiles[3].filter) }, Modifier.weight(1f))
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                tiles.forEach { spec ->
                    AdminKpiTile(spec, selectedFilter == spec.filter, { onSelectFilter(spec.filter) }, Modifier.weight(1f))
                }
            }
        }
    }
}

private data class KpiSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val filter: AdminAccountFilter
)

@Composable
private fun AdminKpiTile(
    spec: KpiSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) spec.accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) spec.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = spec.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = spec.value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AdminSearchAndFilterBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedFilter: AdminAccountFilter,
    onSelectFilter: (AdminAccountFilter) -> Unit,
    stats: AdminDashboardStats
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search name, brand, shop #, location, market, or email") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdminAccountFilter.entries) { filter ->
                val count = when (filter) {
                    AdminAccountFilter.ALL -> stats.totalRegistered
                    AdminAccountFilter.ACTIVE -> stats.activeCount
                    AdminAccountFilter.EXPIRING_OR_EXPIRED -> stats.expiringOrExpiredCount
                    AdminAccountFilter.SUSPENDED -> stats.suspendedCount
                    AdminAccountFilter.ARTISANS -> stats.artisanCount
                    AdminAccountFilter.ENGINEERS -> stats.engineerCount
                    AdminAccountFilter.SELLERS -> stats.sellerCount
                }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text("${filter.label} ($count)") },
                    modifier = Modifier.testTag("admin_filter_${filter.name.lowercase()}")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisteredAccountCard(
    user: ManagedUserAccount,
    nowEpoch: Long = System.currentTimeMillis(),
    isBusy: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onQuickExtend30Days: () -> Unit,
    onOpenManage: () -> Unit,
    onOpenResetPassword: () -> Unit = {},
    onChangePlanTier: (String) -> Unit = {}
) {
    val accountStatus = user.status(nowEpoch)
    val daysLeft = user.daysRemaining(nowEpoch)
    val isBlockedStatus = accountStatus == AdminAccountStatus.SUSPENDED ||
        accountStatus == AdminAccountStatus.EXPIRED ||
        accountStatus == AdminAccountStatus.QUOTA_REACHED
    val statusContainer = when (accountStatus) {
        AdminAccountStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
        AdminAccountStatus.EXPIRING_SOON -> BrassSoft
        AdminAccountStatus.EXPIRED, AdminAccountStatus.QUOTA_REACHED, AdminAccountStatus.SUSPENDED ->
            MaterialTheme.colorScheme.errorContainer
        AdminAccountStatus.OWNER -> MaterialTheme.colorScheme.secondaryContainer
    }
    val statusContent = when (accountStatus) {
        AdminAccountStatus.ACTIVE -> MaterialTheme.colorScheme.primary
        AdminAccountStatus.EXPIRING_SOON -> Color(0xFF422C00)
        AdminAccountStatus.EXPIRED, AdminAccountStatus.QUOTA_REACHED, AdminAccountStatus.SUSPENDED ->
            MaterialTheme.colorScheme.error
        AdminAccountStatus.OWNER -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val borderColor = if (isBlockedStatus) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_card_${user.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = user.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = user.roleDisplayLabel(),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PlanTierBadge(planTier = user.planTier, role = user.role, showFree = true)
                    }
                    Text(
                        text = if (user.isSeller) "Shop: ${user.businessName}" else "PDF Brand: ${user.businessName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user.shopNumber.isNotBlank() || user.attendantName.isNotBlank()) {
                        val metaParts = buildList {
                            if (user.shopNumber.isNotBlank()) add("Shop ${user.shopNumber}")
                            if (user.attendantName.isNotBlank()) add("Attendant: ${user.attendantName}")
                        }
                        Text(
                            text = metaParts.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (user.businessPhone.isNotBlank()) "${user.email} • ${user.businessPhone}" else user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user.contactNumbers.isNotBlank() || user.contactEmail.isNotBlank()) {
                        val contactExtras = buildList {
                            if (user.contactNumbers.isNotBlank()) add(user.contactNumbers)
                            if (user.contactEmail.isNotBlank()) add(user.contactEmail)
                        }
                        Text(
                            text = contactExtras.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val locationSummary = user.locationSummary()
                    if (locationSummary.isNotBlank()) {
                        Text(
                            text = locationSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (user.businessAddress.isNotBlank()) {
                        Text(
                            text = user.businessAddress,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (user.hasLocationCoordinates()) {
                        Spacer(Modifier.height(4.dp))
                        LocationPinSummaryCard(
                            latitude = user.latitude,
                            longitude = user.longitude,
                            label = user.businessName.ifBlank { user.fullName },
                            locationUpdatedAtEpoch = user.locationUpdatedAtEpoch
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = accountStatus.label,
                    containerColor = statusContainer,
                    contentColor = statusContent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Tier:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SubscriptionPlanTier.entries.forEach { tier ->
                    val selected = SubscriptionPlanTier.fromWire(user.planTier) == tier
                    val chipText = when {
                        user.isSeller && tier == SubscriptionPlanTier.FREE -> "Free"
                        user.isSeller && tier == SubscriptionPlanTier.PAID -> "Featured"
                        user.isSeller && tier == SubscriptionPlanTier.PREMIUM -> "Feat. Top"
                        !user.isSeller && tier == SubscriptionPlanTier.FREE -> "Free"
                        !user.isSeller && tier == SubscriptionPlanTier.PAID -> "Pro"
                        !user.isSeller && tier == SubscriptionPlanTier.PREMIUM -> "Pro Top"
                        else -> tier.shortLabel
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { if (!selected) onChangePlanTier(tier.wireValue) },
                        enabled = !isBusy,
                        label = { Text(chipText) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_user_tier_${user.id}_${tier.wireValue.lowercase()}")
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (user.isSeller) {
                    val cats = user.productCategoryList()
                    if (cats.isEmpty()) {
                        StatusPill(
                            text = "No product categories set",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        cats.forEach { cat ->
                            StatusPill(
                                text = cat,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                } else {
                    user.enabledTrades().forEach { trade ->
                        val accent = TradeAccentColor(trade)
                        StatusPill(
                            text = trade.shortTitle,
                            containerColor = accent.copy(alpha = 0.14f),
                            contentColor = accent
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (user.isExpired(nowEpoch)) {
                                "Expired ${Formatters.formatDate(user.subscriptionEndEpoch)} (started ${Formatters.formatDate(user.subscriptionStartEpoch)})"
                            } else {
                                "Started ${Formatters.formatDate(user.subscriptionStartEpoch)} • Ends ${Formatters.formatDate(user.subscriptionEndEpoch)} (${daysLeft}d left)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (user.isExpired(nowEpoch)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        if (user.isSeller) {
                            Text(
                                text = "Shop Listing Account (No Quote Cap)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "Quote Limit: ${user.quoteLimitSummary(nowEpoch)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (user.isQuotaExhausted(nowEpoch)) FontWeight.Bold else FontWeight.Normal,
                                color = if (user.isQuotaExhausted(nowEpoch)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (user.quoteLimitPeriod != LimitPeriodType.ENTIRE_PLAN) {
                                val cycleWin = computeLimitWindowBounds(
                                    period = user.quoteLimitPeriod,
                                    customDays = user.quoteLimitCustomDays,
                                    subscriptionStartEpoch = user.subscriptionStartEpoch,
                                    subscriptionEndEpoch = user.subscriptionEndEpoch,
                                    nowEpoch = nowEpoch
                                )
                                Text(
                                    text = "Cycle Window: ${Formatters.formatDate(cycleWin.windowStartEpoch)} – ${Formatters.formatDate(cycleWin.windowEndEpoch)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        val devLimitLabel = if (user.maxDevices < 0) "Unlimited" else "${user.maxDevices}"
                        Text(
                            text = "Active Devices: ${user.activeDevicesCount} / $devLimitLabel allowed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (user.customPlanPriceNgn != null) {
                            Text(
                                text = "Agreed Fee: ${Formatters.formatNaira(user.customPlanPriceNgn)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (user.adminNotes.isNotBlank()) {
                            Text(
                                text = "Note: ${user.adminNotes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (user.isActive) "Active" else "Paused",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (user.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Switch(
                            checked = user.isActive,
                            onCheckedChange = onToggleActive,
                            enabled = !isBusy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_sub_${user.id}")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onQuickExtend30Days,
                    enabled = !isBusy,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_extend_${user.id}")
                ) {
                    Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBlockedStatus) "Re-Sub +30d" else "+30 Days")
                }
                FilledTonalButton(
                    onClick = onOpenManage,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("manage_sub_${user.id}")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (user.isSeller) "Manage Shop" else "Limits & Verticals")
                }
            }

            OutlinedButton(
                onClick = onOpenResetPassword,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("reset_pw_${user.id}")
            ) {
                Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Edit Subscriber Password")
            }
        }
    }
}
