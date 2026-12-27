package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val SplashBg = Color(0xFF080B10)
private val SplashBlue = Color(0xFF00A8FF)
private val SplashSky = Color(0xFF38BDF8)
private val SplashPink = Color(0xFFFF1493)

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class OrbitalParticle(
    val angleOffset: Float,
    val radiusFactor: Float,
    val yAmplitude: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val isPink: Boolean,
    val phase: Float
)

/**
 * 12 vertices of a regular icosahedron normalized to the unit sphere — the authentic
 * centers of the 12 black pentagons on a classic international match football.
 */
private val FOOTBALL_PENTAGON_CENTERS: List<Vec3> = run {
    val phi = ((1.0 + sqrt(5.0)) / 2.0).toFloat()
    val raw = listOf(
        Vec3(-1f, phi, 0f), Vec3(1f, phi, 0f), Vec3(-1f, -phi, 0f), Vec3(1f, -phi, 0f),
        Vec3(0f, -1f, phi), Vec3(0f, 1f, phi), Vec3(0f, -1f, -phi), Vec3(0f, 1f, -phi),
        Vec3(phi, 0f, -1f), Vec3(phi, 0f, 1f), Vec3(-phi, 0f, -1f), Vec3(-phi, 0f, 1f)
    )
    raw.map { v ->
        val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z)
        Vec3(v.x / len, v.y / len, v.z / len)
    }
}

private val FOOTBALL_PARTICLES: List<OrbitalParticle> = List(18) { i ->
    OrbitalParticle(
        angleOffset = (i * (2f * PI.toFloat() / 18f)),
        radiusFactor = 0.72f + (i % 4) * 0.14f,
        yAmplitude = 0.28f + (i % 3) * 0.14f,
        speedFactor = if (i % 2 == 0) 1f else -0.75f,
        sizeDp = 1.6f + (i % 3) * 0.9f,
        isPink = i % 5 == 0,
        phase = i * 0.9f
    )
}

/**
 * Premium 60 FPS animated splash screen for SG FOOTBALL.
 *
 * - Real stadium backdrop rendered asynchronously with Coil 2.
 * - True 3D orthographic rotating football with icosahedron pentagon seams & specular rim lights.
 * - Dual rotating electric blue (#00A8FF / #38BDF8) and subtle pink (#FF1493) energy rings.
 * - Respects system reduced-motion accessibility settings (`ANIMATOR_DURATION_SCALE`).
 * - Never shows 100% until [isAppReady] is genuinely true.
 */
