// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.local.SubscriptionPaymentConfig
import com.example.ui.components.AdvertBannerStrip
import com.example.ui.components.AmbientGlassBackdrop
import com.example.ui.components.GlassSurface
import com.example.ui.components.QuickCommandSheet
import com.example.ui.components.SiteSabiHeroCarousel
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.formatWhatsAppDigits
import com.example.ui.components.pressScale

/**
 * Compact, web-style public first screen shown when signed out (and after confirming
 * at least one App Owner/Admin exists — never bypasses First-Run Setup).
 * Displays a premium glassmorphic hero carousel ("Choose where to start"), 3 portal cards
 * (Service Space, Materials Market, Log In), HOME_HERO adverts, Flash Deals, and Contact Admin.
 */
@Composable
fun PublicMarketplaceHomeScreen(
    paymentConfig: SubscriptionPaymentConfig,
    activeAdverts: List<AdvertSubscriptionEntity> = emptyList(),
    onOpenServicesMarket: () -> Unit,
    onOpenMaterialsMarket: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenAboutUs: () -> Unit = {},
    onOpenPlans: () -> Unit = {},
    onOpenAdverts: () -> Unit = {},
    onOpenToolsMarket: () -> Unit = {}
) {
    val context = LocalContext.current
    val waNumber = paymentConfig.ownerWhatsAppNumber.trim()
        .ifBlank { paymentConfig.ownerContactPhone.trim() }
        .ifBlank { com.example.domain.model.SiteSabiPlanEntitlements.DEFAULT_ADMIN_WHATSAPP }
    val callNumber = paymentConfig.ownerContactPhone.trim()
        .ifBlank { paymentConfig.ownerWhatsAppNumber.trim() }
        .ifBlank { com.example.domain.model.SiteSabiPlanEntitlements.DEFAULT_ADMIN_PHONE }
    val waDigits = formatWhatsAppDigits(waNumber)
    var showQuickCommand by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientGlassBackdrop()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StaggeredEntrance(index = 0) {
                        SiteSabiHeroCarousel(
                            modifier = Modifier.testTag("home_hero_carousel"),
                            onSlideClick = { slide ->
                                when (slide.routeKey) {
                                    "SERVICE_SPACE" -> onOpenServicesMarket()
                                    "MATERIALS_MARKET" -> onOpenMaterialsMarket()
                                    "TOOL_LEASING" -> onOpenToolsMarket()
                                    "TARGETED_ADVERTS" -> onOpenAdverts()
                                    "PLANS_PRICING" -> onOpenPlans()
                                    "ABOUT_SITESABI" -> onOpenAboutUs()
                                    else -> onOpenServicesMarket()
                                }
                            }
                        )
                    }

                    // Progressive-disclosure Quick Jump trigger (shadcn-ui/ui <Command /> + twentyhq/twenty pattern)
                    val quickInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .pressScale(quickInteraction)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = quickInteraction,
                                indication = ripple(),
                                onClick = { showQuickCommand = true }
                            )
                            .testTag("home_quick_command_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Quick jump search",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Search trades, shops, tools…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    text = "Quick Jump",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    AdvertBannerStrip(
                        adverts = activeAdverts,
                        placement = "HOME_HERO",
                        isRegistered = false,
                        viewerRole = "UNREGISTERED"
                    )

                    var homeFlashDeals by remember {
                        mutableStateOf<List<com.example.data.remote.FlashDealDto>>(emptyList())
                    }
                    LaunchedEffect(Unit) {
                        com.example.data.repository.PlanEntitlementRepository()
                            .listActiveFlashDeals()
                            .onSuccess { homeFlashDeals = it }
                    }
                    com.example.ui.components.FlashDealsStrip(
                        deals = homeFlashDeals,
                        title = "Featured Shop Flash Deals"
                    )

                    // Card 1: Service Space
                    StaggeredEntrance(index = 1) {
                        PortalLaunchCard(
                            title = "Service Space",
                            subtitle = "Artisans & Site Engineers by vertical dropdown, nearest GPS pin, ratings & WhatsApp.",
                            badge = "No account needed",
                            icon = Icons.Filled.Build,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.70f),
                            iconContainerColor = MaterialTheme.colorScheme.primary,
                            iconTint = MaterialTheme.colorScheme.onPrimary,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                            testTag = "home_card_services_market",
                            onClick = onOpenServicesMarket
                        )
                    }

                    // Card 2: Materials Market
                    StaggeredEntrance(index = 2) {
                        PortalLaunchCard(
                            title = "Materials Market",
                            subtitle = "Filter shops & materials by State, LGA, plaza or nearest GPS coordinate.",
                            badge = "Compare live prices",
                            icon = Icons.Filled.Storefront,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.62f),
                            iconContainerColor = MaterialTheme.colorScheme.tertiary,
                            iconTint = MaterialTheme.colorScheme.onTertiary,
                            borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f),
                            testTag = "home_card_materials_market",
                            onClick = onOpenMaterialsMarket
                        )
                    }

                    // Card 3: Log In
                    StaggeredEntrance(index = 3) {
                        PortalLaunchCard(
                            title = "Log In",
                            subtitle = "Admin, Sellers, Artisans & Engineers sign in to manage listings & quotations.",
                            badge = "Admin • Seller • Pro",
                            icon = Icons.Filled.Login,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.80f),
                            iconContainerColor = MaterialTheme.colorScheme.secondary,
                            iconTint = MaterialTheme.colorScheme.onSecondary,
                            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.36f),
                            testTag = "home_card_login",
                            onClick = onOpenLogin
                        )
                    }

                    // Contact Admin Card (WhatsApp & Call from live platform settings)
                    StaggeredEntrance(index = 4) {
                        GlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            alpha = 0.82f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_contact_admin_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.SupportAgent,
                                                contentDescription = "Contact Admin",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Want to open an account?",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = buildString {
                                                if (waNumber.isNotBlank()) append("WhatsApp: $waNumber")
                                                if (callNumber.isNotBlank() && callNumber != waNumber) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append("Call: $callNumber")
                                                }
                                                if (isEmpty()) append("Contact Admin to register as a Seller, Artisan or Engineer.")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (waDigits.isNotBlank() || callNumber.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (waDigits.isNotBlank()) {
                                            Button(
                                                onClick = {
                                                    val safeUrl = com.example.util.SafeGuards.buildSafeWhatsAppUrl(
                                                        waNumber,
                                                        "Hello SiteSabi Admin, I would like to open an account (Seller / Artisan / Engineer)."
                                                    )
                                                    if (safeUrl != null) {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("home_contact_whatsapp")
                                            ) {
                                                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("WhatsApp")
                                            }
                                        }
                                        if (callNumber.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    val safeTel = com.example.util.SafeGuards.buildSafeTelUri(callNumber)
                                                    if (safeTel != null) {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(safeTel)))
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("home_contact_call")
                                            ) {
                                                Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Call Admin")
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Admin WhatsApp & phone will appear once configured in Admin Settings.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Growth Hub Carousel: Plans & Pricing, Advertise, About SiteSabi
                    StaggeredEntrance(index = 5) {
                        val growthListState = rememberLazyListState()
                        val growthFling = rememberSnapFlingBehavior(lazyListState = growthListState)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "TOOLS, PLANS & PLATFORM",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            LazyRow(
                                state = growthListState,
                                flingBehavior = growthFling,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    GrowthHubCard(
                                        badge = "Artisans & Eng.",
                                        title = "Tools for Lease",
                                        subtitle = "Rent or buy drills, generators, scaffolds & survey gear from nearby pros.",
                                        meta = "Lease / Sale • Peer Market",
                                        icon = Icons.Filled.Handyman,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                                        testTag = "home_open_tools_btn",
                                        onClick = onOpenToolsMarket
                                    )
                                }
                                item {
                                    GrowthHubCard(
                                        badge = "30-Day Free Trial",
                                        title = "Plans & Pricing",
                                        subtitle = "All Pro features unlocked free for 1 month, then Forever Free.",
                                        meta = "From ₦0 • Flexible Tiers",
                                        icon = Icons.Filled.WorkspacePremium,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                                        testTag = "home_open_plans_btn",
                                        onClick = onOpenPlans
                                    )
                                }
                                item {
                                    GrowthHubCard(
                                        badge = "Targeted Reach",
                                        title = "Advertise",
                                        subtitle = "Reach guests, clients, pros & shops by State, LGA & Plaza.",
                                        meta = "State • LGA • Vertical",
                                        icon = Icons.Filled.Campaign,
                                        accentColor = MaterialTheme.colorScheme.tertiary,
                                        badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                        testTag = "home_open_adverts_btn",
                                        onClick = onOpenAdverts
                                    )
                                }
                                item {
                                    GrowthHubCard(
                                        badge = "Founder & Vision",
                                        title = "About SiteSabi",
                                        subtitle = "Meet founder mhyusuf, our mission, values & partner pitch.",
                                        meta = "36 States + FCT",
                                        icon = Icons.Filled.Info,
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                                        testTag = "home_open_about_btn",
                                        onClick = onOpenAboutUs
                                    )
                                }
                            }
                        }
                    }

                    // Compact "Why SiteSabi" advantages strip below the original home flow
                    StaggeredEntrance(index = 6) {
                        GlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_why_sitesabi_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Why SiteSabi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HomeHighlightTile(
                                        title = "25+ Verticals",
                                        detail = "GPS-sorted artisans & pros",
                                        modifier = Modifier.weight(1f)
                                    )
                                    HomeHighlightTile(
                                        title = "Live Market ₦",
                                        detail = "Real shop prices near you",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HomeHighlightTile(
                                        title = "3-Mode BOQ",
                                        detail = "Supply, labor or materials",
                                        modifier = Modifier.weight(1f)
                                    )
                                    HomeHighlightTile(
                                        title = "1-Mo Free Trial",
                                        detail = "All features, zero lock-in",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickCommand) {
        QuickCommandSheet(
            onDismiss = { showQuickCommand = false },
            onOpenServicesMarket = onOpenServicesMarket,
            onOpenMaterialsMarket = onOpenMaterialsMarket,
            onOpenToolsMarket = onOpenToolsMarket,
            onOpenPlans = onOpenPlans,
            onOpenAdverts = onOpenAdverts,
            onOpenAboutUs = onOpenAboutUs,
            onOpenLogin = onOpenLogin
        )
    }
}

@Composable
private fun HomeHighlightTile(
    title: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun PortalLaunchCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    containerColor: Color,
    iconContainerColor: Color,
    iconTint: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = iconContainerColor,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun GrowthHubCard(
    badge: String,
    title: String,
    subtitle: String,
    meta: String,
    icon: ImageVector,
    accentColor: Color,
    badgeContainer: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.34f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(248.dp)
            .pressScale(interactionSource)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeContainer.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            HorizontalDivider(color = accentColor.copy(alpha = 0.16f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open $title",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

