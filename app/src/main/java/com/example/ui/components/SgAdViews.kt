package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.PlatformAdDoc
import com.example.data.model.SgAdMediaType
import com.example.data.model.SgAdPlacement
import com.example.data.model.SgAdStatus
import com.example.data.model.SgAdType
import com.example.data.model.SgBannerSize
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import kotlinx.coroutines.delay

fun selectBestAdForPlacement(
    ads: List<PlatformAdDoc>,
    placement: SgAdPlacement,
    allowFullScreen: Boolean = false
): PlatformAdDoc? {
    return ads
        .filter { ad ->
            ad.statusEnum == SgAdStatus.ACTIVE &&
                (allowFullScreen || !ad.typeEnum.isFullScreen) &&
                (ad.placementEnum == SgAdPlacement.ALL || ad.placementEnum == placement)
        }
        .sortedWith(compareByDescending<PlatformAdDoc> { it.priority }.thenByDescending { it.updatedAt?.seconds ?: 0L })
        .firstOrNull()
}

fun selectNativeAdForPlacement(
    ads: List<PlatformAdDoc>,
    placement: SgAdPlacement
): PlatformAdDoc? {
    return ads.firstOrNull {
        it.statusEnum == SgAdStatus.ACTIVE &&
            it.typeEnum == SgAdType.NATIVE &&
            (it.placementEnum == SgAdPlacement.ALL || it.placementEnum == placement)
    } ?: selectBestAdForPlacement(ads, placement, allowFullScreen = false)
}

