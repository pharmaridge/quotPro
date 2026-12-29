// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.remote.CloudinaryUploader
import com.example.data.repository.SubscriptionPlanTier
import kotlinx.coroutines.launch

@Composable
fun PlanTierBadge(
    planTier: String?,
    modifier: Modifier = Modifier,
    showFree: Boolean = false
) {
    val tier = SubscriptionPlanTier.fromWire(planTier)
    if (tier == SubscriptionPlanTier.FREE && !showFree) return
    val (bg, fg, icon) = when (tier) {
        SubscriptionPlanTier.PREMIUM -> Triple(
            Color(0xFFFEF3C7),
            Color(0xFF92400E),
            Icons.Rounded.Star
        )
        SubscriptionPlanTier.PAID -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.Verified
        )
        SubscriptionPlanTier.FREE -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            null
        )
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = tier.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun RemoteThumbnail(
    imageUrl: String?,
    contentDescription: String,
    size: Dp = 44.dp,
    circular: Boolean = false,
    widthPx: Int = 240,
    modifier: Modifier = Modifier
) {
    val optimized = remember(imageUrl, widthPx) {
        CloudinaryUploader.optimizedDeliveryUrl(imageUrl, widthPx)
    }
    val shape = if (circular) CircleShape else RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center
    ) {
        if (optimized.isNotEmpty()) {
            AsyncImage(
                model = optimized,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

/**
 * Zero-permission Android Photo Picker (`PickVisualMedia`) + free-tier Cloudinary unsigned upload
 * with HTTPS URL fallback so sellers, artisans, and admins never need READ_MEDIA_IMAGES.
 */
@Composable
fun CloudinaryImageField(
    label: String,
    currentUrl: String,
    folder: String,
    onUrlChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "media_upload",
    previewHeight: Dp = 110.dp
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploadError = null
            uploading = true
            scope.launch {
                CloudinaryUploader.uploadImageUri(context, uri, folder)
                    .onSuccess { secureUrl ->
                        onUrlChange(secureUrl)
                    }
                    .onFailure { err ->
                        uploadError = err.message ?: "Upload failed."
                    }
                uploading = false
            }
        }
    }

    val optimized = remember(currentUrl) { CloudinaryUploader.optimizedDeliveryUrl(currentUrl, 640) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        if (optimized.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            ) {
                AsyncImage(
                    model = optimized,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                IconButton(
                    onClick = { onUrlChange("") },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("${testTagPrefix}_clear_btn")
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove image",
                            modifier = Modifier
                                .padding(4.dp)
                                .size(18.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    uploadError = null
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !uploading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_pick_btn")
            ) {
                if (uploading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Uploading...")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Photo")
                }
            }
            Text(
                text = if (CloudinaryUploader.isConfigured()) {
                    "Cloudinary free tier • max 5 MB"
                } else {
                    "Paste HTTPS URL below"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = currentUrl,
            onValueChange = {
                uploadError = null
                onUrlChange(it)
            },
            label = { Text("Image HTTPS URL") },
            placeholder = { Text("https://res.cloudinary.com/...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_url_input")
        )
        if (!uploadError.isNullOrBlank()) {
            Text(
                text = uploadError!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
