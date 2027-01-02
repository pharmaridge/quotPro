// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.UserSession
import com.example.domain.model.DirectoryRatingReview
import com.example.ui.viewmodel.ActiveRatingTarget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RatingBadgeChip(
    avgRating: Double,
    ratingCount: Int,
    modifier: Modifier = Modifier,
    fallbackLabel: String? = null
) {
    val hasRatings = ratingCount > 0 && avgRating > 0.0
    val label = if (hasRatings) {
        String.format(Locale.US, "%.1f (%d)", avgRating, ratingCount)
    } else {
        fallbackLabel ?: "Unrated"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (hasRatings) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = if (hasRatings) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = if (hasRatings) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (hasRatings) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
fun StarSelectorRow(
    selectedStars: Int,
    onSelectStars: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { star ->
            val filled = star <= selectedStars
            IconButton(
                onClick = { onSelectStars(star) },
                modifier = Modifier.testTag("rating_star_$star")
            ) {
                Icon(
                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Rate $star star${if (star > 1) "s" else ""}",
                    modifier = Modifier.size(30.dp),
                    tint = if (filled) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
fun SubmitRatingDialog(
    target: ActiveRatingTarget,
    reviews: List<DirectoryRatingReview>,
    deviceId: String,
    defaultRaterName: String,
    session: UserSession?,
    isLoadingReviews: Boolean,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (raterName: String, stars: Int, comment: String) -> Unit
) {
    val existing = target.existingRating
    val isLocked = existing?.isAccountLocked == true
    val hasExisting = existing != null && !isLocked

    var raterName by remember(defaultRaterName, session?.fullName, target.targetId) {
        mutableStateOf(
            existing?.raterName?.takeIf { it.isNotBlank() }
                ?: defaultRaterName.ifBlank { session?.fullName.orEmpty() }
        )
    }
    var selectedStars by remember(target.targetId) { mutableIntStateOf(existing?.rating?.coerceIn(1, 5) ?: 5) }
    var comment by remember(target.targetId) { mutableStateOf(existing?.comment.orEmpty()) }
    var localValidationError by remember(target.targetId) { mutableStateOf<String?>(null) }

    LaunchedEffect(existing?.ratingId, existing?.rating, existing?.comment, existing?.raterName, isLocked) {
        if (existing != null && !isLocked) {
            selectedStars = existing.rating.coerceIn(1, 5)
            comment = existing.comment
            if (existing.raterName.isNotBlank()) {
                raterName = existing.raterName
            }
        }
    }

    val shortDeviceId = if (deviceId.length > 8) deviceId.take(8) else deviceId
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(16.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rate ${target.targetType.displayLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = target.targetTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (target.targetSubtitle.isNotBlank()) {
                            Text(
                                text = target.targetSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_rating_dialog_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close rating dialog")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RatingBadgeChip(
                        avgRating = target.avgRating,
                        ratingCount = target.ratingCount,
                        fallbackLabel = "No ratings yet"
                    )
                    if (shortDeviceId.isNotBlank()) {
                        Text(
                            text = "Device ID: $shortDeviceId…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                if (isLocked) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "This device already rated this item with a signed-in account. Sign in to update your single rating.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (hasExisting && existing != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Already rated ${existing.rating}★ • Updating your single rating (1 per user or device).",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Limit: 1 rating per user or device. Submitting again updates your previous rating.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = raterName,
                    onValueChange = {
                        raterName = it.take(80)
                        localValidationError = null
                    },
                    enabled = !isLocked,
                    label = { Text("Your Name (required & linked to device)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rating_name_input")
                )

                Text(
                    text = "Tap Stars ($selectedStars / 5)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                StarSelectorRow(
                    selectedStars = selectedStars,
                    onSelectStars = { if (!isLocked) selectedStars = it }
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(500) },
                    enabled = !isLocked,
                    label = { Text("Short review (optional)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rating_comment_input")
                )

                val displayError = localValidationError ?: errorMessage
                if (!displayError.isNullOrBlank()) {
                    Text(
                        text = displayError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        val trimmed = raterName.trim()
                        if (trimmed.length < 2) {
                            localValidationError = "Please enter your name (at least 2 characters)."
                        } else {
                            localValidationError = null
                            onSubmit(trimmed, selectedStars, comment.trim())
                        }
                    },
                    enabled = !isSubmitting && !isLocked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("submit_rating_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        when {
                            isSubmitting -> "Saving Rating…"
                            isLocked -> "Sign In Required to Update"
                            hasExisting -> "Update My Rating"
                            else -> "Save Rating"
                        }
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Recent Ratings (${reviews.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                if (isLoadingReviews) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                } else if (reviews.isEmpty()) {
                    Text(
                        text = "No reviews yet. Be the first to rate!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(reviews, key = { it.id }) { review ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${review.raterName} • ${review.roleBadgeLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${review.rating}★",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    if (review.comment.isNotBlank()) {
                                        Text(
                                            text = review.comment,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        text = dateFmt.format(Date(review.updatedAtEpoch)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
