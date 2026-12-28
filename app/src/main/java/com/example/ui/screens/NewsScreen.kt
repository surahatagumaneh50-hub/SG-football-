package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.NewsArticle
import com.example.data.model.NewsArticleDoc
import com.example.data.model.NewsCategories
import com.example.data.model.PlatformAdDoc
import com.example.data.model.SgAdPlacement
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SgAdSlotBanner
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgWarningYellow

@Composable
fun NewsScreen(
    articles: List<NewsArticle>,
    activeAds: List<PlatformAdDoc> = emptyList(),
    onAdImpression: (String) -> Unit = {},
    onAdClick: (PlatformAdDoc) -> Unit = {},
    publisherArticles: List<NewsArticleDoc> = emptyList(),
    bookmarkedIds: Set<String> = emptySet(),
    favoriteTeamIds: Set<String> = emptySet(),
    favoritePlayerIds: Set<String> = emptySet(),
    onToggleBookmark: (NewsArticleDoc) -> Unit = {},
    onOpenArticle: (NewsArticleDoc) -> Unit = {},
    canOpenPublisherStudio: Boolean = false,
    onOpenPublisherStudio: () -> Unit = {}
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val categories = remember { listOf("All", "For You", "Saved") + NewsCategories.defaults }
    var selectedCategory by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }
    var readingArticle by remember { mutableStateOf<NewsArticle?>(null) }
    var readingPubArticle by remember { mutableStateOf<NewsArticleDoc?>(null) }

    val filteredLegacy = remember(articles, selectedCategory, query) {
        if (selectedCategory == "Saved") emptyList()
        else articles.filter { a ->
            (selectedCategory == "All" || selectedCategory == "For You" || a.category.equals(selectedCategory, ignoreCase = true)) &&
                (query.isBlank() || a.title.contains(query, ignoreCase = true) || a.summary.contains(query, ignoreCase = true))
        }
    }

    val filteredPub = remember(publisherArticles, selectedCategory, query, bookmarkedIds, favoriteTeamIds, favoritePlayerIds) {
        publisherArticles.filter { a ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Saved" -> a.id in bookmarkedIds
                "For You" -> a.featuredFlag || a.relatedTeamId in favoriteTeamIds || a.relatedPlayerId in favoritePlayerIds || true
                else -> a.category.equals(selectedCategory, ignoreCase = true)
            }
            val qOk = query.isBlank() ||
                a.title.contains(query, ignoreCase = true) ||
                a.subtitle.contains(query, ignoreCase = true) ||
                a.content.contains(query, ignoreCase = true) ||
                a.countryName.contains(query, ignoreCase = true) ||
                a.competitionName.contains(query, ignoreCase = true)
            catOk && qOk
        }
    }

    if (readingArticle != null) {
        val a = readingArticle!!
        AlertDialog(
            onDismissRequest = { readingArticle = null },
            title = { Text(a.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${a.category} · ${a.author} · ${a.dateLabel}", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                    Text(a.content, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { readingArticle = null }) { Text("Close") } }
        )
    }

    if (readingPubArticle != null) {
        val a = readingPubArticle!!
        AlertDialog(
            onDismissRequest = { readingPubArticle = null },
            title = { Text(a.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (a.coverImageUrl.startsWith("https://")) {
                        AsyncImage(
                            model = a.coverImageUrl,
                            contentDescription = a.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text(
                        listOfNotNull(a.category, a.authorName, a.countryName.takeIf { it.isNotBlank() }, a.competitionName.takeIf { it.isNotBlank() }).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = SgPrimaryBlue
                    )
                    if (a.subtitle.isNotBlank()) {
                        Text(a.subtitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(a.content, style = MaterialTheme.typography.bodyMedium)
                    if (a.videoUrl.startsWith("https://")) {
                        OutlinedButton(onClick = { runCatching { uriHandler.openUri(a.videoUrl) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = SgPrimaryBlue)
                            Spacer(Modifier.width(6.dp))
                            Text("Watch Highlight Video")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { readingPubArticle = null }) { Text("Close") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Football News", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                if (canOpenPublisherStudio) {
                    TextButton(onClick = onOpenPublisherStudio) { Text("Publisher Studio") }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search news, country or competition...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SgPrimaryBlue,
                            selectedLabelColor = Color(0xFF001423)
                        )
                    )
                }
            }
        }

        if (activeAds.isNotEmpty()) {
            item {
                SgAdSlotBanner(
                    ads = activeAds,
                    placement = SgAdPlacement.NEWS,
                    onImpression = onAdImpression,
                    onClickAd = onAdClick
                )
            }
        }

        if (filteredPub.isEmpty() && filteredLegacy.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Default.Newspaper,
                    title = "No Published News Yet",
                    subtitle = "Original football news articles published by SG Football administrators and publishers will appear here."
                )
            }
        }

        items(filteredPub, key = { "pub_${it.id}" }) { a ->
            val saved = a.id in bookmarkedIds
            Surface(
                onClick = {
                    readingPubArticle = a
                    onOpenArticle(a)
                },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (a.featuredFlag) SgWarningYellow.copy(alpha = 0.6f) else SgPrimaryBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (a.coverImageUrl.startsWith("https://")) {
                        AsyncImage(
                            model = a.coverImageUrl,
                            contentDescription = a.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(160.dp)
                        )
                    }
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                (if (a.featuredFlag) "FEATURED · " else "") + a.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (a.featuredFlag) SgWarningYellow else SgPrimaryBlue,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${a.viewsCount} views", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(a.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        Text(a.summary.ifBlank { a.subtitle }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("By ${a.authorName}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onToggleBookmark(a) }) {
                                Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "Bookmark", tint = if (saved) SgWarningYellow else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${a.title} — SG Football")
                                }
                                context.startActivity(Intent.createChooser(send, "Share Article"))
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = SgSecondaryBlue)
                            }
                        }
                    }
                }
            }
        }

        items(filteredLegacy, key = { it.id }) { a ->
            val accent = parseHexColor(a.accentHex, SgPrimaryBlue)
            Surface(
                onClick = { readingArticle = a },
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, accent.copy(alpha = 0.14f))))
                        .padding(14.dp)
                ) {
                    Row {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(68.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accent)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(a.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                                Text(a.dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(a.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text(a.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text("By ${a.author} · Tap to read", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                        }
                    }
                }
            }
        }
    }
}
