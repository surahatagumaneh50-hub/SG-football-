package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SgAdType(val label: String, val shortLabel: String, val description: String) {
    BANNER("Banner", "Banner", "Standard rectangular banner placed inside screens"),
    ADAPTIVE_BANNER("Adaptive Banner", "Adaptive", "Full-width responsive banner adapting to screen size"),
    LARGE_BANNER("Large Banner", "Large", "Taller 320×100 promotional banner"),
    MEDIUM_RECTANGLE("Medium Rectangle", "300×250", "Compact 300×250 display block for feeds"),
    NATIVE("Native Advanced", "Native", "Styled card matching SG Football content feeds"),
    COLLAPSIBLE_BANNER("Collapsible Banner", "Collapsible", "Banner that users can collapse or expand"),
    INTERSTITIAL("Interstitial", "Interstitial", "Full-screen image or video overlay with close button"),
    REWARDED_VIDEO("Rewarded Video", "Rewarded", "Full-screen video ad with countdown badge"),
    APP_OPEN("App Open", "App Open", "Full-screen welcome ad shown when the app opens");

    val isFullScreen: Boolean
        get() = this == INTERSTITIAL || this == REWARDED_VIDEO || this == APP_OPEN

    companion object {
        fun fromRaw(raw: String?): SgAdType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BANNER
    }
}

enum class SgBannerSize(
    val label: String,
    val widthDp: Int,
    val heightDp: Int,
    val isFullWidth: Boolean = false
) {
    STANDARD_320x50("320×50 Standard", 320, 50),
    LARGE_320x100("320×100 Large", 320, 100),
    MEDIUM_RECT_300x250("300×250 Medium Rect", 300, 250),
    FULL_BANNER_468x60("468×60 Full Banner", 468, 60),
    LEADERBOARD_728x90("728×90 Leaderboard", 728, 90),
    ADAPTIVE_FULL("Adaptive Full Width", 0, 72, isFullWidth = true),
    NATIVE_CARD("Native Card (Auto)", 0, 180, isFullWidth = true),
    FULLSCREEN("Full Screen", 0, 0, isFullWidth = true),
    CUSTOM("Custom Size", 320, 90);

    companion object {
        fun fromRaw(raw: String?): SgBannerSize =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ADAPTIVE_FULL
    }
}

enum class SgAdMediaType(val label: String) {
    IMAGE("Image"),
    VIDEO("Video");

    companion object {
        fun fromRaw(raw: String?): SgAdMediaType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IMAGE
    }
}

enum class SgAdPlacement(val label: String) {
    ALL("All Screens"),
    HOME("Home"),
    MATCHES("Matches"),
    TOURNAMENTS("Tournaments"),
    NEWS("News"),
    LIVE_TV("Live TV");

    companion object {
        fun fromRaw(raw: String?): SgAdPlacement =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ALL
    }
}

enum class SgAdStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    DRAFT("Draft"),
    ARCHIVED("Archived");

    companion object {
        fun fromRaw(raw: String?): SgAdStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class PlatformAdDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val headline: String = "",
    val description: String = "",
    val advertiserName: String = "SG Football",
    val adType: String = SgAdType.BANNER.name,
    val bannerSize: String = SgBannerSize.ADAPTIVE_FULL.name,
    val customWidthDp: Int = 320,
    val customHeightDp: Int = 90,
    val mediaType: String = SgAdMediaType.IMAGE.name,
    val mediaUrl: String = "",
    val thumbnailUrl: String = "",
    val ctaText: String = "Learn More",
    val targetUrl: String = "",
    val placement: String = SgAdPlacement.ALL.name,
    val status: String = SgAdStatus.ACTIVE.name,
    val priority: Int = 1,
    val impressions: Long = 0L,
    val clicks: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: SgAdType get() = SgAdType.fromRaw(adType)
    val sizeEnum: SgBannerSize get() = SgBannerSize.fromRaw(bannerSize)
    val mediaEnum: SgAdMediaType get() = SgAdMediaType.fromRaw(mediaType)
    val placementEnum: SgAdPlacement get() = SgAdPlacement.fromRaw(placement)
    val statusEnum: SgAdStatus get() = SgAdStatus.fromRaw(status)

    val ctrPercent: Double
        get() = if (impressions <= 0L) 0.0 else (clicks.toDouble() / impressions.toDouble()) * 100.0

    val resolvedSizeLabel: String
        get() = if (sizeEnum == SgBannerSize.CUSTOM) "${customWidthDp}×${customHeightDp} dp" else sizeEnum.label
}
