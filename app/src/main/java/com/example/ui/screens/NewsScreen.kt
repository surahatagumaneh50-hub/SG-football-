package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.data.model.NewsArticle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Newspaper
import com.example.data.model.PlatformAdDoc
import com.example.data.model.SgAdPlacement
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SgAdSlotBanner
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SgPrimaryBlue

@Composable
fun NewsScreen(
    articles: List<NewsArticle>,
    activeAds: List<PlatformAdDoc> = emptyList(),
    onAdImpression: (String) -> Unit = {},
    onAdClick: (PlatformAdDoc) -> Unit = {}
) {
    val categories = remember { listOf("All", "Breaking News", "Transfers", "Match Reports", "Tournament News") }
    var selectedCategory by remember { mutableStateOf("All") }
    var readingArticle by remember { mutableStateOf<NewsArticle?>(null) }

    val filtered = remember(articles, selectedCategory) {
        if (selectedCategory == "All") articles else articles.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    if (readingArticle != null) {
        val a = readingArticle!!
        AlertDialog(
            onDismissRequest = { readingArticle = null },
            title = { Text(a.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${a.category} · ${a.author} · ${a.dateLabel}", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                    Text(a.content, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { readingArticle = null }) { Text("Close") } }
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
            }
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

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Default.Newspaper,
                    title = "No Published News Yet",
                    subtitle = "Original football news articles published by SG Football administrators will appear here."
                )
            }
        }
        items(filtered, key = { it.id }) { a ->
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
