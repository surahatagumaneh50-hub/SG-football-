package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.DetailedPosition
import com.example.data.model.GlobalPlayerDoc
import com.example.data.model.GlobalTeamDoc
import com.example.data.model.ProfileHelpers
import com.example.data.model.ProfileMediaDoc
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgCardElevated
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow

fun shareProfileText(context: Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}

@Composable
fun TeamLogoCircle(
    name: String,
    shortName: String,
    logoUrl: String,
    primaryHex: String,
    size: Dp = 64.dp,
    borderColor: Color = SgBorder,
    borderWidth: Dp = 2.dp
) {
    val primary = parseHexColor(primaryHex, SgPrimaryBlue)
    val badgeText = shortName.ifBlank {
        name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }.ifBlank { "FC" }
    }.uppercase().take(3)

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(primary, SgAccentBlue)))
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (ProfileHelpers.isValidHttpsUrl(logoUrl)) {
            AsyncImage(
                model = logoUrl,
                contentDescription = "$name logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = badgeText,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.3f).coerceIn(11f, 28f).sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PlayerPortraitAvatar(
    fullName: String,
    photoUrl: String,
    shirtNumber: Long,
    primaryHex: String = "#00A8FF",
    size: Dp = 64.dp,
    showNumberBadge: Boolean = false
) {
    val accent = parseHexColor(primaryHex, SgPrimaryBlue)
    val initials = fullName.split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.take(1) }.uppercase().ifBlank { "P" }

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.85f), SgBgSecondary)))
                .border(2.dp, accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (ProfileHelpers.isValidHttpsUrl(photoUrl)) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$fullName portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (fullName.isNotBlank()) {
                Text(
                    text = initials,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.32f).coerceIn(12f, 34f).sp
                )
            } else {
                Icon(
                    Icons.Default.Person,
                    contentDescription = "Player",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
        if (showNumberBadge && shirtNumber > 0) {
            Surface(
                color = SgBgMain,
                shape = CircleShape,
                border = BorderStroke(1.5.dp, SgPrimaryBlue),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.36f).coerceIn(20.dp, 34.dp))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$shirtNumber",
                        color = SgPrimaryBlue,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (size.value * 0.14f).coerceIn(9f, 13f).sp
                    )
                }
            }
        }
    }
}

