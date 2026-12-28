package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OnlinePrediction
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.OnlinePrediction
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppStrings
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

fun parseHexColor(hex: String, fallback: Color = SgPrimaryBlue): Color = try {
    val clean = hex.trim().removePrefix("#")
    Color(android.graphics.Color.parseColor("#$clean"))
} catch (_: Exception) {
    fallback
}

@Composable
fun SgBrandHeader(
    strings: AppStrings,
    unreadCount: Int,
    userInitial: String?,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.testTag("header_menu_button")
        ) {
            Icon(Icons.Default.Menu, contentDescription = "Open menu", tint = MaterialTheme.colorScheme.onBackground)
        }

        Image(
            painter = painterResource(id = R.drawable.sg_football_logo),
            contentDescription = "SG Football logo",
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Football",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.2.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                color = SgSecondaryBlue,
                maxLines = 1
            )
        }

        IconButton(
            onClick = onSearchClick,
            modifier = Modifier.testTag("header_search_button")
        ) {
            Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onBackground)
        }

        IconButton(
            onClick = onNotificationsClick,
            modifier = Modifier.testTag("header_notifications_button")
        ) {
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge(containerColor = SgLiveRed, contentColor = Color.White) {
                            Text(if (unreadCount > 9) "9+" else "$unreadCount", fontSize = 9.sp)
                        }
                    }
                }
            ) {
                Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onProfileClick)
                .testTag("header_profile_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(SgPrimaryBlue, SgAccentBlue)))
                    .border(1.5.dp, SgSecondaryBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!userInitial.isNullOrBlank()) {
                    Text(userInitial.take(1).uppercase(), style = MaterialTheme.typography.labelLarge, color = Color.White)
                } else {
                    Icon(Icons.Default.Person, contentDescription = "Profile", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

data class QuickNavChip(val route: String, val label: String, val icon: ImageVector)

@Composable
fun SgQuickNavStrip(
    strings: AppStrings,
    currentRoute: String,
    onSelect: (String) -> Unit
) {
    val items = listOf(
        QuickNavChip("home", strings.navHome, Icons.Default.Home),
        QuickNavChip("matches", strings.navMatches, Icons.Default.SportsSoccer),
        QuickNavChip("polls", "Polls", Icons.Default.HowToVote),
        QuickNavChip("fantasy", "Fantasy", Icons.Default.EmojiEvents),
        QuickNavChip("tournaments", strings.navTournaments, Icons.Default.EmojiEvents),
        QuickNavChip("live_tv", strings.navLiveTv, Icons.Default.LiveTv),
        QuickNavChip("news", strings.navNews, Icons.Default.Newspaper),
        QuickNavChip("profile", strings.navMore, Icons.Default.MoreHoriz)
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items) { item ->
            val selected = currentRoute == item.route
            Surface(
                onClick = { onSelect(item.route) },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, if (selected) SgSecondaryBlue else MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .height(54.dp)
                    .width(74.dp)
                    .testTag("quick_nav_${item.route}")
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            if (selected) {
                                Brush.verticalGradient(listOf(SgSecondaryBlue, SgPrimaryBlue, SgAccentBlue))
                            } else {
                                Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = SgWarningYellow,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = leadingTint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(15.dp))
            }
        }
    }
}

data class BottomNavItem(val route: String, val label: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector)

@Composable
fun SgBottomNavBar(
    strings: AppStrings,
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        BottomNavItem("home", strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        BottomNavItem("tournaments", strings.navTournaments, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
        BottomNavItem("predictions", "Predict", Icons.Filled.OnlinePrediction, Icons.Outlined.OnlinePrediction),
        BottomNavItem("live_tv", strings.navLiveTv, Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
        BottomNavItem("news", strings.navNews, Icons.Filled.Newspaper, Icons.Outlined.Newspaper),
        BottomNavItem("profile", strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
    )
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outline)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route || (item.route == "home" && currentRoute == "matches")
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable { onNavigate(item.route) }
                            .testTag("bottom_nav_${item.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(Brush.horizontalGradient(listOf(SgAccentBlue, SgSecondaryBlue, SgAccentBlue)))
                            )
                            Spacer(Modifier.height(6.dp))
                        } else {
                            Spacer(Modifier.height(9.dp))
                        }
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = if (selected) SgPrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) SgPrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SgSideNavRail(
    strings: AppStrings,
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        BottomNavItem("home", strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        BottomNavItem("matches", strings.navMatches, Icons.Filled.SportsSoccer, Icons.Filled.SportsSoccer),
        BottomNavItem("polls", "Polls", Icons.Filled.HowToVote, Icons.Filled.HowToVote),
        BottomNavItem("fantasy", "Fantasy", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
        BottomNavItem("tournaments", strings.navTournaments, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
        BottomNavItem("predictions", "Predict", Icons.Filled.OnlinePrediction, Icons.Outlined.OnlinePrediction),
        BottomNavItem("live_tv", strings.navLiveTv, Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
        BottomNavItem("news", strings.navNews, Icons.Filled.Newspaper, Icons.Outlined.Newspaper),
        BottomNavItem("profile", strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
    )
    NavigationRail(
        containerColor = SgBgSecondary,
        contentColor = SgTextMain
    ) {
        Spacer(Modifier.height(16.dp))
        Image(
            painter = painterResource(id = R.drawable.sg_football_logo),
            contentDescription = "SG Football",
            modifier = Modifier.size(40.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(16.dp))
        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                label = { Text(item.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = SgPrimaryBlue,
                    selectedTextColor = SgPrimaryBlue,
                    indicatorColor = SgCard,
                    unselectedIconColor = SgTextSecondary,
                    unselectedTextColor = SgTextSecondary
                )
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SgCard)
                .border(1.dp, SgBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                color = SgPrimaryBlue
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF001423),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}
