package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OnlinePrediction
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sports
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminNavSection
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary

fun AdminNavSection.icon(): ImageVector = when (this) {
    AdminNavSection.DASHBOARD -> Icons.Default.Dashboard
    AdminNavSection.LIVE_CONTROL -> Icons.Default.LiveTv
    AdminNavSection.LIVE_PREVIEW -> Icons.Default.BroadcastOnHome
    AdminNavSection.MATCHES -> Icons.Default.SportsSoccer
    AdminNavSection.GOALS_EVENTS -> Icons.Default.SportsScore
    AdminNavSection.PENALTIES -> Icons.Default.Flag
    AdminNavSection.TOURNAMENTS -> Icons.Default.EmojiEvents
    AdminNavSection.FIXTURE_GENERATOR -> Icons.Default.AutoFixHigh
    AdminNavSection.COMPETITIONS -> Icons.Default.Public
    AdminNavSection.TEAMS -> Icons.Default.Groups
    AdminNavSection.PLAYERS -> Icons.Default.Person
    AdminNavSection.DB_OVERVIEW -> Icons.Default.Dashboard
    AdminNavSection.DB_COUNTRIES -> Icons.Default.Flag
    AdminNavSection.DB_TEAMS -> Icons.Default.Groups
    AdminNavSection.DB_PLAYERS -> Icons.Default.Person
    AdminNavSection.REFEREES -> Icons.Default.Sports
    AdminNavSection.STANDINGS -> Icons.Default.Leaderboard
    AdminNavSection.STATISTICS -> Icons.Default.Analytics
    AdminNavSection.PREDICTION_MANAGEMENT -> Icons.Default.OnlinePrediction
    AdminNavSection.USERS_ROLES -> Icons.Default.AdminPanelSettings
    AdminNavSection.USERS -> Icons.Default.People
    AdminNavSection.ORGANIZATIONS -> Icons.Default.Public
    AdminNavSection.TEAM_OWNERSHIP -> Icons.Default.AdminPanelSettings
    AdminNavSection.REGISTRATION_REQUESTS -> Icons.Default.FactCheck
    AdminNavSection.SECURITY_CODES -> Icons.Default.Tune
    AdminNavSection.TOURNAMENT_ADMINS -> Icons.Default.AdminPanelSettings
    AdminNavSection.MEDIA_CENTER -> Icons.Default.PermMedia
    AdminNavSection.NEWS_ARTICLES -> Icons.AutoMirrored.Filled.Article
    AdminNavSection.PUBLISHER_DASHBOARD -> Icons.Default.EditNote
    AdminNavSection.CONTENT_REVIEWS -> Icons.Default.FactCheck
    AdminNavSection.POLLS_ADMIN -> Icons.Default.HowToVote
    AdminNavSection.FANTASY_ADMIN -> Icons.Default.SportsSoccer
    AdminNavSection.XP_ADMIN -> Icons.Default.MilitaryTech
    AdminNavSection.ADS_MANAGER -> Icons.Default.Campaign
    AdminNavSection.NOTIFICATIONS -> Icons.Default.NotificationsActive
    AdminNavSection.REPORTS -> Icons.Default.Report
    AdminNavSection.AI_BUILDER -> Icons.Default.AutoAwesome
    AdminNavSection.AI_CREATIONS -> Icons.Default.FolderSpecial
    AdminNavSection.AI_TEMPLATES -> Icons.Default.ViewCarousel
    AdminNavSection.AI_PREVIEW_TEST -> Icons.Default.PlayCircle
    AdminNavSection.AI_PUBLISHED -> Icons.Default.RocketLaunch
    AdminNavSection.AI_SETTINGS -> Icons.Default.Tune
    AdminNavSection.AI_ACTIVITY_LOGS -> Icons.Default.History
    AdminNavSection.FOOTBALL_API -> Icons.Default.Api
    AdminNavSection.AUDIT_LOGS -> Icons.Default.History
    AdminNavSection.PLATFORM_SETTINGS -> Icons.Default.Settings
}

fun parseHexColor(hex: String, fallback: Color = SgPrimaryBlue): Color = try {
    Color(android.graphics.Color.parseColor(hex.ifBlank { "#00A8FF" }))
} catch (_: Exception) {
    fallback
}

@Composable
fun AdminSectionHeader(
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun AdminCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SgBorder,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SgCard,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
fun AdminKpiCard(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(14.dp),
        color = SgBgSecondary,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = SgTextMain)
                Text(label, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun AdminStatusPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(5.dp))
            Text(text, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = color)
        }
    }
}

@Composable
fun AdminBarChart(
    items: List<Pair<String, Float>>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = (items.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            if (items.isEmpty()) return@Canvas
            val spacing = 18f
            val barWidth = ((size.width - spacing * (items.size + 1)) / items.size).coerceAtLeast(16f)
            items.forEachIndexed { idx, (_, value) ->
                val ratio = (value / maxVal).coerceIn(0.06f, 1f)
                val barHeight = (size.height - 16f) * ratio
                val left = spacing + idx * (barWidth + spacing)
                drawRoundRect(
                    color = SgBorder.copy(alpha = 0.4f),
                    topLeft = Offset(left, 8f),
                    size = Size(barWidth, size.height - 16f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - 8f - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            items.forEach { (lbl, v) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(v.toInt().toString(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun AdminDonutChart(
    segments: List<Triple<String, Float, Color>>,
    centerLabel: String,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(104.dp)) {
                var startAngle = -90f
                val stroke = Stroke(width = 18f, cap = StrokeCap.Butt)
                segments.forEach { (_, value, color) ->
                    val sweep = (value / total) * 360f
                    if (sweep > 0.5f) {
                        drawArc(color = color, startAngle = startAngle, sweepAngle = sweep, useCenter = false, style = stroke)
                        startAngle += sweep
                    }
                }
            }
            Text(centerLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = SgTextMain)
        }
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            segments.forEach { (label, value, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(8.dp))
                    Text("$label: ${value.toInt()}", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                }
            }
        }
    }
}
