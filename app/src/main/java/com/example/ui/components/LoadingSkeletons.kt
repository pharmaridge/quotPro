// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * SiteSabi architectural blueprint shimmer brush — sweeps a subtle
 * limestone / emerald-mist / brass highlight across skeleton cards while
 * live directory, material, quote, or tool data loads.
 */
@Composable
fun rememberSiteSabiShimmerBrush(): Brush {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    val base = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val midHighlight = if (isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    }
    val brassGlint = if (isDark) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
    }

    val transition = rememberInfiniteTransition(label = "sitesabi_skeleton_shimmer")
    val translate by transition.animateFloat(
        initialValue = -320f,
        targetValue = 1120f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    return Brush.linearGradient(
        colors = listOf(base, midHighlight, brassGlint, base),
        start = Offset(translate, translate * 0.35f),
        end = Offset(translate + 340f, translate * 0.35f + 160f)
    )
}

@Composable
private fun SkeletonBlock(
    brush: Brush,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun DirectoryCardSkeleton(brush: Brush) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonBlock(
                    brush = brush,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    SkeletonBlock(brush, Modifier.fillMaxWidth(0.68f).height(14.dp))
                    SkeletonBlock(brush, Modifier.fillMaxWidth(0.44f).height(10.dp))
                }
                SkeletonBlock(
                    brush = brush,
                    modifier = Modifier.width(62.dp).height(24.dp),
                    shape = RoundedCornerShape(999.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(brush, Modifier.width(74.dp).height(22.dp), RoundedCornerShape(999.dp))
                SkeletonBlock(brush, Modifier.width(92.dp).height(22.dp), RoundedCornerShape(999.dp))
                SkeletonBlock(brush, Modifier.width(56.dp).height(22.dp), RoundedCornerShape(999.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkeletonBlock(brush, Modifier.weight(1f).height(38.dp), RoundedCornerShape(12.dp))
                SkeletonBlock(brush, Modifier.weight(1f).height(38.dp), RoundedCornerShape(12.dp))
            }
        }
    }
}

@Composable
fun DirectoryListSkeleton(
    itemCount: Int = 4,
    contentDescription: String = "Loading directory listings",
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(vertical = 8.dp)
) {
    val brush = rememberSiteSabiShimmerBrush()
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .semantics { this.contentDescription = contentDescription },
        userScrollEnabled = false,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(itemCount) {
            DirectoryCardSkeleton(brush = brush)
        }
    }
}

@Composable
fun ToolMarketSkeleton(
    itemCount: Int = 4,
    modifier: Modifier = Modifier
) {
    val brush = rememberSiteSabiShimmerBrush()
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading tools for lease and sale" },
        userScrollEnabled = false,
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(itemCount) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBlock(brush, Modifier.size(72.dp), RoundedCornerShape(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SkeletonBlock(brush, Modifier.width(66.dp).height(18.dp), RoundedCornerShape(999.dp))
                            SkeletonBlock(brush, Modifier.width(74.dp).height(18.dp), RoundedCornerShape(999.dp))
                        }
                        SkeletonBlock(brush, Modifier.fillMaxWidth(0.78f).height(14.dp))
                        SkeletonBlock(brush, Modifier.fillMaxWidth(0.52f).height(10.dp))
                        SkeletonBlock(brush, Modifier.fillMaxWidth(0.36f).height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun QuoteDetailSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberSiteSabiShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .semantics { contentDescription = "Loading quotation breakdown" },
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero total card silhouette
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SkeletonBlock(brush, Modifier.width(104.dp).height(16.dp), RoundedCornerShape(999.dp))
                    SkeletonBlock(brush, Modifier.width(64.dp).height(20.dp), RoundedCornerShape(999.dp))
                }
                SkeletonBlock(brush, Modifier.fillMaxWidth(0.56f).height(28.dp))
                SkeletonBlock(brush, Modifier.fillMaxWidth(0.74f).height(12.dp))
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(brush, Modifier.weight(1f).height(42.dp), RoundedCornerShape(12.dp))
                    SkeletonBlock(brush, Modifier.weight(1f).height(42.dp), RoundedCornerShape(12.dp))
                }
            }
        }

        // Line items ledger skeleton
        repeat(4) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBlock(brush, Modifier.size(36.dp), CircleShape)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SkeletonBlock(brush, Modifier.fillMaxWidth(0.72f).height(13.dp))
                        SkeletonBlock(brush, Modifier.fillMaxWidth(0.45f).height(10.dp))
                    }
                    SkeletonBlock(brush, Modifier.width(68.dp).height(16.dp))
                }
            }
        }
    }
}

@Composable
fun PortfolioSamplesSkeleton(
    height: Dp = 152.dp,
    modifier: Modifier = Modifier
) {
    val brush = rememberSiteSabiShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading work sample photos" },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SkeletonBlock(
            brush = brush,
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            shape = RoundedCornerShape(16.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SkeletonBlock(brush, Modifier.weight(1f).height(96.dp), RoundedCornerShape(14.dp))
            SkeletonBlock(brush, Modifier.weight(1f).height(96.dp), RoundedCornerShape(14.dp))
        }
    }
}
