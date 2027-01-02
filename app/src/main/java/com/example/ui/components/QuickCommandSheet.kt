// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.TradeType
import com.example.util.SafeGuards

@Immutable
private data class QuickCommandEntry(
    val id: String,
    val group: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val searchKeywords: String,
    val icon: ImageVector,
    val accentRole: QuickAccent,
    val onSelect: () -> Unit
)

private enum class QuickAccent {
    PRIMARY,
    TERTIARY,
    SECONDARY
}

/**
 * Progressive-disclosure Quick Command sheet modeled on accessible command-menu
 * patterns (shadcn-ui/ui <Command />, twentyhq/twenty, calcom/cal.com) and
 * unidirectional stateless hoisting (android/nowinandroid).
 * Filters offline-first across workspaces and the single-source-of-truth [TradeType] catalog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCommandSheet(
    onDismiss: () -> Unit,
    onOpenServicesMarket: () -> Unit,
    onOpenMaterialsMarket: () -> Unit,
    onOpenToolsMarket: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenAdverts: () -> Unit,
    onOpenAboutUs: () -> Unit,
    onOpenLogin: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val allEntries = remember(
        onOpenServicesMarket,
        onOpenMaterialsMarket,
        onOpenToolsMarket,
        onOpenPlans,
        onOpenAdverts,
        onOpenAboutUs,
        onOpenLogin
    ) {
        buildList {
            add(
                QuickCommandEntry(
                    id = "services",
                    group = "WORKSPACES",
                    title = "Service Space",
                    subtitle = "Find vetted artisans & site engineers by GPS & ratings",
                    badge = "Directory",
                    searchKeywords = "artisan engineer service hire pro electrical plumbing masonry",
                    icon = Icons.Filled.Build,
                    accentRole = QuickAccent.PRIMARY,
                    onSelect = onOpenServicesMarket
                )
            )
            add(
                QuickCommandEntry(
                    id = "materials",
                    group = "WORKSPACES",
                    title = "Materials Market",
                    subtitle = "Compare live shop prices by State, LGA & plaza",
                    badge = "Live Prices",
                    searchKeywords = "shop cement iron rod price market plaza buy materials",
                    icon = Icons.Filled.Storefront,
                    accentRole = QuickAccent.TERTIARY,
                    onSelect = onOpenMaterialsMarket
                )
            )
            add(
                QuickCommandEntry(
                    id = "tools",
                    group = "WORKSPACES",
                    title = "Tools for Lease & Sale",
                    subtitle = "Rent or buy drills, generators, scaffolds & survey gear",
                    badge = "Peer Market",
                    searchKeywords = "rent lease hire tool generator drill scaffold equipment",
                    icon = Icons.Filled.Handyman,
                    accentRole = QuickAccent.PRIMARY,
                    onSelect = onOpenToolsMarket
                )
            )
            add(
                QuickCommandEntry(
                    id = "plans",
                    group = "PLATFORM",
                    title = "Plans & Pricing",
                    subtitle = "1-month free Pro trial, then Forever Free",
                    badge = "From ₦0",
                    searchKeywords = "pricing subscription trial free pro plan upgrade",
                    icon = Icons.Filled.WorkspacePremium,
                    accentRole = QuickAccent.PRIMARY,
                    onSelect = onOpenPlans
                )
            )
            add(
                QuickCommandEntry(
                    id = "adverts",
                    group = "PLATFORM",
                    title = "Advertise With SiteSabi",
                    subtitle = "Target guests, clients, pros & shops by State & LGA",
                    badge = "Adverts",
                    searchKeywords = "ads advert sponsor banner promote campaign reach",
                    icon = Icons.Filled.Campaign,
                    accentRole = QuickAccent.TERTIARY,
                    onSelect = onOpenAdverts
                )
            )
            add(
                QuickCommandEntry(
                    id = "about",
                    group = "PLATFORM",
                    title = "About SiteSabi",
                    subtitle = "Mission, founder mhyusuf & Nigeria-wide coverage",
                    badge = "Vision",
                    searchKeywords = "about founder mhyusuf mission investor vision sitesabi",
                    icon = Icons.Filled.Info,
                    accentRole = QuickAccent.SECONDARY,
                    onSelect = onOpenAboutUs
                )
            )
            add(
                QuickCommandEntry(
                    id = "login",
                    group = "PLATFORM",
                    title = "Log In / Portal",
                    subtitle = "Admin, Seller, Artisan & Engineer workspace sign-in",
                    badge = "Account",
                    searchKeywords = "login sign in account portal seller quote price list",
                    icon = Icons.Filled.Login,
                    accentRole = QuickAccent.SECONDARY,
                    onSelect = onOpenLogin
                )
            )
            TradeType.entries.forEach { trade ->
                add(
                    QuickCommandEntry(
                        id = "trade_${trade.name.lowercase()}",
                        group = "TRADE VERTICALS (${TradeType.entries.size})",
                        title = trade.title,
                        subtitle = trade.subtitle,
                        badge = trade.shortTitle,
                        searchKeywords = "${trade.name} ${trade.shortTitle} ${trade.title} ${trade.subtitle}",
                        icon = Icons.Filled.Build,
                        accentRole = QuickAccent.PRIMARY,
                        onSelect = onOpenServicesMarket
                    )
                )
            }
        }
    }

    val filteredEntries by remember(query, allEntries) {
        derivedStateOf {
            val needle = query.trim().lowercase()
            if (needle.isEmpty()) {
                allEntries
            } else {
                allEntries.filter { entry ->
                    entry.title.lowercase().contains(needle) ||
                        entry.subtitle.lowercase().contains(needle) ||
                        entry.badge.lowercase().contains(needle) ||
                        entry.searchKeywords.lowercase().contains(needle)
                }
            }
        }
    }

    val groupedEntries by remember(filteredEntries) {
        derivedStateOf {
            filteredEntries.groupBy { it.group }.entries.toList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("quick_command_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick Jump",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Instant offline search across workspaces & ${TradeType.entries.size} trades",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(
                        text = "${filteredEntries.size} items",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = SafeGuards.sanitizePlainText(it, maxLength = 80) },
                placeholder = { Text("Search cement, electrical, tools, plans…") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("quick_command_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_command_search_input")
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

            if (filteredEntries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_command_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No matching shortcuts for \"$query\"",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Try \"plumbing\", \"tools\", \"materials\", or \"plans\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupedEntries.forEach { (groupLabel, groupItems) ->
                        item(key = "hdr_$groupLabel") {
                            Text(
                                text = groupLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                            )
                        }
                        items(groupItems, key = { it.id }) { entry ->
                            QuickCommandRow(
                                entry = entry,
                                onClick = {
                                    onDismiss()
                                    entry.onSelect()
                                }
                            )
                        }
                    }
                    item(key = "footer_spacer") { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun QuickCommandRow(
    entry: QuickCommandEntry,
    onClick: () -> Unit
) {
    val accent: Color
    val accentContainer: Color
    when (entry.accentRole) {
        QuickAccent.PRIMARY -> {
            accent = MaterialTheme.colorScheme.primary
            accentContainer = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        }
        QuickAccent.TERTIARY -> {
            accent = MaterialTheme.colorScheme.tertiary
            accentContainer = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        }
        QuickAccent.SECONDARY -> {
            accent = MaterialTheme.colorScheme.secondary
            accentContainer = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
        }
    }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag("quick_command_item_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentContainer.copy(alpha = 0.65f)
            ) {
                Text(
                    text = entry.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open ${entry.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
