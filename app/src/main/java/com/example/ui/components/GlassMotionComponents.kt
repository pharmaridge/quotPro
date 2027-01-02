// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.delay

/**
 * Reusable subtle glass-morphism surface container compatible with API 24–37+.
 * Uses layered translucent tint, crisp specular linear border highlight, and soft elevation
 * rather than expensive RenderEffect full-screen blurs that fail on older Android versions.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    alpha: Float = 0.78f,
    borderAlpha: Float = 0.42f,
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    accentGlow: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    val borderBrush = remember(accentGlow, borderAlpha) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = borderAlpha.coerceIn(0.18f, 0.7f)),
                accentGlow.copy(alpha = borderAlpha * 0.65f),
                Color.White.copy(alpha = borderAlpha * 0.35f)
            )
        )
    }
    Surface(
        shape = shape,
        color = tintColor.copy(alpha = alpha),
        tonalElevation = 2.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

/**
 * Pure zero-dependency layout spacing & motion tokens synthesized from:
 *  - material-components/material-components-android (Emphasized/Standard easing, 4dp/8dp grid)
 *  - emilkowalski/vaul & sonner (interruptible spring settles, crisp micro-feedback)
 *  - tailwindlabs/tailwindcss (GPU-only transform/opacity compositing)
 */
object SiteSabiMotion {
    const val DURATION_MICRO_MS = 140
    const val DURATION_STANDARD_MS = 240
    const val DURATION_SPATIAL_MS = 380

    val EmphasizedDecelerate = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val StandardEasing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)

    val SpatialSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val SPACE_1 = 4.dp
    val SPACE_2 = 8.dp
    val SPACE_3 = 12.dp
    val SPACE_4 = 16.dp
    val SPACE_5 = 20.dp
    val SPACE_6 = 24.dp
    val SPACE_8 = 32.dp
}

/**
 * Smooth staggered fade + gentle slide-up entrance animation for cards and sections.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val inspectionMode = LocalInspectionMode.current
    val alpha = remember { Animatable(if (inspectionMode) 1f else 0f) }
    val offsetY = remember { Animatable(if (inspectionMode) 0f else 22f) }

    LaunchedEffect(Unit) {
        if (!inspectionMode) {
            delay((index.coerceIn(0, 8) * 55L))
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SiteSabiMotion.DURATION_SPATIAL_MS,
                    easing = SiteSabiMotion.EmphasizedDecelerate
                )
            )
        }
    }
    LaunchedEffect(Unit) {
        if (!inspectionMode) {
            delay((index.coerceIn(0, 8) * 55L))
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = SiteSabiMotion.SpatialSpring
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
        }
    ) {
        content()
    }
}

/**
 * Tactile spring press scale modifier for interactive launch cards.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.982f
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Soft radial ambient backdrop glow behind glass cards.
 */
@Composable
fun AmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    primaryGlow: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
    accentGlow: Color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
) {
    val gridColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.045f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36.dp.toPx()
            if (step > 0f) {
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(300.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(280.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accentGlow, Color.Transparent)
                    )
                )
        )
    }
}

data class HeroCarouselSlide(
    val drawableRes: Int,
    val badge: String,
    val headline: String,
    val caption: String,
    val metaTag: String = "GPS Nearest • 25 Trades • Verified Reviews",
    val ctaLabel: String = "Explore",
    val scrimTint: Color = Color(0xFF06261C),
    val routeKey: String = "SERVICE_SPACE"
)

