// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.remote.CloudinaryUploader
import com.example.data.repository.isAdvertActiveNow
import com.example.domain.model.SiteSabiPlanEntitlements

@Composable
fun AdvertBannerStrip(
    adverts: List<AdvertSubscriptionEntity>,
    placement: String,
    modifier: Modifier = Modifier,
    isRegistered: Boolean = false,
    viewerRole: String? = null,
    activeVertical: String? = null,
    viewerState: String? = null,
    viewerLga: String? = null,
    viewerPlace: String? = null
) {
    val matching = remember(adverts, placement, isRegistered, viewerRole, activeVertical, viewerState, viewerLga, viewerPlace) {
        val now = System.currentTimeMillis()
        adverts.filter {
            isAdvertActiveNow(it, placement, now) &&
                SiteSabiPlanEntitlements.adMatchesViewer(
                    advert = it,
                    isRegistered = isRegistered,
                    viewerRole = viewerRole,
                    activeVertical = activeVertical,
                    viewerState = viewerState,
                    viewerLga = viewerLga,
                    viewerPlace = viewerPlace
                )
        }
            .sortedWith(
                compareBy<AdvertSubscriptionEntity> {
                    when (it.adTier.uppercase()) {
                        "ALL_USERS" -> 0
                        "TARGETED_LOCAL" -> 1
                        else -> 2
                    }
                }.thenByDescending { it.priority }.thenByDescending { it.updatedAt }
            )
            .take(3)
    }
    if (matching.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        matching.forEach { advert ->
            AdvertBannerCard(advert = advert)
        }
    }
}

@Composable
fun AdvertBannerCard(
    advert: AdvertSubscriptionEntity,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bannerUrl = remember(advert.bannerImageUrl) {
        CloudinaryUploader.optimizedDeliveryUrl(advert.bannerImageUrl, widthPx = 960)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("advert_banner_${advert.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (bannerUrl.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    AsyncImage(
                        model = bannerUrl,
                        contentDescription = advert.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "SPONSORED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = advert.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (bannerUrl.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "AD",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (advert.subtitle.isNotBlank()) {
                    Text(
                        text = advert.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (advert.advertiserBusinessName.isNotBlank()) {
                    Text(
                        text = advert.advertiserBusinessName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                val callNum = advert.contactPhone.trim()
                val waRaw = SiteSabiPlanEntitlements.resolveWhatsappNumber(advert.contactWhatsapp, callNum)
                val waDigits = waRaw.replace(Regex("[^0-9]"), "")
                val hasPhone = callNum.isNotEmpty()
                val hasWa = waDigits.isNotEmpty()
                val hasTarget = advert.targetUrl.startsWith("https://", true) || advert.targetUrl.startsWith("http://", true)
                if (hasWa || hasPhone || hasTarget) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasWa) {
                            val normWa = if (waDigits.startsWith("0") && waDigits.length == 11) "234${waDigits.drop(1)}" else waDigits
                            OutlinedButton(
                                onClick = {
                                    val safeUrl = com.example.util.SafeGuards.buildSafeWhatsAppUrl(
                                        waDigits,
                                        "Hello ${advert.advertiserBusinessName.ifBlank { advert.title }}, I saw your advert on SiteSabi."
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
                                    .testTag("advert_whatsapp_${advert.id}")
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp", maxLines = 1)
                            }
                        }
                        if (hasPhone) {
                            OutlinedButton(
                                onClick = {
                                    val safeTel = com.example.util.SafeGuards.buildSafeTelUri(callNum)
                                    if (safeTel != null) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(safeTel)))
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("advert_call_${advert.id}")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call", maxLines = 1)
                            }
                        }
                        if (hasTarget && !(hasWa && hasPhone)) {
                            OutlinedButton(
                                onClick = {
                                    val safeUrl = com.example.util.SafeGuards.validateSafeWebUrl(advert.targetUrl)
                                    if (safeUrl != null) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("advert_open_${advert.id}")
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Offer", maxLines = 1)
                            }
                        }
                    }
                    if (hasTarget && hasWa && hasPhone) {
                        OutlinedButton(
                            onClick = {
                                val safeUrl = com.example.util.SafeGuards.validateSafeWebUrl(advert.targetUrl)
                                if (safeUrl != null) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("advert_open_${advert.id}")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("View Offer")
                        }
                    }
                }
            }
        }
    }
}
