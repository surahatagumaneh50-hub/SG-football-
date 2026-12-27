package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiBlockType
import com.example.data.model.AiDisplayTarget
import com.example.data.model.AiFeatureBlock
import com.example.data.model.AiFeatureBlueprint
import com.example.data.model.AiFeatureDoc
import com.example.data.model.AiFeatureStatus
import com.example.data.model.SpecialMatchThemeConfig

private fun safeHex(hex: String, fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(hex.ifBlank { "#00A8FF" }))
} catch (_: Exception) {
    fallback
}

/**
 * Renders any published AI features matching a specific SG Football screen target.
 * Safe declarative Compose renderer — never runs downloaded code.
 */
@Composable
fun PublishedAiFeaturesSlot(
    features: List<AiFeatureDoc>,
    target: AiDisplayTarget,
    modifier: Modifier = Modifier,
    onActionClick: (AiFeatureDoc) -> Unit = {}
) {
    val matching = remember(features, target) {
        features.filter { doc ->
            doc.statusEnum == AiFeatureStatus.PUBLISHED &&
                doc.configuration.enabled &&
                doc.configuration.visibility != "ADMIN_ONLY" &&
                target.name in doc.configuration.displayTargets
        }
    }
    if (matching.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        matching.forEach { feature ->
            val bp = feature.parsedBlueprint() ?: return@forEach
            AiFeatureBlueprintPreview(
                blueprint = bp,
                compact = true,
                onCtaClick = { onActionClick(feature) }
            )
        }
    }
}

/**
 * Read-only visual overlay banner for a flagged Special Match inside MatchDetailScreen.
 * Never mutates official match scores, clocks, or statistics.
 */
@Composable
fun SpecialMatchThemeBanner(
    theme: SpecialMatchThemeConfig,
    homeShort: String,
    awayShort: String,
    modifier: Modifier = Modifier
) {
    val homeColor = safeHex(theme.homeColorHex, Color(0xFF004D98))
    val awayColor = safeHex(theme.awayColorHex, Color(0xFFFFC928))
    val bgColor = safeHex(theme.backgroundHex, Color(0xFF07101E))
    val accent = safeHex(theme.accentHex, Color(0xFFFFC928))

    val pulse = if (theme.animationStyle.equals("STATIC", true)) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "special_match_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
            label = "crest_scale"
        )
        anim
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(homeColor, accent, awayColor)))
    ) {
        Box(
            Modifier.background(
                Brush.horizontalGradient(listOf(homeColor.copy(alpha = 0.35f), bgColor, awayColor.copy(alpha = 0.35f)))
            ).padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .scale(if (theme.showAnimatedCrests) pulse else 1f)
                            .clip(CircleShape)
                            .background(homeColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(homeShort.take(3), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color.White)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.2f)) {
                            Text(
                                theme.featuredBadge.ifBlank { "SPECIAL MATCH" },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            theme.bannerTitle.ifBlank { "Featured Match Broadcast" },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .scale(if (theme.showAnimatedCrests) pulse else 1f)
                        .clip(CircleShape)
                        .background(awayColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(awayShort.take(3), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF0B1220))
                }
            }
        }
    }
}

/**
 * Isolated interactive preview & live renderer for an [AiFeatureBlueprint].
 */
@Composable
fun AiFeatureBlueprintPreview(
    blueprint: AiFeatureBlueprint,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onCtaClick: (String) -> Unit = {}
) {
    val theme = blueprint.theme
    val primary = safeHex(theme.primaryHex, Color(0xFF00A8FF))
    val secondary = safeHex(theme.secondaryHex, Color(0xFF38BDF8))
    val accent = safeHex(theme.accentHex, Color(0xFFFFC928))
    val bg = safeHex(theme.backgroundHex, Color(0xFF080B10))
    val surface = safeHex(theme.surfaceHex, Color(0xFF191F2A))
    val textColor = safeHex(theme.textHex, Color.White)

    val shimmerAlpha = if (theme.animationStyle.equals("STATIC", true)) {
        0.24f
    } else {
        val transition = rememberInfiniteTransition(label = "ai_bp_shimmer")
        val anim by transition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
            label = "alpha"
        )
        anim
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(primary.copy(alpha = shimmerAlpha), bg, secondary.copy(alpha = 0.10f))
                    )
                )
                .padding(if (compact) 12.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Feature badge + title header
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                ) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            theme.featuredBadge.ifBlank { "AI FEATURE" },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                            color = accent
                        )
                    }
                }
                Text(
                    blueprint.featureType.replace('_', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = secondary
                )
            }

            blueprint.specialMatchTheme?.let { smt ->
                SpecialMatchThemeBanner(theme = smt, homeShort = "HOM", awayShort = "AWY")
            }

            val blocksToShow = if (compact) blueprint.blocks.take(2) else blueprint.blocks
            blocksToShow.forEach { block ->
                AiBlockCard(
                    block = block,
                    surface = surface,
                    primary = primary,
                    accent = accent,
                    textColor = textColor,
                    onCtaClick = { onCtaClick(block.ctaLabel) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiBlockCard(
    block: AiFeatureBlock,
    surface: Color,
    primary: Color,
    accent: Color,
    textColor: Color,
    onCtaClick: () -> Unit
) {
    val blockType = AiBlockType.fromRaw(block.type)
    val blockAccent = safeHex(block.accentHex, primary)
    var selectedOption by remember(block.id) { mutableIntStateOf(-1) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, blockAccent.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    val icon = when (blockType) {
                        AiBlockType.TROPHY_SHOWCASE, AiBlockType.TOURNAMENT_BRACKET -> Icons.Default.EmojiEvents
                        AiBlockType.VOTING_CARD, AiBlockType.PREDICTION_POLL -> Icons.Default.HowToVote
                        AiBlockType.FEATURED_PLAYER -> Icons.Default.Star
                        AiBlockType.SPECIAL_SCOREBOARD -> Icons.Default.SportsSoccer
                        else -> Icons.Default.AutoAwesome
                    }
                    Icon(icon, contentDescription = null, tint = blockAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        block.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (block.badgeText.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(6.dp), color = blockAccent.copy(alpha = 0.2f)) {
                        Text(
                            block.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                            color = blockAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (block.subtitle.isNotBlank()) {
                Text(block.subtitle, style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.78f))
            }

            if (block.metrics.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    block.metrics.take(4).forEach { m ->
                        val mc = safeHex(m.accentHex, accent)
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, mc.copy(alpha = 0.3f))
                        ) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(m.value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = mc, maxLines = 1)
                                Text(m.label, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (block.options.isNotEmpty()) {
                if (blockType == AiBlockType.VOTING_CARD || blockType == AiBlockType.PREDICTION_POLL) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        block.options.take(5).forEachIndexed { idx, opt ->
                            val picked = selectedOption == idx
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedOption = idx },
                                shape = RoundedCornerShape(10.dp),
                                color = if (picked) blockAccent.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, if (picked) blockAccent else Color.White.copy(alpha = 0.12f))
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(opt, style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal), color = textColor)
                                    if (picked) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = blockAccent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        block.options.take(6).forEach { opt ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = blockAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, blockAccent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    opt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (block.ctaLabel.isNotBlank()) {
                Button(
                    onClick = onCtaClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = blockAccent, contentColor = Color(0xFF001423)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(block.ctaLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