private val DEFAULT_HERO_SLIDES = listOf(
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_service_space,
        badge = "SERVICE SPACE",
        headline = "Hire verified pros near you",
        caption = "Find Artisans & Site Engineers by trade vertical or nearest GPS.",
        metaTag = "GPS Nearest • 25 Trades • Verified Reviews",
        ctaLabel = "Open Service Space",
        scrimTint = Color(0xFF06261C),
        routeKey = "SERVICE_SPACE"
    ),
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_materials_market,
        badge = "MATERIALS MARKET",
        headline = "Compare live shop prices",
        caption = "Filter shops by State, LGA, plaza or nearest GPS coordinate.",
        metaTag = "Live Naira Prices • Bulk & Retail Shops",
        ctaLabel = "Open Materials Market",
        scrimTint = Color(0xFF281B04),
        routeKey = "MATERIALS_MARKET"
    ),
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_site_tools,
        badge = "PEER-TO-PEER TOOL LEASING",
        headline = "Lease or buy site tools nearby",
        caption = "Rent drills, generators, scaffolds & survey gear from nearby pros.",
        metaTag = "Artisans & Engineers • Lease or Sale",
        ctaLabel = "Browse Tool Leasing",
        scrimTint = Color(0xFF072E32),
        routeKey = "TOOL_LEASING"
    ),
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_materials_market,
        badge = "TARGETED ADVERTS",
        headline = "Reach buyers where you sell",
        caption = "Promote your business by State, LGA, Market/Plaza & Vertical.",
        metaTag = "State • LGA • Plaza • Vertical",
        ctaLabel = "Explore Ad Packages",
        scrimTint = Color(0xFF241A04),
        routeKey = "TARGETED_ADVERTS"
    ),
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_service_space,
        badge = "PLANS & 30-DAY FREE TRIAL",
        headline = "Quote faster. Build smarter.",
        caption = "All Pro quoting, DP edit & unblurred samples free for 30 days.",
        metaTag = "From ₦0 • 3-Mode BOQ Quotes",
        ctaLabel = "View Plans & Pricing",
        scrimTint = Color(0xFF06261C),
        routeKey = "PLANS_PRICING"
    ),
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_site_tools,
        badge = "ABOUT SITESABI",
        headline = "Built for Nigeria's builders",
        caption = "Meet founder mhyusuf, our mission, values & partner vision.",
        metaTag = "36 States + FCT Ready • Direct Commerce",
        ctaLabel = "Read About SiteSabi",
        scrimTint = Color(0xFF102019),
        routeKey = "ABOUT_SITESABI"
    )
)

/**
 * Interactive glassmorphic hero carousel card for the SiteSabi public landing screen.
 * Auto-advances every 4.8 seconds, pauses during user swipe, omits duplicate top-bar logo branding,
 * and opens the destination matching the displayed slide when tapped or via its Open CTA button.
 */
@Composable
fun SiteSabiHeroCarousel(
    modifier: Modifier = Modifier,
    slides: List<HeroCarouselSlide> = DEFAULT_HERO_SLIDES,
    cardHeight: Dp = 296.dp,
    onSlideClick: (HeroCarouselSlide) -> Unit = {}
) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val isPreview = LocalInspectionMode.current

    LaunchedEffect(pagerState.isScrollInProgress, slides.size) {
        if (!isPreview && slides.size > 1 && !pagerState.isScrollInProgress) {
            while (true) {
                delay(4_800L)
                val next = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(
                    page = next,
                    animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val shape = RoundedCornerShape(24.dp)
    val currentSlide = slides[pagerState.currentPage]
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color(0xFFE5A93C).copy(alpha = 0.40f),
                        Color(0xFF0B3D2E).copy(alpha = 0.55f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                onClickLabel = currentSlide.ctaLabel,
                onClick = { onSlideClick(currentSlide) }
            )
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val slide = slides[page]
            Box(modifier = Modifier.fillMaxSize()) {
                val previewPainter = if (isPreview) painterResource(id = slide.drawableRes) else null
                AsyncImage(
                    model = slide.drawableRes,
                    contentDescription = slide.headline,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    slide.scrimTint.copy(alpha = 0.46f),
                                    slide.scrimTint.copy(alpha = 0.30f),
                                    slide.scrimTint.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    slide.scrimTint.copy(alpha = 0.78f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        // Top bar: live slide category pill + tabular slide index (no duplicate SiteSabi logo/name)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFE5A93C).copy(alpha = 0.95f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = currentSlide.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1F1600)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF05241A).copy(alpha = 0.62f))
                    .border(
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "%02d / %02d".format(pagerState.currentPage + 1, slides.size),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        // Bottom frosted glass copy panel + explicit Open CTA pill + animated pager dots
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(14.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF06251B).copy(alpha = 0.70f))
                .border(
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = currentSlide.headline,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = currentSlide.caption,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 2
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFFE5A93C),
                border = BorderStroke(1.dp, Color(0xFFF9D98B).copy(alpha = 0.6f)),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClick = { onSlideClick(currentSlide) }
                    )
                    .testTag("home_hero_cta_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currentSlide.ctaLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1F1600)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF1F1600),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFFF9D98B),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = currentSlide.metaTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.indices.forEach { idx ->
                        val selected = pagerState.currentPage == idx
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 18.dp else 6.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "heroDotWidth"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (selected) Color(0xFFF9D98B) else Color.White.copy(alpha = 0.45f),
                            animationSpec = tween(250),
                            label = "heroDotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(RoundedCornerShape(999.dp))
                                .background(dotColor)
                        )
                    }
                }
            }
        }
    }
}
