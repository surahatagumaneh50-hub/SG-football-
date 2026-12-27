package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PlatformAdDoc
import com.example.data.model.SgAdMediaType
import com.example.data.model.SgAdPlacement
import com.example.data.model.SgAdStatus
import com.example.data.model.SgAdType
import com.example.data.model.SgBannerSize
import com.example.ui.components.SgAdBannerView
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import java.util.Locale

@Composable
fun AdminAdsSection(
    ads: List<PlatformAdDoc>,
    isBusy: Boolean,
    isUploadingMedia: Boolean,
    onUploadMedia: (Uri, isVideo: Boolean, onUrl: (String) -> Unit) -> Unit,
    onSaveAd: (
        existing: PlatformAdDoc?,
        title: String,
        headline: String,
        description: String,
        advertiserName: String,
        adType: SgAdType,
        bannerSize: SgBannerSize,
        customWidthDp: Int,
        customHeightDp: Int,
        mediaType: SgAdMediaType,
        mediaUrl: String,
        thumbnailUrl: String,
        ctaText: String,
        targetUrl: String,
        placement: SgAdPlacement,
        status: SgAdStatus,
        priority: Int
    ) -> Unit,
    onSetStatus: (PlatformAdDoc, SgAdStatus) -> Unit,
    onDeleteAd: (PlatformAdDoc) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var typeFilter by remember { mutableStateOf<SgAdType?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingAd by remember { mutableStateOf<PlatformAdDoc?>(null) }
    var deletingAd by remember { mutableStateOf<PlatformAdDoc?>(null) }

    val totalImpressions = ads.sumOf { it.impressions }
    val totalClicks = ads.sumOf { it.clicks }
    val avgCtr = if (totalImpressions > 0) (totalClicks.toDouble() / totalImpressions.toDouble()) * 100.0 else 0.0
    val activeCount = ads.count { it.statusEnum == SgAdStatus.ACTIVE }

    val filtered = remember(ads, statusFilter, typeFilter) {
        ads.filter { ad ->
            (statusFilter == "ALL" || ad.status == statusFilter) &&
                (typeFilter == null || ad.typeEnum == typeFilter)
        }
    }

    if (showEditor || editingAd != null) {
        CreateEditAdDialog(
            existing = editingAd,
            isUploading = isUploadingMedia,
            onUploadMedia = onUploadMedia,
            onSave = { title, headline, desc, advertiser, type, size, cw, ch, mType, mUrl, tUrl, cta, link, place, status, prio ->
                onSaveAd(editingAd, title, headline, desc, advertiser, type, size, cw, ch, mType, mUrl, tUrl, cta, link, place, status, prio)
                showEditor = false
                editingAd = null
            },
            onDismiss = {
                showEditor = false
                editingAd = null
            }
        )
    }

    deletingAd?.let { ad ->
        AlertDialog(
            onDismissRequest = { deletingAd = null },
            containerColor = SgCard,
            title = { Text("Delete Ad?", color = SgTextMain) },
            text = { Text("Permanently remove \"${ad.title}\" from SG Football Ads?", color = SgTextSecondary, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = { onDeleteAd(ad); deletingAd = null },
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingAd = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", color = SgTextSecondary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "SG Ads Manager",
                subtitle = "Self-hosted AdMob-style banner, native, interstitial & video ads",
                trailing = {
                    Button(
                        onClick = { editingAd = null; showEditor = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("create_ad_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create Ad")
                    }
                }
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Active / Total", "$activeCount / ${ads.size}", SgSuccessGreen, Icons.Default.Campaign, Modifier.weight(1f))
                    AdminKpiCard("CTR", String.format(Locale.US, "%.1f%%", avgCtr), SgWarningYellow, Icons.Default.TouchApp, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Impressions", "$totalImpressions", SgPrimaryBlue, Icons.Default.Visibility, Modifier.weight(1f))
                    AdminKpiCard("Clicks", "$totalClicks", SgSecondaryBlue, Icons.Default.TouchApp, Modifier.weight(1f))
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ALL" to "All", "ACTIVE" to "Active", "PAUSED" to "Paused", "DRAFT" to "Draft")) { (key, lbl) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = typeFilter == null,
                            onClick = { typeFilter = null },
                            label = { Text("All Types", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    items(SgAdType.entries) { t ->
                        FilterChip(
                            selected = typeFilter == t,
                            onClick = { typeFilter = if (typeFilter == t) null else t },
                            label = { Text(t.shortLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                AdminCard {
                    Text(
                        "No ads yet. Tap \"Create Ad\" to launch your own banner, native, interstitial, or video ad.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { ad ->
                val isActive = ad.statusEnum == SgAdStatus.ACTIVE
                val statusColor = when (ad.statusEnum) {
                    SgAdStatus.ACTIVE -> SgSuccessGreen
                    SgAdStatus.PAUSED -> SgWarningYellow
                    SgAdStatus.DRAFT -> SgSecondaryBlue
                    SgAdStatus.ARCHIVED -> SgTextSecondary
                }
                AdminCard(borderColor = if (isActive) SgPrimaryBlue.copy(alpha = 0.45f) else SgBorder) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SgBgSecondary,
                            modifier = Modifier.size(64.dp)
                        ) {
                            if (ad.mediaEnum == SgAdMediaType.IMAGE && ad.mediaUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ad.mediaUrl,
                                    contentDescription = ad.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                )
                            } else if (ad.thumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ad.thumbnailUrl,
                                    contentDescription = ad.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (ad.mediaEnum == SgAdMediaType.VIDEO) Icons.Default.Videocam else Icons.Default.Image,
                                        contentDescription = null,
                                        tint = SgPrimaryBlue
                                    )
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(ad.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${ad.typeEnum.label} · ${ad.resolvedSizeLabel}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, maxLines = 1)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                AdminStatusPill(ad.status, statusColor)
                                AdminStatusPill(ad.mediaEnum.label.uppercase(), SgPrimaryBlue)
                                AdminStatusPill(ad.placementEnum.label.uppercase(), SgTextSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${ad.impressions} views · ${ad.clicks} clicks · ${String.format(Locale.US, "%.1f%%", ad.ctrPercent)} CTR · P${ad.priority}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SgTextSecondary
                        )
                        Row {
                            IconButton(onClick = { onSetStatus(ad, if (isActive) SgAdStatus.PAUSED else SgAdStatus.ACTIVE) }) {
                                Icon(
                                    if (isActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isActive) "Pause ad" else "Activate ad",
                                    tint = if (isActive) SgWarningYellow else SgSuccessGreen
                                )
                            }
                            IconButton(onClick = { editingAd = ad; showEditor = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit ad", tint = SgPrimaryBlue)
                            }
                            IconButton(onClick = { deletingAd = ad }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete ad", tint = SgLiveRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateEditAdDialog(
    existing: PlatformAdDoc?,
    isUploading: Boolean,
    onUploadMedia: (Uri, isVideo: Boolean, onUrl: (String) -> Unit) -> Unit,
    onSave: (
        title: String,
        headline: String,
        description: String,
        advertiserName: String,
        adType: SgAdType,
        bannerSize: SgBannerSize,
        customWidthDp: Int,
        customHeightDp: Int,
        mediaType: SgAdMediaType,
        mediaUrl: String,
        thumbnailUrl: String,
        ctaText: String,
        targetUrl: String,
        placement: SgAdPlacement,
        status: SgAdStatus,
        priority: Int
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var headline by remember(existing) { mutableStateOf(existing?.headline.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var advertiser by remember(existing) { mutableStateOf(existing?.advertiserName?.ifBlank { "SG Football" } ?: "SG Football") }
    var adType by remember(existing) { mutableStateOf(existing?.typeEnum ?: SgAdType.ADAPTIVE_BANNER) }
    var bannerSize by remember(existing) { mutableStateOf(existing?.sizeEnum ?: SgBannerSize.ADAPTIVE_FULL) }
    var customWidth by remember(existing) { mutableStateOf((existing?.customWidthDp ?: 320).toString()) }
    var customHeight by remember(existing) { mutableStateOf((existing?.customHeightDp ?: 90).toString()) }
    var mediaType by remember(existing) { mutableStateOf(existing?.mediaEnum ?: SgAdMediaType.IMAGE) }
    var mediaUrl by remember(existing) { mutableStateOf(existing?.mediaUrl.orEmpty()) }
    var thumbUrl by remember(existing) { mutableStateOf(existing?.thumbnailUrl.orEmpty()) }
    var ctaText by remember(existing) { mutableStateOf(existing?.ctaText?.ifBlank { "Learn More" } ?: "Learn More") }
    var targetUrl by remember(existing) { mutableStateOf(existing?.targetUrl.orEmpty()) }
    var placement by remember(existing) { mutableStateOf(existing?.placementEnum ?: SgAdPlacement.ALL) }
    var status by remember(existing) { mutableStateOf(existing?.statusEnum ?: SgAdStatus.ACTIVE) }
    var priority by remember(existing) { mutableStateOf((existing?.priority ?: 10).toString()) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadMedia(uri, mediaType == SgAdMediaType.VIDEO) { uploadedUrl ->
                mediaUrl = uploadedUrl
            }
        }
    }

    val previewAd = remember(
        title, headline, description, advertiser, adType, bannerSize,
        customWidth, customHeight, mediaType, mediaUrl, thumbUrl, ctaText, targetUrl, placement, status
    ) {
        PlatformAdDoc(
            id = "",
            title = title.ifBlank { "Your Ad Title" },
            headline = headline.ifBlank { title.ifBlank { "Sponsor Headline" } },
            description = description.ifBlank { "Preview of your self-hosted SG Football ad" },
            advertiserName = advertiser.ifBlank { "SG Football" },
            adType = adType.name,
            bannerSize = bannerSize.name,
            customWidthDp = customWidth.toIntOrNull() ?: 320,
            customHeightDp = customHeight.toIntOrNull() ?: 90,
            mediaType = mediaType.name,
            mediaUrl = mediaUrl,
            thumbnailUrl = thumbUrl,
            ctaText = ctaText.ifBlank { "Open" },
            targetUrl = targetUrl,
            placement = placement.name,
            status = status.name
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        title = {
            Text(
                if (existing == null) "Create Self-Hosted Ad" else "Edit Ad",
                color = SgTextMain,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Live Preview", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                SgAdBannerView(ad = previewAd, trackImpression = false)
                HorizontalDivider(color = SgBorder)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Campaign / Ad Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ad_title_input")
                )
                OutlinedTextField(
                    value = advertiser,
                    onValueChange = { advertiser = it },
                    label = { Text("Advertiser / Sponsor Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text("Headline (shown on ad)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Ad Format (AdMob Style)", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SgAdType.entries.forEach { t ->
                        FilterChip(
                            selected = adType == t,
                            onClick = {
                                adType = t
                                bannerSize = when (t) {
                                    SgAdType.BANNER -> SgBannerSize.STANDARD_320x50
                                    SgAdType.ADAPTIVE_BANNER, SgAdType.COLLAPSIBLE_BANNER -> SgBannerSize.ADAPTIVE_FULL
                                    SgAdType.LARGE_BANNER -> SgBannerSize.LARGE_320x100
                                    SgAdType.MEDIUM_RECTANGLE -> SgBannerSize.MEDIUM_RECT_300x250
                                    SgAdType.NATIVE -> SgBannerSize.NATIVE_CARD
                                    SgAdType.INTERSTITIAL, SgAdType.REWARDED_VIDEO, SgAdType.APP_OPEN -> SgBannerSize.FULLSCREEN
                                }
                                if (t == SgAdType.REWARDED_VIDEO) mediaType = SgAdMediaType.VIDEO
                            },
                            label = { Text(t.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                        )
                    }
                }
                Text(adType.description, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)

                Text("Banner Size", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SgBannerSize.entries.forEach { sz ->
                        FilterChip(
                            selected = bannerSize == sz,
                            onClick = { bannerSize = sz },
                            label = { Text(sz.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (bannerSize == SgBannerSize.CUSTOM) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customWidth,
                            onValueChange = { customWidth = it.filter(Char::isDigit) },
                            label = { Text("Width (dp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customHeight,
                            onValueChange = { customHeight = it.filter(Char::isDigit) },
                            label = { Text("Height (dp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Creative Media Type", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SgAdMediaType.entries.forEach { mt ->
                        FilterChip(
                            selected = mediaType == mt,
                            onClick = { mediaType = mt },
                            leadingIcon = {
                                Icon(
                                    if (mt == SgAdMediaType.VIDEO) Icons.Default.Videocam else Icons.Default.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(mt.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SgPrimaryBlue, selectedLabelColor = Color(0xFF001423))
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val pickerType = if (mediaType == SgAdMediaType.VIDEO) {
                            ActivityResultContracts.PickVisualMedia.VideoOnly
                        } else {
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        }
                        mediaPicker.launch(PickVisualMediaRequest(pickerType))
                    },
                    enabled = !isUploading,
                    border = BorderStroke(1.dp, SgPrimaryBlue),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ad_upload_media_button")
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SgPrimaryBlue, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Uploading to Firebase Storage…", color = SgPrimaryBlue)
                    } else {
                        Icon(Icons.Default.Upload, contentDescription = null, tint = SgPrimaryBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (mediaType == SgAdMediaType.VIDEO) "Upload Video from Device" else "Upload Image from Device",
                            color = SgPrimaryBlue
                        )
                    }
                }

                OutlinedTextField(
                    value = mediaUrl,
                    onValueChange = { mediaUrl = it },
                    label = { Text("Or paste ${mediaType.label} URL (https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mediaType == SgAdMediaType.VIDEO) {
                    OutlinedTextField(
                        value = thumbUrl,
                        onValueChange = { thumbUrl = it },
                        label = { Text("Fallback Thumbnail URL (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ctaText,
                        onValueChange = { ctaText = it },
                        label = { Text("Button Text") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priority,
                        onValueChange = { priority = it.filter(Char::isDigit) },
                        label = { Text("Priority (1-100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = { Text("Click Target Link (https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Screen Placement", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SgAdPlacement.entries.forEach { p ->
                        FilterChip(
                            selected = placement == p,
                            onClick = { placement = p },
                            label = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Status", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(SgAdStatus.ACTIVE, SgAdStatus.PAUSED, SgAdStatus.DRAFT).forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(s.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title.trim(),
                        headline.trim().ifBlank { title.trim() },
                        description.trim(),
                        advertiser.trim().ifBlank { "SG Football" },
                        adType,
                        bannerSize,
                        customWidth.toIntOrNull() ?: 320,
                        customHeight.toIntOrNull() ?: 90,
                        mediaType,
                        mediaUrl.trim(),
                        thumbUrl.trim(),
                        ctaText.trim().ifBlank { "Learn More" },
                        targetUrl.trim(),
                        placement,
                        status,
                        (priority.toIntOrNull() ?: 10).coerceIn(1, 100)
                    )
                },
                enabled = title.trim().length >= 2 && !isUploading,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                modifier = Modifier.heightIn(min = 48.dp).testTag("save_ad_button")
            ) {
                Text(if (existing == null) "Publish Ad" else "Save Ad")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = SgTextSecondary)
            }
        }
    )
}
