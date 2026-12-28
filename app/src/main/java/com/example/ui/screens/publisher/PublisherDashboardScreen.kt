package com.example.ui.screens.publisher

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ArticleStatus
import com.example.data.model.NewsArticleDoc
import com.example.data.model.NewsCategories
import com.example.data.model.PublishedImageDoc
import com.example.data.model.PublishedVideoDoc
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublisherDashboardScreen(
    myArticles: List<NewsArticleDoc>,
    myVideos: List<PublishedVideoDoc>,
    myImages: List<PublishedImageDoc>,
    canPublishDirect: Boolean,
    uploadProgress: Float,
    onBack: () -> Unit,
    onSaveArticle: (NewsArticleDoc, ArticleStatus, Uri?) -> Unit,
    onUploadImage: (title: String, caption: String, category: String, uri: Uri) -> Unit,
    onAddVideo: (title: String, desc: String, category: String, videoUrl: String, thumbUrl: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val tabs = listOf("Overview", "Create News", "My Articles", "Media Library", "Analytics")
    var selectedTab by remember { mutableIntStateOf(0) }
    var statusFilter by remember { mutableStateOf("ALL") }

    // Article editor state
    var editId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(NewsCategories.defaults.first()) }
    var countryName by remember { mutableStateOf("") }
    var competitionName by remember { mutableStateOf("") }
    var tagsRaw by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }

    // Media library state
    var imgTitle by remember { mutableStateOf("") }
    var vidTitle by remember { mutableStateOf("") }
    var vidUrl by remember { mutableStateOf("") }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedCoverUri = uri
    }
    val galleryImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUploadImage(imgTitle.ifBlank { "Editorial Photo" }, "", "Editorial", uri)
            imgTitle = ""
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("publisher_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Icon(Icons.Default.EditNote, contentDescription = null, tint = Color(0xFFFF1493), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Publisher Studio", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    if (canPublishDirect) "Direct Publish Mode Enabled" else "Approval Required Mode",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canPublishDirect) SgSuccessGreen else SgWarningYellow
                )
            }
        }

        if (uploadProgress > 0f) {
            LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tabs.indices.toList()) { idx ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(tabs[idx]) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFF1493), selectedLabelColor = Color.White),
                    modifier = Modifier.testTag("publisher_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> { // Overview
                    item {
                        val totalViews = myArticles.sumOf { it.viewsCount }
                        val published = myArticles.count { it.status == ArticleStatus.PUBLISHED.name }
                        val drafts = myArticles.count { it.status == ArticleStatus.DRAFT.name }
                        val pending = myArticles.count { it.status == ArticleStatus.PENDING_REVIEW.name }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Publisher Overview", style = MaterialTheme.typography.titleMedium, color = SgPrimaryBlue)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    PubStat("Published", published.toString(), SgSuccessGreen)
                                    PubStat("Pending", pending.toString(), SgWarningYellow)
                                    PubStat("Drafts", drafts.toString(), SgSecondaryBlue)
                                    PubStat("Views", totalViews.toString(), Color(0xFFFF1493))
                                }
                                Button(onClick = { selectedTab = 1 }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Write New Article")
                                }
                            }
                        }
                    }
                }
                1 -> { // Create / Edit News
                    item {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle / Summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Text("Category", style = MaterialTheme.typography.labelLarge, color = SgPrimaryBlue)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            NewsCategories.defaults.forEach { cat ->
                                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            label = { Text("Article Content *") },
                            minLines = 5,
                            maxLines = 10,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = countryName, onValueChange = { countryName = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = competitionName, onValueChange = { competitionName = it }, label = { Text("Competition") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        OutlinedTextField(value = tagsRaw, onValueChange = { tagsRaw = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("Cover Image URL (or pick below)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (pickedCoverUri != null) "Cover Image Selected" else "Upload Cover Image")
                        }
                    }
                    item {
                        OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Optional Video Highlight URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        val buildDoc = {
                            NewsArticleDoc(
                                id = editId,
                                title = title.trim(),
                                subtitle = subtitle.trim(),
                                summary = subtitle.trim().ifBlank { content.trim().take(180) },
                                content = content.trim(),
                                coverImageUrl = coverUrl.trim(),
                                videoUrl = videoUrl.trim(),
                                category = category,
                                countryName = countryName.trim(),
                                competitionName = competitionName.trim(),
                                tags = tagsRaw.split(',').map { it.trim() }.filter { it.isNotBlank() }
                            )
                        }
                        val resetEditor = {
                            editId = ""; title = ""; subtitle = ""; content = ""; countryName = ""; competitionName = ""; tagsRaw = ""; videoUrl = ""; coverUrl = ""; pickedCoverUri = null
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onSaveArticle(buildDoc(), ArticleStatus.DRAFT, pickedCoverUri); resetEditor() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Save Draft") }
                            Button(
                                onClick = {
                                    val target = if (canPublishDirect) ArticleStatus.PUBLISHED else ArticleStatus.PENDING_REVIEW
                                    onSaveArticle(buildDoc(), target, pickedCoverUri)
                                    resetEditor()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("publisher_submit_article_button")
                            ) { Text(if (canPublishDirect) "Publish Now" else "Submit Review") }
                        }
                    }
                }
                2 -> { // My Articles
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("ALL", "DRAFT", "PENDING_REVIEW", "SCHEDULED", "PUBLISHED", "REJECTED")) { st ->
                                FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st.replace('_', ' ')) })
                            }
                        }
                    }
                    val filtered = myArticles.filter { statusFilter == "ALL" || it.status == statusFilter }
                    if (filtered.isEmpty()) {
                        item { Text("No articles in this category.", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(filtered, key = { it.id }) { a ->
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(a.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        Text(a.status.replace('_', ' '), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
                                    }
                                    Text("${a.category} · ${a.viewsCount} views · ${a.bookmarksCount} bookmarks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (a.rejectionReason.isNotBlank()) {
                                        Text("Rejection note: ${a.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF304F))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = {
                                            editId = a.id; title = a.title; subtitle = a.subtitle; content = a.content; category = a.category
                                            countryName = a.countryName; competitionName = a.competitionName; tagsRaw = a.tags.joinToString(", ")
                                            videoUrl = a.videoUrl; coverUrl = a.coverImageUrl
                                            selectedTab = 1
                                        }) { Text("Edit") }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> { // Media Library
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Upload Editorial Image", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                                OutlinedTextField(value = imgTitle, onValueChange = { imgTitle = it }, label = { Text("Photo Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { galleryImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick & Upload Photo")
                                }
                                Text("Uploaded images: ${myImages.size}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Highlight Video", style = MaterialTheme.typography.titleSmall, color = SgPrimaryBlue)
                                OutlinedTextField(value = vidTitle, onValueChange = { vidTitle = it }, label = { Text("Video Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = vidUrl, onValueChange = { vidUrl = it }, label = { Text("HTTPS Video URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onAddVideo(vidTitle, "", "Highlights", vidUrl, "")
                                        vidTitle = ""; vidUrl = ""
                                    },
                                    enabled = vidUrl.startsWith("https://"),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.VideoLibrary, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Video")
                                }
                                Text("Saved videos: ${myVideos.size}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                4 -> { // Analytics
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.BarChart, contentDescription = null, tint = SgSuccessGreen)
                                    Text("Your Content Analytics", style = MaterialTheme.typography.titleMedium)
                                }
                                Text("Total Articles: ${myArticles.size}", style = MaterialTheme.typography.bodyMedium)
                                Text("Total Article Views: ${myArticles.sumOf { it.viewsCount }}", style = MaterialTheme.typography.bodyMedium)
                                Text("Total Bookmarks: ${myArticles.sumOf { it.bookmarksCount }}", style = MaterialTheme.typography.bodyMedium)
                                Text("Total Videos: ${myVideos.size} · Total Images: ${myImages.size}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PubStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