@Composable
fun SgAnimatedSplashScreen(
    progressTarget: Float,
    isAppReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefersReducedMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    // Clamp strictly below 100% until app initialization reports genuine readiness
    val effectiveTarget = if (isAppReady) 1f else progressTarget.coerceIn(0f, 0.94f)
    val animatedProgress by animateFloatAsState(
        targetValue = effectiveTarget,
        animationSpec = tween(
            durationMillis = if (prefersReducedMotion) 120 else 420,
            easing = FastOutSlowInEasing
        ),
        label = "splash_progress"
    )

    var entered by remember { mutableStateOf(prefersReducedMotion) }
    LaunchedEffect(Unit) {
        if (!prefersReducedMotion) {
            entered = true
        }
    }

    val lightsAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0.15f,
        animationSpec = tween(durationMillis = if (prefersReducedMotion) 0 else 1100, easing = FastOutSlowInEasing),
        label = "splash_lights"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = if (prefersReducedMotion) 0 else 850, delayMillis = if (prefersReducedMotion) 0 else 160, easing = FastOutSlowInEasing),
        label = "splash_logo_alpha"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.86f,
        animationSpec = tween(durationMillis = if (prefersReducedMotion) 0 else 900, delayMillis = if (prefersReducedMotion) 0 else 140, easing = FastOutSlowInEasing),
        label = "splash_logo_scale"
    )

    // Notify host cleanly only after the real 100% fill has settled
    LaunchedEffect(isAppReady) {
        if (isAppReady) {
            delay(if (prefersReducedMotion) 150L else 460L)
            onFinished()
        }
    }

    val infinite = rememberInfiniteTransition(label = "splash_loop")
    val spinAngle by if (prefersReducedMotion) {
        remember { mutableStateOf(24f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ball_spin"
        )
    }
    val ringBlueAngle by if (prefersReducedMotion) {
        remember { mutableStateOf(0f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring_blue"
        )
    }
    val ringPinkAngle by if (prefersReducedMotion) {
        remember { mutableStateOf(120f) }
    } else {
        infinite.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring_pink"
        )
    }
    val pulse by if (prefersReducedMotion) {
        remember { mutableStateOf(0.5f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambient_pulse"
        )
    }

    val statusText = when {
        animatedProgress < 0.25f -> "Preparing the pitch..."
        animatedProgress < 0.55f -> "Loading teams..."
        animatedProgress < 0.85f -> "Connecting to live matches..."
        else -> "Getting everything ready..."
    }
    val percent = (animatedProgress * 100f).roundToInt().let { p ->
        if (!isAppReady && p >= 100) 99 else p.coerceIn(0, 100)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_splash_stadium_1798112452891)
    } else {
        null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SplashBg)
    ) {
        val isCompactHeight = maxHeight < 520.dp
        val heroSize = if (isCompactHeight) 148.dp else (minOf(maxWidth, maxHeight) * 0.52f).coerceIn(180.dp, 248.dp)
        val logoSize = if (isCompactHeight) 52.dp else 74.dp

        // 1. Night Football Stadium Backdrop (Async Coil 2)
        AsyncImage(
            model = R.drawable.img_splash_stadium_1798112452891,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val zoom = if (prefersReducedMotion) 1f else 1.04f - (lightsAlpha * 0.04f)
                    scaleX = zoom
                    scaleY = zoom
                    alpha = 0.65f + (lightsAlpha * 0.35f)
                }
        )

        // 2. Smooth Deep-Black Vignette & Floodlight Atmosphere
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top & bottom cinema vignette so logo and progress bar stay ultra-legible
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SplashBg.copy(alpha = 0.88f),
                        SplashBg.copy(alpha = 0.32f),
                        SplashBg.copy(alpha = 0.42f),
                        SplashBg.copy(alpha = 0.94f)
                    )
                )
            )

            // Left & right volumetric floodlight cones illuminating smoothly
            val beamAlpha = (0.08f + pulse * 0.05f) * lightsAlpha
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SplashSky.copy(alpha = beamAlpha * 1.45f), Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.24f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.16f, size.height * 0.24f),
                radius = size.width * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SplashBlue.copy(alpha = beamAlpha * 1.35f), Color.Transparent),
                    center = Offset(size.width * 0.84f, size.height * 0.24f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.84f, size.height * 0.24f),
                radius = size.width * 0.65f
            )
            // Subtle pink horizon glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SplashPink.copy(alpha = (0.06f + pulse * 0.03f) * lightsAlpha), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.48f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.48f),
                radius = size.width * 0.55f
            )
        }

        // 3. Foreground Content (Adaptive safe-area vertical stack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 16.dp else 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle championship pill
            Text(
                text = "INTERNATIONAL FOOTBALL PLATFORM",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 2.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = SplashSky.copy(alpha = 0.78f * logoAlpha),
                textAlign = TextAlign.Center
            )

            // Centerpiece: 3D Rotating Football + Energy Rings + Particles + Logo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(heroSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val ballRadius = size.minDimension * 0.28f
                        val hoverOffset = if (prefersReducedMotion) 0f else (sin(pulse * PI.toFloat()) * 4.dp.toPx())

                        // Soft floating ground shadow
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(SplashBlue.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(center.x, center.y + ballRadius * 1.48f),
                                radius = ballRadius * 1.2f
                            ),
                            topLeft = Offset(center.x - ballRadius * 1.05f, center.y + ballRadius * 1.25f),
                            size = androidx.compose.ui.geometry.Size(ballRadius * 2.1f, ballRadius * 0.42f)
                        )

                        // Ambient core halo behind ball
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SplashBlue.copy(alpha = 0.22f + pulse * 0.08f),
                                    SplashPink.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = Offset(center.x, center.y - hoverOffset),
                                radius = ballRadius * 2.0f
                            ),
                            center = Offset(center.x, center.y - hoverOffset),
                            radius = ballRadius * 2.0f
                        )

                        // Back half of orbiting particles
                        drawOrbitalParticles(
                            center = Offset(center.x, center.y - hoverOffset),
                            baseRadius = ballRadius * 1.45f,
                            spinDeg = ringBlueAngle,
                            frontOnly = false
                        )

                        // Outer electric blue energy ring
                        drawEnergyRing(
                            center = Offset(center.x, center.y - hoverOffset),
                            radiusX = ballRadius * 1.56f,
                            radiusY = ballRadius * 0.56f,
                            tiltDeg = -22f,
                            phaseDeg = ringBlueAngle,
                            primaryColor = SplashBlue,
                            highlightColor = SplashSky,
                            strokePx = 2.8.dp.toPx()
                        )

                        // Secondary subtle pink energy ring
                        drawEnergyRing(
                            center = Offset(center.x, center.y - hoverOffset),
                            radiusX = ballRadius * 1.40f,
                            radiusY = ballRadius * 0.48f,
                            tiltDeg = 28f,
                            phaseDeg = ringPinkAngle,
                            primaryColor = SplashPink.copy(alpha = 0.85f),
                            highlightColor = Color(0xFFFF82C4),
                            strokePx = 1.9.dp.toPx()
                        )

                        // Realistic 3D-shaded rotating football
                        drawRotatingFootball3D(
                            center = Offset(center.x, center.y - hoverOffset),
                            radius = ballRadius,
                            yawDeg = spinAngle,
                            pitchDeg = 18f
                        )

                        // Front half of orbiting particles
                        drawOrbitalParticles(
                            center = Offset(center.x, center.y - hoverOffset),
                            baseRadius = ballRadius * 1.45f,
                            spinDeg = ringBlueAngle,
                            frontOnly = true
                        )
                    }
                }

                Spacer(Modifier.height(if (isCompactHeight) 6.dp else 14.dp))

                // Centered SG FOOTBALL logo & brand mark
                Image(
                    painter = painterResource(id = R.drawable.sg_football_logo),
                    contentDescription = "SG Football logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(logoSize)
                        .alpha(logoAlpha)
                        .scale(logoScale)
                )
                Spacer(Modifier.height(if (isCompactHeight) 6.dp else 10.dp))
                Text(
                    text = "SG FOOTBALL",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (isCompactHeight) 24.sp else 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.2.sp
                    ),
                    color = Color.White,
                    modifier = Modifier
                        .alpha(logoAlpha)
                        .scale(logoScale)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "YOUR GAME. YOUR PASSION. YOUR FOOTBALL.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isCompactHeight) 9.sp else 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp
                    ),
                    color = SplashSky.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(logoAlpha)
                )
            }

            // Bottom Loading Bar with moving football icon + dynamic text
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .padding(bottom = if (isCompactHeight) 4.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = SplashSky
                    )
                }
                Spacer(Modifier.height(10.dp))
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val trackWidthPx = constraints.maxWidth.toFloat()
                    val ballIconSize = 18.dp
                    val barHeight = 6.dp

                    // Track background
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    // Glowing gradient fill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                            .height(barHeight)
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(SplashBlue, SplashSky, SplashPink)
                                )
                            )
                    )
                    // Small rotating football icon riding along the progress head
                    val iconSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { ballIconSize.toPx() }
                    val xPos = ((trackWidthPx - iconSizePx) * animatedProgress.coerceIn(0f, 1f)).roundToInt()
                    Canvas(
                        modifier = Modifier
                            .offset { IntOffset(xPos, 0) }
                            .size(ballIconSize)
                    ) {
                        drawCircle(color = SplashBlue.copy(alpha = 0.45f), radius = size.minDimension * 0.68f)
                        drawRotatingFootball3D(
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.48f,
                            yawDeg = animatedProgress * 720f + spinAngle * 0.5f,
                            pitchDeg = 14f
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawEnergyRing(
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    tiltDeg: Float,
    phaseDeg: Float,
    primaryColor: Color,
    highlightColor: Color,
    strokePx: Float
) {
    rotate(degrees = tiltDeg, pivot = center) {
        drawOval(
            color = primaryColor.copy(alpha = 0.22f),
            topLeft = Offset(center.x - radiusX, center.y - radiusY),
            size = androidx.compose.ui.geometry.Size(radiusX * 2f, radiusY * 2f),
            style = Stroke(width = strokePx * 0.7f)
        )
        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color.Transparent,
                    primaryColor.copy(alpha = 0.45f),
                    highlightColor,
                    Color.Transparent
                ),
                center = center
            ),
            startAngle = phaseDeg,
            sweepAngle = 190f,
            useCenter = false,
            topLeft = Offset(center.x - radiusX, center.y - radiusY),
            size = androidx.compose.ui.geometry.Size(radiusX * 2f, radiusY * 2f),
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        val rad = Math.toRadians((phaseDeg + 188f).toDouble())
        val nodeX = center.x + (cos(rad) * radiusX).toFloat()
        val nodeY = center.y + (sin(rad) * radiusY).toFloat()
        drawCircle(color = highlightColor.copy(alpha = 0.45f), radius = strokePx * 2.4f, center = Offset(nodeX, nodeY))
        drawCircle(color = Color.White, radius = strokePx * 1.15f, center = Offset(nodeX, nodeY))
    }
}