@Composable
fun VerifiedClubBadge(modifier: Modifier = Modifier) {
    Surface(
        color = SgPrimaryBlue.copy(alpha = 0.18f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Verified,
                contentDescription = "Verified",
                tint = SgSecondaryBlue,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Verified",
                color = SgSecondaryBlue,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ProfileStatCard(
    label: String,
    value: String,
    accentColor: Color = SgPrimaryBlue,
    modifier: Modifier = Modifier,
    subLabel: String? = null
) {
    Surface(
        color = SgCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SgBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SgTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (!subLabel.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SgTextSecondary.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun positionGroupColor(code: String): Color {
    val macro = DetailedPosition.toMacroPosition(code)
    return when (macro) {
        "GK" -> SgWarningYellow
        "DEF" -> SgSecondaryBlue
        "MID" -> SgSuccessGreen
        else -> SgLiveRed
    }
}

@Composable
fun PositionBadgeChip(
    code: String,
    isPrimary: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val clean = code.trim().uppercase()
    val tint = positionGroupColor(clean)
    val baseModifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Surface(
        color = if (isPrimary) tint.copy(alpha = 0.22f) else SgCardElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (isPrimary) tint.copy(alpha = 0.8f) else SgBorder),
        modifier = baseModifier
    ) {
        Text(
            text = clean,
            color = if (isPrimary) tint else SgTextSecondary,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isPrimary) FontWeight.ExtraBold else FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiPositionPickerGrid(
    primaryPosition: String,
    secondaryPositions: List<String>,
    onSelectPrimary: (String) -> Unit,
    onToggleSecondary: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Primary Position",
            style = MaterialTheme.typography.titleSmall,
            color = SgTextMain,
            fontWeight = FontWeight.Bold
        )
        DetailedPosition.GROUPS.forEach { (groupName, list) ->
            Text(
                text = groupName,
                style = MaterialTheme.typography.labelSmall,
                color = SgTextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                list.forEach { pos ->
                    val isPrim = primaryPosition.equals(pos.code, ignoreCase = true)
                    val color = positionGroupColor(pos.code)
                    FilterChip(
                        selected = isPrim,
                        onClick = { onSelectPrimary(pos.code) },
                        label = {
                            Text(
                                text = "${pos.code} · ${pos.fullName}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.25f),
                            selectedLabelColor = color,
                            containerColor = SgCard,
                            labelColor = SgTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isPrim,
                            borderColor = SgBorder,
                            selectedBorderColor = color
                        ),
                        modifier = Modifier.testTag("primary_pos_${pos.code.lowercase()}")
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Secondary Positions (Optional Multi-Select)",
            style = MaterialTheme.typography.titleSmall,
            color = SgTextMain,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DetailedPosition.entries
                .filterNot { it.code.equals(primaryPosition, ignoreCase = true) }
                .forEach { pos ->
                    val selected = secondaryPositions.any { it.equals(pos.code, ignoreCase = true) }
                    val color = positionGroupColor(pos.code)
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleSecondary(pos.code) },
                        label = { Text(pos.code, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.2f),
                            selectedLabelColor = color,
                            containerColor = SgCard,
                            labelColor = SgTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = SgBorder,
                            selectedBorderColor = color
                        )
                    )
                }
        }
    }
}

@Composable
fun ProfileImagePickerField(
    label: String,
    currentUrl: String,
    isUploading: Boolean,
    onPickUri: (Uri) -> Unit,
    onUrlChange: (String) -> Unit,
    isBanner: Boolean = false,
    testTagPrefix: String = "image_picker"
) {
    var localPreviewUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            localPreviewUri = uri
            onPickUri(uri)
        }
    }

    Surface(
        color = SgCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SgBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Image, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
            }

            // Live preview box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isBanner) 140.dp else 110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SgBgSecondary)
                    .border(1.dp, SgBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                val model: Any? = localPreviewUri ?: currentUrl.takeIf { ProfileHelpers.isValidHttpsUrl(it) }
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = "$label preview",
                        contentScale = if (isBanner) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = SgTextSecondary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("No image selected", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                    }
                }
                if (isUploading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = SgPrimaryBlue, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Uploading…", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isUploading,
                    border = BorderStroke(1.dp, SgPrimaryBlue),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_pick_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Photo", color = SgPrimaryBlue)
                }
                if (currentUrl.isNotBlank() || localPreviewUri != null) {
                    TextButton(
                        onClick = {
                            localPreviewUri = null
                            onUrlChange("")
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Clear", color = SgLiveRed)
                    }
                }
            }

            OutlinedTextField(
                value = currentUrl,
                onValueChange = onUrlChange,
                label = { Text("Or paste HTTPS image URL") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_url_input")
            )
        }
    }
}

@Composable
fun MediaGallerySection(
    items: List<ProfileMediaDoc>,
    canEdit: Boolean,
    isUploading: Boolean,
    onPickUpload: (Uri, (String) -> Unit) -> Unit,
    onAddMedia: (title: String, desc: String, mediaType: String, category: String, url: String) -> Unit,
    onDeleteMedia: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (canEdit) {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("add_profile_media_button")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add Photo / Video", fontWeight = FontWeight.Bold)
            }
        }

        if (items.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Image,
                title = "No media yet",
                subtitle = if (canEdit) "Upload match photos, gallery pictures, or highlight links." else "Gallery photos and videos will appear here."
            )
        } else {
            items.forEach { media ->
                Surface(
                    color = SgCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SgBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .background(SgBgSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (media.mediaType.equals("VIDEO", ignoreCase = true)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(SgPrimaryBlue.copy(alpha = 0.22f))
                                            .border(1.5.dp, SgPrimaryBlue, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Video", tint = SgPrimaryBlue, modifier = Modifier.size(30.dp))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(media.category.ifBlank { "Video Highlight" }, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                }
                            } else if (ProfileHelpers.isValidHttpsUrl(media.mediaUrl)) {
                                AsyncImage(
                                    model = media.mediaUrl,
                                    contentDescription = media.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Image, contentDescription = null, tint = SgTextSecondary, modifier = Modifier.size(36.dp))
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (media.mediaType.equals("VIDEO", true)) Icons.Default.Videocam else Icons.Default.Image,
                                        contentDescription = null,
                                        tint = SgSecondaryBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(media.category.ifBlank { media.mediaType }, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(media.title.ifBlank { "Untitled Media" }, style = MaterialTheme.typography.titleSmall, color = SgTextMain, fontWeight = FontWeight.Bold)
                                if (media.description.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(media.description, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (canEdit) {
                                IconButton(
                                    onClick = { onDeleteMedia(media.id) },
                                    modifier = Modifier.testTag("delete_media_${media.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete media", tint = SgLiveRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddProfileMediaDialog(
            isUploading = isUploading,
            onPickUpload = onPickUpload,
            onDismiss = { showAddDialog = false },
            onSave = { title, desc, type, cat, url ->
                onAddMedia(title, desc, type, cat, url)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddProfileMediaDialog(
    isUploading: Boolean,
    onPickUpload: (Uri, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, mediaType: String, category: String, url: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("PHOTO") }
    var category by remember { mutableStateOf("Match Photo") }
    var url by remember { mutableStateOf("") }

    val categories = if (mediaType == "VIDEO") {
        listOf("Highlight", "Goal Clip", "Training", "Interview")
    } else {
        listOf("Match Photo", "Team Photo", "Portrait", "Gallery")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgBgSecondary,
        title = { Text("Add Media", color = SgTextMain, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PHOTO", "VIDEO").forEach { t ->
                            FilterChip(
                                selected = mediaType == t,
                                onClick = {
                                    mediaType = t
                                    category = if (t == "VIDEO") "Highlight" else "Match Photo"
                                },
                                label = { Text(t) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.take(3).forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat, fontSize = 11.sp) })
                        }
                    }
                }
                item {
                    if (mediaType == "PHOTO") {
                        ProfileImagePickerField(
                            label = "Photo Upload",
                            currentUrl = url,
                            isUploading = isUploading,
                            onPickUri = { uri -> onPickUpload(uri) { uploaded -> url = uploaded } },
                            onUrlChange = { url = it },
                            isBanner = true,
                            testTagPrefix = "media_dialog"
                        )
                    } else {
                        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("HTTPS Video URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.ifBlank { category }, desc, mediaType, category, url) },
                enabled = ProfileHelpers.isValidHttpsUrl(url) && !isUploading,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423))
            ) {
                Text("Save Media")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SgTextSecondary) } }
    )
}

@Composable
fun TransferPlayerDialog(
    player: GlobalPlayerDoc,
    currentTeamId: String,
    currentTeamName: String,
    allTeams: List<GlobalTeamDoc>,
    onDismiss: () -> Unit,
    onConfirm: (toTeam: GlobalTeamDoc, newShirtNumber: Int, season: String, transferType: String, feeLabel: String, notes: String) -> Unit
) {
    val candidates = remember(allTeams, currentTeamId) { allTeams.filter { it.id != currentTeamId } }
    var selectedTeam by remember { mutableStateOf(candidates.firstOrNull()) }
    var shirtText by remember { mutableStateOf(player.shirtNumber.toString()) }
    var season by remember { mutableStateOf("2026/27") }
    var transferType by remember { mutableStateOf("PERMANENT") }
    var feeLabel by remember { mutableStateOf("Free Transfer") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgBgSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = SgPrimaryBlue)
                Spacer(Modifier.width(8.dp))
                Text("Transfer Player", color = SgTextMain, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            if (candidates.isEmpty()) {
                Text("No other global teams available to transfer ${player.fullName} into.", color = SgTextSecondary)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 420.dp)
                ) {
                    item {
                        Text(
                            text = "${player.fullName} from ${currentTeamName.ifBlank { "Free Agent" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SgSecondaryBlue
                        )
                        Text(
                            text = "Previous team history & match stats will be preserved.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SgTextSecondary
                        )
                    }
                    item {
                        Text("Select Destination Team", style = MaterialTheme.typography.labelMedium, color = SgTextMain, fontWeight = FontWeight.Bold)
                    }
                    items(candidates, key = { it.id }) { team ->
                        val isSel = selectedTeam?.id == team.id
                        Surface(
                            onClick = { selectedTeam = team },
                            color = if (isSel) SgPrimaryBlue.copy(alpha = 0.18f) else SgCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isSel) SgPrimaryBlue else SgBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TeamLogoCircle(team.name, team.shortName, team.logoUrl, team.primaryColorHex, size = 32.dp, borderWidth = 1.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(team.name, color = SgTextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(team.country.ifBlank { team.city }, color = SgTextSecondary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("PERMANENT", "LOAN", "FREE").forEach { t ->
                                FilterChip(selected = transferType == t, onClick = { transferType = t }, label = { Text(t, fontSize = 11.sp) })
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = shirtText,
                                onValueChange = { shirtText = it.filter(Char::isDigit).take(2) },
                                label = { Text("New #") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.4f)
                            )
                            OutlinedTextField(
                                value = season,
                                onValueChange = { season = it },
                                label = { Text("Season") },
                                singleLine = true,
                                modifier = Modifier.weight(0.6f)
                            )
                        }
                    }
                    item {
                        OutlinedTextField(value = feeLabel, onValueChange = { feeLabel = it }, label = { Text("Fee / Agreement") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            val dest = selectedTeam
            Button(
                onClick = {
                    if (dest != null) {
                        onConfirm(
                            dest,
                            shirtText.toIntOrNull()?.coerceIn(1, 99) ?: 10,
                            season.ifBlank { "2026/27" },
                            transferType,
                            feeLabel.ifBlank { "Free Transfer" },
                            notes
                        )
                    }
                },
                enabled = dest != null,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier.testTag("confirm_transfer_button")
            ) {
                Text("Confirm Transfer")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SgTextSecondary) } }
    )
}
