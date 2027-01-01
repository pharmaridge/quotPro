// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
    }
    LaunchedEffect(Unit) {
        if (!inspectionMode) {
            delay((index.coerceIn(0, 8) * 55L))
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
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
    val caption: String
)

private val DEFAULT_HERO_SLIDES = listOf(
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_service_space,
        badge = "SERVICE SPACE",
        headline = "Choose where to start",
        caption = "Find verified Artisans & Site Engineers near your coordinates."
    ),
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_materials_market,
        badge = "MATERIALS MARKET",
        headline = "Compare live shop prices",
        caption = "Filter shops by State, LGA, plaza or nearest GPS coordinate."
    ),
    HeroCarouselSlide(
        drawableRes = R.drawable.hero_site_tools,
        badge = "VERIFIED PRO WORKSPACE",
        headline = "Quote faster. Build smarter.",
        caption = "25 trade verticals, branded PDFs, flash deals & WhatsApp direct."
    )
)

/**
 * Premium glassmorphic hero carousel card for the SiteSabi public landing screen.
 * Auto-advances every 4.8 seconds, pauses during user swipe, and renders crisp dark scrims
 * for strong headline legibility.
 */
@Composable
fun SiteSabiHeroCarousel(
    modifier: Modifier = Modifier,
    slides: List<HeroCarouselSlide> = DEFAULT_HERO_SLIDES,
    cardHeight: Dp = 248.dp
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
                        Color(0xFFF59E0B).copy(alpha = 0.35f),
                        Color(0xFF0B3D2E).copy(alpha = 0.55f)
                    )
                ),
                shape = shape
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
                // Multi-stop emerald-to-dark scrim for crisp text legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF06261C).copy(alpha = 0.48f),
                                    Color(0xFF06261C).copy(alpha = 0.32f),
                                    Color(0xFF051C14).copy(alpha = 0.90f)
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
                                    Color(0xFF051E16).copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        // Top glass brand bar: SiteSabi logo + live badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF05241A).copy(alpha = 0.62f))
                    .border(
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.sitesabi_logo),
                    contentDescription = "SiteSabi logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = "SiteSabi",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            val currentSlide = slides[pagerState.currentPage]
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFF59E0B).copy(alpha = 0.92f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = currentSlide.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1F1600)
                )
            }
        }

        // Bottom frosted glass copy panel + animated pager dots
        val active = slides[pagerState.currentPage]
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(14.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF06251B).copy(alpha = 0.66f))
                .border(
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = active.headline,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = active.caption,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "GPS Nearest • 25 Trades • Verified Reviews",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.indices.forEach { idx ->
                        val selected = pagerState.currentPage == idx
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 20.dp else 7.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "heroDotWidth"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (selected) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.45f),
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
