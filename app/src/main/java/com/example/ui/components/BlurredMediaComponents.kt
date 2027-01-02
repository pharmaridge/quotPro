// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.PortfolioSampleEntity
import com.example.data.local.UserSession
import com.example.data.remote.R2MediaUploader

/**
 * Displays a work sample or catalog photo.
 *
 * Freemium Rule:
 * When an account falls back to Freemium after trial/expiry/limit hit, ALL previously uploaded
 * sample images stay stored and visible, EXCEPT covered with a frosted blur overlay + lock pill
 * pending subscription renewal. (The user's Display Picture stays crisp and unblurred.)
 */
@Composable
fun BlurredSampleImage(
    imageUrl: String,
    title: String,
    isBlurred: Boolean,
    modifier: Modifier = Modifier,
    onUnlockClick: (() -> Unit)? = null
) {
    val resolvedUrl = remember(imageUrl) { R2MediaUploader.resolveDeliveryUrl(imageUrl) }
    val imageModifier = if (isBlurred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.fillMaxSize().blur(18.dp)
    } else {
        Modifier.fillMaxSize()
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .let { base ->
                if (isBlurred && onUnlockClick != null) {
                    base.clickable(onClick = onUnlockClick)
                } else {
                    base
                }
            }
    ) {
        if (resolvedUrl.isNotBlank()) {
            AsyncImage(
                model = resolvedUrl,
                contentDescription = if (isBlurred) "Locked sample image: $title" else title,
                contentScale = ContentScale.Crop,
                modifier = imageModifier
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        if (isBlurred) {
            // Frosted scrim overlay guarantees strong privacy blur even on API 24-30
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Blurred pending renewal",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Renew to Unblur",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (title.isNotBlank()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable section for ProfileSettingsScreen allowing users to view/manage uploaded work sample photos.
 * - Active paid/trial users can add up to [sampleSlots] unblurred images via R2.
 * - Freemium fallback users keep every uploaded sample stored & visible WITH BLUR overlay.
 */
@Composable
fun PortfolioSamplesManagerSection(
    session: UserSession,
    samples: List<PortfolioSampleEntity>,
    canUploadSamples: Boolean,
    shouldBlur: Boolean,
    sampleSlots: Int,
    onAddSample: (title: String, imageUrl: String, caption: String) -> Unit,
    onDeleteSample: (sampleUid: String) -> Unit,
    onOpenPlans: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("portfolio_samples_section")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Work Samples & Portfolio Gallery",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (canUploadSamples) {
                            "${samples.size} / $sampleSlots active unblurred slot(s)"
                        } else {
                            "Freemium Mode • ${samples.size} stored sample(s) blurred pending renewal"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canUploadSamples) {
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        enabled = samples.size < sampleSlots,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_portfolio_sample_btn")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenPlans,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("samples_renew_btn")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Renew")
                    }
                }
            }

            if (shouldBlur && samples.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "Your Display Picture remains sharp and visible (edit button hidden on Freemium). All ${samples.size} work sample photo(s) stay safely stored with a blur overlay until you renew on WhatsApp.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (samples.isEmpty()) {
                Text(
                    text = if (canUploadSamples) {
                        "Upload photos of completed jobs or shop catalog stock to build instant client trust."
                    } else {
                        "No sample photos uploaded yet. Upgrade to unlock work sample slots & Display Picture editing."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(samples, key = { it.sampleUid }) { sample ->
                        Column(
                            modifier = Modifier.width(142.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                                BlurredSampleImage(
                                    imageUrl = sample.imageUrl,
                                    title = sample.title,
                                    isBlurred = shouldBlur || sample.isBlurred,
                                    onUnlockClick = if (shouldBlur || sample.isBlurred) onOpenPlans else null,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { onDeleteSample(sample.sampleUid) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .testTag("delete_sample_${sample.sampleUid}")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete sample",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(5.dp).size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = sample.title.ifBlank { "Work Sample" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var caption by remember { mutableStateOf("") }
        var imageUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Work Sample Photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Sample Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sample_title_input")
                    )
                    R2ImageField(
                        label = "Sample Image (Cloudflare R2)",
                        currentUrl = imageUrl,
                        folder = "samples",
                        session = session,
                        onUrlChange = { imageUrl = it },
                        testTagPrefix = "portfolio_sample",
                        previewHeight = 110.dp,
                        lockedReason = if (canUploadSamples) null else "Subscription required to upload samples."
                    )
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("Short Description (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (imageUrl.isNotBlank()) {
                            onAddSample(title.ifBlank { "Work Sample" }, imageUrl.trim(), caption.trim())
                            showAddDialog = false
                        }
                    },
                    enabled = imageUrl.isNotBlank(),
                    modifier = Modifier.testTag("confirm_add_sample_btn")
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Sample")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