@Composable
fun SgAdBadge(label: String = "AD") {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = SgWarningYellow.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, SgWarningYellow.copy(alpha = 0.65f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp
            ),
            color = SgWarningYellow,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun SgAdVideoSurface(
    videoUrl: String,
    fallbackThumbnailUrl: String,
    modifier: Modifier = Modifier,
    showMuteToggle: Boolean = true
) {
    var muted by remember { mutableStateOf(true) }
    var failed by remember(videoUrl) { mutableStateOf(false) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(videoUrl) {
        onDispose {
            runCatching { mediaPlayerRef?.release() }
            mediaPlayerRef = null
        }
    }

    LaunchedEffect(muted, mediaPlayerRef) {
        runCatching {
            val vol = if (muted) 0f else 1f
            mediaPlayerRef?.setVolume(vol, vol)
        }
    }

    Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (videoUrl.isNotBlank() && !failed) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(videoUrl))
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            mp.isLooping = true
                            val vol = if (muted) 0f else 1f
                            mp.setVolume(vol, vol)
                            start()
                        }
                        setOnErrorListener { _, _, _ ->
                            failed = true
                            true
                        }
                    }
                },
                update = { view ->
                    if (!view.isPlaying && !failed) {
                        runCatching { view.start() }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (fallbackThumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = fallbackThumbnailUrl,
                contentDescription = "Video ad preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Video ad", tint = Color.White)
            }
        } else {
            Icon(Icons.Default.PlayArrow, contentDescription = "Video ad", tint = SgPrimaryBlue, modifier = Modifier.size(34.dp))
        }

        if (showMuteToggle && !failed && videoUrl.isNotBlank()) {
            IconButton(
                onClick = { muted = !muted },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = if (muted) "Unmute video ad" else "Mute video ad",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SgAdSlotBanner(
    ads: List<PlatformAdDoc>,
    placement: SgAdPlacement,
    modifier: Modifier = Modifier,
    onImpression: (String) -> Unit = {},
    onClickAd: (PlatformAdDoc) -> Unit = {}
) {
    val ad = remember(ads, placement) { selectBestAdForPlacement(ads, placement, allowFullScreen = false) }
        ?: return
    SgAdBannerView(
        ad = ad,
        modifier = modifier,
        onImpression = { if (ad.id.isNotBlank()) onImpression(ad.id) },
        onClick = { onClickAd(ad) }
    )
}

@Composable
fun SgAdBannerView(
    ad: PlatformAdDoc,
    modifier: Modifier = Modifier,
    trackImpression: Boolean = true,
    onImpression: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    if (trackImpression && ad.id.isNotBlank()) {
        LaunchedEffect(ad.id) { onImpression() }
    }

    var collapsed by remember(ad.id) { mutableStateOf(false) }

    if (ad.typeEnum == SgAdType.NATIVE) {
        SgNativeAdCard(ad = ad, modifier = modifier, onClick = onClick)
        return
    }

    val size = ad.sizeEnum
    val resolvedHeightDp = when {
        size == SgBannerSize.CUSTOM -> ad.customHeightDp.coerceIn(48, 420)
        size == SgBannerSize.STANDARD_320x50 -> 58
        size == SgBannerSize.LARGE_320x100 -> 104
        size == SgBannerSize.MEDIUM_RECT_300x250 -> 230
        size == SgBannerSize.FULL_BANNER_468x60 -> 68
        size == SgBannerSize.LEADERBOARD_728x90 -> 92
        ad.typeEnum == SgAdType.LARGE_BANNER -> 104
        ad.typeEnum == SgAdType.MEDIUM_RECTANGLE -> 230
        else -> 76
    }
    val maxWidthDp = when {
        size == SgBannerSize.CUSTOM -> ad.customWidthDp.coerceIn(160, 1200)
        size.isFullWidth -> 0
        else -> size.widthDp
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val boxWidthModifier = if (maxWidthDp > 0 && maxWidth.value > maxWidthDp) {
            Modifier.width(maxWidthDp.dp)
        } else {
            Modifier.fillMaxWidth()
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SgCard,
            border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.35f)),
            modifier = boxWidthModifier
                .clickable(onClick = onClick)
                .testTag("sg_ad_banner_${ad.id.ifBlank { "preview" }}")
        ) {
            Column {
                AnimatedVisibility(visible = !collapsed) {
                    val isTall = resolvedHeightDp >= 160
                    if (isTall) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = resolvedHeightDp.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((resolvedHeightDp - 64).coerceAtLeast(100).dp)
                            ) {
                                if (ad.mediaEnum == SgAdMediaType.VIDEO && ad.mediaUrl.isNotBlank()) {
                                    SgAdVideoSurface(
                                        videoUrl = ad.mediaUrl,
                                        fallbackThumbnailUrl = ad.thumbnailUrl,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (ad.mediaUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = ad.mediaUrl,
                                        contentDescription = ad.headline.ifBlank { ad.title },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(Brush.horizontalGradient(listOf(Color(0xFF0A2444), Color(0xFF084B83))))
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SgAdBadge("AD")
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.Black.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            ad.advertiserName.ifBlank { "Sponsored" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        ad.headline.ifBlank { ad.title },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = SgTextMain,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ad.description.isNotBlank()) {
                                        Text(
                                            ad.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SgTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SgPrimaryBlue
                                ) {
                                    Text(
                                        ad.ctaText.ifBlank { "Open" },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF001423),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(resolvedHeightDp.dp)
                                .background(Brush.horizontalGradient(listOf(Color(0xFF0E1B2E), SgCard)))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (ad.mediaUrl.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .size((resolvedHeightDp - 12).coerceIn(38, 86).dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    ) {
                                        if (ad.mediaEnum == SgAdMediaType.VIDEO) {
                                            SgAdVideoSurface(
                                                videoUrl = ad.mediaUrl,
                                                fallbackThumbnailUrl = ad.thumbnailUrl,
                                                modifier = Modifier.fillMaxSize(),
                                                showMuteToggle = false
                                            )
                                        } else {
                                            AsyncImage(
                                                model = ad.mediaUrl,
                                                contentDescription = ad.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        SgAdBadge("AD")
                                        Text(
                                            ad.headline.ifBlank { ad.title },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SgTextMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (resolvedHeightDp >= 64 && ad.description.isNotBlank()) {
                                        Text(
                                            ad.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SgTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            ad.advertiserName.ifBlank { "Sponsored" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = SgSecondaryBlue,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SgPrimaryBlue
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            ad.ctaText.ifBlank { "Open" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF001423),
                                            maxLines = 1
                                        )
                                        if (ad.targetUrl.isNotBlank()) {
                                            Spacer(Modifier.width(3.dp))
                                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = Color(0xFF001423), modifier = Modifier.size(11.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (ad.typeEnum == SgAdType.COLLAPSIBLE_BANNER) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SgBgSecondary)
                            .clickable { collapsed = !collapsed }
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (collapsed) "Show sponsored banner (${ad.advertiserName})" else "Sponsored · Collapse",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = SgTextSecondary
                        )
                        Icon(
                            if (collapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = if (collapsed) "Expand ad" else "Collapse ad",
                            tint = SgSecondaryBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SgNativeAdCard(
    ad: PlatformAdDoc,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SgCard,
        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SgAdBadge("AD · NATIVE")
                    Text(ad.advertiserName.ifBlank { "Sponsored" }, style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                }
                Icon(Icons.Default.OpenInNew, contentDescription = "Open sponsored link", tint = SgTextSecondary, modifier = Modifier.size(15.dp))
            }
            if (ad.mediaUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    if (ad.mediaEnum == SgAdMediaType.VIDEO) {
                        SgAdVideoSurface(
                            videoUrl = ad.mediaUrl,
                            fallbackThumbnailUrl = ad.thumbnailUrl,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = ad.mediaUrl,
                            contentDescription = ad.headline.ifBlank { ad.title },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            Text(
                ad.headline.ifBlank { ad.title },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = SgTextMain
            )
            if (ad.description.isNotBlank()) {
                Text(ad.description, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(ad.ctaText.ifBlank { "Learn More" }, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SgFullScreenAdModal(
    ad: PlatformAdDoc,
    onImpression: () -> Unit,
    onClickAd: () -> Unit,
    onDismiss: () -> Unit
) {
    val isRewarded = ad.typeEnum == SgAdType.REWARDED_VIDEO
    var secondsLeft by remember(ad.id) { mutableIntStateOf(if (isRewarded) 5 else 0) }

    LaunchedEffect(ad.id) {
        onImpression()
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SgBgMain)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SgAdBadge(ad.typeEnum.shortLabel.uppercase())
                        Text(ad.advertiserName.ifBlank { "SG Football" }, style = MaterialTheme.typography.labelLarge, color = SgTextMain)
                    }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SgCard,
                        border = BorderStroke(1.dp, SgBorder)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp).testTag("close_fullscreen_ad_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close ad", tint = SgTextMain)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(SgCard)
                        .clickable(onClick = onClickAd),
                    contentAlignment = Alignment.Center
                ) {
                    if (ad.mediaEnum == SgAdMediaType.VIDEO && ad.mediaUrl.isNotBlank()) {
                        SgAdVideoSurface(
                            videoUrl = ad.mediaUrl,
                            fallbackThumbnailUrl = ad.thumbnailUrl,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (ad.mediaUrl.isNotBlank()) {
                        AsyncImage(
                            model = ad.mediaUrl,
                            contentDescription = ad.headline.ifBlank { ad.title },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color(0xFF0A2444), Color(0xFF080B10))))
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        ad.headline.ifBlank { ad.title },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = SgTextMain
                    )
                    if (ad.description.isNotBlank()) {
                        Text(ad.description, style = MaterialTheme.typography.bodyMedium, color = SgTextSecondary)
                    }
                    if (isRewarded && secondsLeft > 0) {
                        Text("Ad reward countdown: ${secondsLeft}s remaining", style = MaterialTheme.typography.labelSmall, color = SgWarningYellow)
                    }
                    Button(
                        onClick = {
                            onClickAd()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Text(ad.ctaText.ifBlank { "Learn More" }, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