private fun DrawScope.drawOrbitalParticles(
    center: Offset,
    baseRadius: Float,
    spinDeg: Float,
    frontOnly: Boolean
) {
    val radBase = Math.toRadians(spinDeg.toDouble()).toFloat()
    FOOTBALL_PARTICLES.forEach { p ->
        val angle = p.angleOffset + radBase * p.speedFactor
        val z = sin(angle)
        val isFront = z >= 0f
        if (isFront != frontOnly) return@forEach
        val x = center.x + cos(angle) * baseRadius * p.radiusFactor
        val y = center.y + sin(angle * 1.5f + p.phase) * baseRadius * p.yAmplitude
        val depthScale = 0.65f + (z + 1f) * 0.25f
        val r = p.sizeDp.dp.toPx() * depthScale
        val c = if (p.isPink) SplashPink else SplashSky
        drawCircle(color = c.copy(alpha = (0.35f + (z + 1f) * 0.25f).coerceIn(0.2f, 0.85f)), radius = r * 1.8f, center = Offset(x, y))
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = r * 0.6f, center = Offset(x, y))
    }
}

private fun DrawScope.drawRotatingFootball3D(
    center: Offset,
    radius: Float,
    yawDeg: Float,
    pitchDeg: Float
) {
    val yaw = Math.toRadians(yawDeg.toDouble()).toFloat()
    val pitch = Math.toRadians(pitchDeg.toDouble()).toFloat()
    val cy = cos(yaw); val sy = sin(yaw)
    val cp = cos(pitch); val sp = sin(pitch)

    fun rotate3D(v: Vec3): Vec3 {
        val x1 = v.x * cy + v.z * sy
        val z1 = -v.x * sy + v.z * cy
        val y2 = v.y * cp - z1 * sp
        val z2 = v.y * sp + z1 * cp
        return Vec3(x1, y2, z2)
    }

    // Main leather sphere body with dramatic top-left stadium lighting
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFDCE7F3),
                Color(0xFF7B93AC),
                Color(0xFF1A2535),
                Color(0xFF0A111A)
            ),
            center = Offset(center.x - radius * 0.34f, center.y - radius * 0.36f),
            radius = radius * 1.48f
        ),
        radius = radius,
        center = center
    )

    val rotated = FOOTBALL_PENTAGON_CENTERS.map { rotate3D(it) }

    // Draw subtle panel seam lines connecting adjacent pentagons on the front hemisphere
    val seamColor = Color(0xFF283547).copy(alpha = 0.45f)
    for (i in rotated.indices) {
        val a = rotated[i]
        if (a.z < -0.15f) continue
        for (j in i + 1 until rotated.size) {
            val b = rotated[j]
            if (b.z < -0.15f) continue
            val dx = a.x - b.x; val dy = a.y - b.y; val dz = a.z - b.z
            if (dx * dx + dy * dy + dz * dz < 1.25f) {
                drawLine(
                    color = seamColor,
                    start = Offset(center.x + a.x * radius, center.y - a.y * radius),
                    end = Offset(center.x + b.x * radius, center.y - b.y * radius),
                    strokeWidth = radius * 0.025f
                )
            }
        }
    }

    // Draw foreshortened classic pentagon patches on the visible hemisphere
    val pentPath = Path()
    rotated.forEach { n ->
        if (n.z <= -0.1f) return@forEach
        val patchAlpha = ((n.z + 0.1f) / 1.1f).coerceIn(0f, 1f)
        // Build orthonormal tangent basis (u, v) perpendicular to normal n
        val up = if (kotlin.math.abs(n.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
        val ux = up.y * n.z - up.z * n.y
        val uy = up.z * n.x - up.x * n.z
        val uz = up.x * n.y - up.y * n.x
        val uLen = sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(0.001f)
        val u = Vec3(ux / uLen, uy / uLen, uz / uLen)
        val v = Vec3(n.y * u.z - n.z * u.y, n.z * u.x - n.x * u.z, n.x * u.y - n.y * u.x)

        val patchR = 0.29f
        pentPath.reset()
        for (k in 0 until 5) {
            val a = (k * 2.0 * PI / 5.0).toFloat()
            val px = n.x + (u.x * cos(a) + v.x * sin(a)) * patchR
            val py = n.y + (u.y * cos(a) + v.y * sin(a)) * patchR
            val pz = n.z + (u.z * cos(a) + v.z * sin(a)) * patchR
            val pLen = sqrt(px * px + py * py + pz * pz).coerceAtLeast(0.001f)
            val sx = center.x + (px / pLen) * radius
            val sy = center.y - (py / pLen) * radius
            if (k == 0) pentPath.moveTo(sx, sy) else pentPath.lineTo(sx, sy)
        }
        pentPath.close()

        val darkShade = if (n.y > 0.2f && n.x < 0.2f) Color(0xFF1A222E) else Color(0xFF0A0F17)
        drawPath(path = pentPath, color = darkShade.copy(alpha = (0.85f * patchAlpha + 0.1f).coerceIn(0f, 0.96f)))
    }

    // Specular sky-blue & subtle pink rim light accents so the sphere pops on dark stadium bg
    drawArc(
        color = SplashSky.copy(alpha = 0.52f),
        startAngle = 195f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
        style = Stroke(width = radius * 0.055f, cap = StrokeCap.Round)
    )
    drawArc(
        color = SplashPink.copy(alpha = 0.34f),
        startAngle = 22f,
        sweepAngle = 58f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
        style = Stroke(width = radius * 0.045f, cap = StrokeCap.Round)
    )

    // Crisp dark rim contour
    drawCircle(
        color = Color(0xFF06090F).copy(alpha = 0.65f),
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.03f)
    )
}
