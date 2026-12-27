package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

/**
 * Granular permissions for the SG Football AI Feature Builder (AI Studio).
 * Checked in both UI controls and Firestore security rules.
 */
object AiFeaturePermissions {
    const val VIEW = "ai_features.view"
    const val CREATE = "ai_features.create"
    const val EDIT = "ai_features.edit"
    const val TEST = "ai_features.test"
    const val PUBLISH = "ai_features.publish"
    const val DISABLE = "ai_features.disable"
    const val DELETE = "ai_features.delete"
    const val MANAGE_SETTINGS = "ai_features.manage_settings"

    val all: List<String> = listOf(VIEW, CREATE, EDIT, TEST, PUBLISH, DISABLE, DELETE, MANAGE_SETTINGS)

    fun has(isSuperAdmin: Boolean, permissions: Set<String>, key: String): Boolean {
        if (isSuperAdmin || PlatformPermissions.ALL in permissions) return true
        return key in permissions ||
            (key == VIEW && permissions.any { it.startsWith("ai_features.") })
    }
}

enum class AiFeatureStatus(val label: String, val badgeHex: String) {
    DRAFT("Draft", "#A7B0BE"),
    GENERATING("Generating", "#38BDF8"),
    TESTING("Testing", "#FFC928"),
    READY_FOR_REVIEW("Ready for Review", "#00A8FF"),
    PUBLISHED("Published", "#00D26A"),
    DISABLED("Disabled", "#FF6B4A"),
    ARCHIVED("Archived", "#64748B");

    companion object {
        fun fromRaw(raw: String?): AiFeatureStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

enum class AiFeatureType(val label: String, val shortTag: String) {
    DESIGN("Design Feature", "UI"),
    FOOTBALL("Football Feature", "FOOTBALL"),
    TOURNAMENT("Tournament Feature", "CUP"),
    MATCH("Match Feature", "MATCH"),
    PLATFORM("Platform Feature", "SYSTEM"),
    SPECIAL_MATCH_THEME("Special Match Design", "THEME");

    companion object {
        fun fromRaw(raw: String?): AiFeatureType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DESIGN
    }
}

enum class AiDisplayTarget(val label: String) {
    HOME("Home"),
    MATCH_CENTER("Match Center"),
    TOURNAMENT_PAGES("Tournament Pages"),
    TEAM_PAGES("Team Pages"),
    PLAYER_PAGES("Player Pages"),
    ADMIN_ONLY("Admin Only"),
    SELECTED_USERS("Selected Users");

    companion object {
        fun fromRaw(raw: String?): AiDisplayTarget? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class AiPublishMode(val label: String) {
    IMMEDIATE("Immediate Publish"),
    SCHEDULED("Scheduled Publish"),
    SELECTED_USERS("Selected Users Only");

    companion object {
        fun fromRaw(raw: String?): AiPublishMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IMMEDIATE
    }
}

enum class AiGenerationStep(val index: Int, val label: String) {
    UNDERSTAND(1, "Understand"),
    GENERATE(2, "Generate"),
    PREVIEW(3, "Preview"),
    IMPROVE(4, "Improve"),
    TEST(5, "Test"),
    PUBLISH(6, "Publish")
}

enum class AiBlockType {
    HERO_BANNER,
    SPECIAL_SCOREBOARD,
    VOTING_CARD,
    STATS_GRID,
    TOURNAMENT_BRACKET,
    TROPHY_SHOWCASE,
    COMPETITION_CARDS,
    FEATURED_PLAYER,
    PREDICTION_POLL,
    BADGE_STRIP,
    CTA_BANNER;

    companion object {
        fun fromRaw(raw: String?): AiBlockType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HERO_BANNER
    }
}

data class AiMetricItem(
    val label: String = "",
    val value: String = "",
    val accentHex: String = "#00A8FF"
)

data class AiFeatureBlock(
    val id: String = "",
    val type: String = AiBlockType.HERO_BANNER.name,
    val title: String = "",
    val subtitle: String = "",
    val badgeText: String = "",
    val ctaLabel: String = "",
    val accentHex: String = "#00A8FF",
    val metrics: List<AiMetricItem> = emptyList(),
    val options: List<String> = emptyList()
)

data class AiFeatureTheme(
    val primaryHex: String = "#00A8FF",
    val secondaryHex: String = "#38BDF8",
    val accentHex: String = "#FFC928",
    val backgroundHex: String = "#080B10",
    val surfaceHex: String = "#191F2A",
    val textHex: String = "#FFFFFF",
    val gradientStyle: String = "DIAGONAL", // DIAGONAL, VERTICAL, RADIAL
    val animationStyle: String = "SHIMMER", // SHIMMER, PULSE, STATIC
    val featuredBadge: String = "FEATURED"
)

data class AiFeatureAnalysis(
    val featureName: String = "",
    val purpose: String = "",
    val requiredPages: List<String> = emptyList(),
    val uiComponents: List<String> = emptyList(),
    val requiredData: List<String> = emptyList(),
    val requiredPermissions: List<String> = emptyList(),
    val dependencies: List<String> = emptyList(),
    val backendRequirements: List<String> = emptyList(),
    val missingApiNotice: String = ""
)

data class SpecialMatchThemeConfig(
    val targetMatchId: String = "",
    val bannerTitle: String = "",
    val subtitle: String = "",
    val homeColorHex: String = "#004D98",
    val awayColorHex: String = "#FEBE10",
    val backgroundHex: String = "#0B1220",
    val accentHex: String = "#FFC928",
    val scoreboardStyle: String = "GOLD_PREMIUM", // CLASSIC, BROADCAST, GOLD_PREMIUM, NEON_DERBY
    val animationStyle: String = "SHIMMER", // PULSE, SHIMMER, STATIC
    val featuredBadge: String = "SPECIAL MATCH",
    val showAnimatedCrests: Boolean = true
)

/**
 * Structured, Play-policy-safe declarative blueprint produced by Gemini via Firebase AI Logic.
 * Rendered natively in Jetpack Compose — never contains executable code or dynamic binaries.
 */
data class AiFeatureBlueprint(
    val featureName: String = "",
    val summary: String = "",
    val featureType: String = AiFeatureType.DESIGN.name,
    val changeLogNote: String = "Initial AI generation",
    val analysis: AiFeatureAnalysis = AiFeatureAnalysis(),
    val theme: AiFeatureTheme = AiFeatureTheme(),
    val blocks: List<AiFeatureBlock> = emptyList(),
    val specialMatchTheme: SpecialMatchThemeConfig? = null
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("featureName", featureName)
        root.put("summary", summary)
        root.put("featureType", featureType)
        root.put("changeLogNote", changeLogNote)

        val analysisObj = JSONObject().apply {
            put("featureName", analysis.featureName.ifBlank { featureName })
            put("purpose", analysis.purpose)
            put("requiredPages", JSONArray(analysis.requiredPages))
            put("uiComponents", JSONArray(analysis.uiComponents))
            put("requiredData", JSONArray(analysis.requiredData))
            put("requiredPermissions", JSONArray(analysis.requiredPermissions))
            put("dependencies", JSONArray(analysis.dependencies))
            put("backendRequirements", JSONArray(analysis.backendRequirements))
            put("missingApiNotice", analysis.missingApiNotice)
        }
        root.put("analysis", analysisObj)

        val themeObj = JSONObject().apply {
            put("primaryHex", theme.primaryHex)
            put("secondaryHex", theme.secondaryHex)
            put("accentHex", theme.accentHex)
            put("backgroundHex", theme.backgroundHex)
            put("surfaceHex", theme.surfaceHex)
            put("textHex", theme.textHex)
            put("gradientStyle", theme.gradientStyle)
            put("animationStyle", theme.animationStyle)
            put("featuredBadge", theme.featuredBadge)
        }
        root.put("theme", themeObj)

        val blocksArr = JSONArray()
        blocks.forEach { b ->
            val obj = JSONObject().apply {
                put("id", b.id)
                put("type", b.type)
                put("title", b.title)
                put("subtitle", b.subtitle)
                put("badgeText", b.badgeText)
                put("ctaLabel", b.ctaLabel)
                put("accentHex", b.accentHex)
                val mArr = JSONArray()
                b.metrics.forEach { m ->
                    mArr.put(JSONObject().apply {
                        put("label", m.label)
                        put("value", m.value)
                        put("accentHex", m.accentHex)
                    })
                }
                put("metrics", mArr)
                put("options", JSONArray(b.options))
            }
            blocksArr.put(obj)
        }
        root.put("blocks", blocksArr)

        specialMatchTheme?.let { smt ->
            root.put("specialMatchTheme", JSONObject().apply {
                put("targetMatchId", smt.targetMatchId)
                put("bannerTitle", smt.bannerTitle)
                put("subtitle", smt.subtitle)
                put("homeColorHex", smt.homeColorHex)
                put("awayColorHex", smt.awayColorHex)
                put("backgroundHex", smt.backgroundHex)
                put("accentHex", smt.accentHex)
                put("scoreboardStyle", smt.scoreboardStyle)
                put("animationStyle", smt.animationStyle)
                put("featuredBadge", smt.featuredBadge)
                put("showAnimatedCrests", smt.showAnimatedCrests)
            })
        }
        return root.toString()
    }

    companion object {
        fun fromJsonString(raw: String): AiFeatureBlueprint? {
            if (raw.isBlank()) return null
            return runCatching {
                val clean = raw.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                val root = JSONObject(clean)

                fun JSONArray?.toStringList(): List<String> {
                    if (this == null) return emptyList()
                    return (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
                }

                val analysisObj = root.optJSONObject("analysis")
                val analysis = AiFeatureAnalysis(
                    featureName = analysisObj?.optString("featureName").orEmpty().ifBlank { root.optString("featureName") },
                    purpose = analysisObj?.optString("purpose").orEmpty(),
                    requiredPages = analysisObj?.optJSONArray("requiredPages").toStringList(),
                    uiComponents = analysisObj?.optJSONArray("uiComponents").toStringList(),
                    requiredData = analysisObj?.optJSONArray("requiredData").toStringList(),
                    requiredPermissions = analysisObj?.optJSONArray("requiredPermissions").toStringList(),
                    dependencies = analysisObj?.optJSONArray("dependencies").toStringList(),
                    backendRequirements = analysisObj?.optJSONArray("backendRequirements").toStringList(),
                    missingApiNotice = analysisObj?.optString("missingApiNotice").orEmpty()
                )

                val themeObj = root.optJSONObject("theme")
                val theme = AiFeatureTheme(
                    primaryHex = themeObj?.optString("primaryHex").orEmpty().ifBlank { "#00A8FF" },
                    secondaryHex = themeObj?.optString("secondaryHex").orEmpty().ifBlank { "#38BDF8" },
                    accentHex = themeObj?.optString("accentHex").orEmpty().ifBlank { "#FFC928" },
                    backgroundHex = themeObj?.optString("backgroundHex").orEmpty().ifBlank { "#080B10" },
                    surfaceHex = themeObj?.optString("surfaceHex").orEmpty().ifBlank { "#191F2A" },
                    textHex = themeObj?.optString("textHex").orEmpty().ifBlank { "#FFFFFF" },
                    gradientStyle = themeObj?.optString("gradientStyle").orEmpty().ifBlank { "DIAGONAL" },
                    animationStyle = themeObj?.optString("animationStyle").orEmpty().ifBlank { "SHIMMER" },
                    featuredBadge = themeObj?.optString("featuredBadge").orEmpty().ifBlank { "FEATURED" }
                )

                val blocksArr = root.optJSONArray("blocks")
                val blocks = if (blocksArr != null) {
                    (0 until blocksArr.length()).mapNotNull { idx ->
                        val b = blocksArr.optJSONObject(idx) ?: return@mapNotNull null
                        val mArr = b.optJSONArray("metrics")
                        val metrics = if (mArr != null) {
                            (0 until mArr.length()).mapNotNull { mIdx ->
                                val m = mArr.optJSONObject(mIdx) ?: return@mapNotNull null
                                AiMetricItem(
                                    label = m.optString("label"),
                                    value = m.optString("value"),
                                    accentHex = m.optString("accentHex").ifBlank { theme.primaryHex }
                                )
                            }
                        } else emptyList()
                        AiFeatureBlock(
                            id = b.optString("id").ifBlank { "block_$idx" },
                            type = b.optString("type").ifBlank { AiBlockType.HERO_BANNER.name },
                            title = b.optString("title"),
                            subtitle = b.optString("subtitle"),
                            badgeText = b.optString("badgeText"),
                            ctaLabel = b.optString("ctaLabel"),
                            accentHex = b.optString("accentHex").ifBlank { theme.primaryHex },
                            metrics = metrics,
                            options = b.optJSONArray("options").toStringList()
                        )
                    }
                } else emptyList()

                val smtObj = root.optJSONObject("specialMatchTheme")
                val smt = if (smtObj != null && (smtObj.optString("bannerTitle").isNotBlank() || smtObj.optString("targetMatchId").isNotBlank())) {
                    SpecialMatchThemeConfig(
                        targetMatchId = smtObj.optString("targetMatchId"),
                        bannerTitle = smtObj.optString("bannerTitle"),
                        subtitle = smtObj.optString("subtitle"),
                        homeColorHex = smtObj.optString("homeColorHex").ifBlank { theme.primaryHex },
                        awayColorHex = smtObj.optString("awayColorHex").ifBlank { theme.accentHex },
                        backgroundHex = smtObj.optString("backgroundHex").ifBlank { theme.backgroundHex },
                        accentHex = smtObj.optString("accentHex").ifBlank { theme.accentHex },
                        scoreboardStyle = smtObj.optString("scoreboardStyle").ifBlank { "GOLD_PREMIUM" },
                        animationStyle = smtObj.optString("animationStyle").ifBlank { "SHIMMER" },
                        featuredBadge = smtObj.optString("featuredBadge").ifBlank { "SPECIAL MATCH" },
                        showAnimatedCrests = smtObj.optBoolean("showAnimatedCrests", true)
                    )
                } else null

                AiFeatureBlueprint(
                    featureName = root.optString("featureName").ifBlank { "SG AI Feature" },
                    summary = root.optString("summary"),
                    featureType = root.optString("featureType").ifBlank { AiFeatureType.DESIGN.name },
                    changeLogNote = root.optString("changeLogNote").ifBlank { "AI update" },
                    analysis = analysis,
                    theme = theme,
                    blocks = blocks,
                    specialMatchTheme = smt
                )
            }.getOrNull()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AiFeatureConfig(
    val iconName: String = "AutoAwesome",
    val primaryColorHex: String = "#00A8FF",
    val secondaryColorHex: String = "#38BDF8",
    val backgroundHex: String = "#080B10",
    val visibility: String = "PUBLIC", // PUBLIC, ADMIN_ONLY, SELECTED_USERS
    val startDate: String = "",
    val endDate: String = "",
    val targetTournamentIds: List<String> = emptyList(),
    val targetOrgIds: List<String> = emptyList(),
    val targetMatchIds: List<String> = emptyList(),
    val targetCountries: List<String> = emptyList(),
    val selectedUserIds: List<String> = emptyList(),
    val displayTargets: List<String> = listOf(AiDisplayTarget.HOME.name),
    val publishMode: String = AiPublishMode.IMMEDIATE.name,
    val scheduledAtLabel: String = "",
    val enabled: Boolean = true
)

/**
 * Firestore collection: `aiFeatures/{featureId}`
 */
@Keep
@IgnoreExtraProperties
data class AiFeatureDoc(
    @DocumentId val id: String = "",
    val featureId: String = "",
    val name: String = "",
    val description: String = "",
    val prompt: String = "",
    val generatedFiles: String = "", // Validated JSON AiFeatureBlueprint payload (no executable code)
    val featureType: String = AiFeatureType.DESIGN.name,
    val configuration: AiFeatureConfig = AiFeatureConfig(),
    val status: String = AiFeatureStatus.DRAFT.name,
    val version: Long = 1L,
    val createdBy: String = "",
    val createdByName: String = "",
    val lastTestPassed: Boolean = false,
    val lastTestSummary: String = "",
    val targetMatchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val publishedAt: Timestamp? = null
) {
    val effectiveId: String get() = featureId.ifBlank { id }
    val statusEnum: AiFeatureStatus get() = AiFeatureStatus.fromRaw(status)
    val typeEnum: AiFeatureType get() = AiFeatureType.fromRaw(featureType)
    fun parsedBlueprint(): AiFeatureBlueprint? = AiFeatureBlueprint.fromJsonString(generatedFiles)
}

/**
 * Firestore collection: `aiFeatureVersions/{versionId}` (immutable history snapshots)
 */
@Keep
@IgnoreExtraProperties
data class AiFeatureVersionDoc(
    @DocumentId val id: String = "",
    val versionId: String = "",
    val featureId: String = "",
    val versionNumber: Long = 1L,
    val sourceSnapshot: String = "", // JSON snapshot of AiFeatureBlueprint
    val changeDescription: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val effectiveId: String get() = versionId.ifBlank { id }
}

/**
 * Firestore collection: `aiFeatureLogs/{logId}` (immutable audit trail)
 */
@Keep
@IgnoreExtraProperties
data class AiFeatureLogDoc(
    @DocumentId val id: String = "",
    val logId: String = "",
    val featureId: String = "",
    val featureName: String = "",
    val action: String = "", // GENERATE, REFINE, SAVE_DRAFT, TEST, PUBLISH, DISABLE, ENABLE, DUPLICATE, ARCHIVE, ROLLBACK, DELETE, SETTINGS_UPDATE
    val performedBy: String = "",
    val performedByName: String = "",
    val result: String = "SUCCESS", // SUCCESS, FAILED, WARNING
    val details: String = "",
    @ServerTimestamp val timestamp: Timestamp? = null
)

/**
 * Firestore collection: `aiStudioSettings/global`
 */
@Keep
@IgnoreExtraProperties
data class AiStudioSettingsDoc(
    @DocumentId val id: String = "global",
    val aiStudioEnabled: Boolean = true,
    val defaultModelLabel: String = "Gemini (Firebase AI Logic)",
    val requireTestPassBeforePublish: Boolean = true,
    val allowSpecialMatchThemes: Boolean = true,
    val allowScheduledPublishing: Boolean = true,
    val maxRevisionsPerFeature: Long = 30L,
    val restrictedToSuperAdmin: Boolean = true,
    val autoSnapshotOnSave: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AiTestCheckResult(
    val category: String,
    val title: String,
    val passed: Boolean,
    val isWarning: Boolean = false,
    val detail: String
)

data class AiFeatureTemplate(
    val id: String,
    val name: String,
    val category: AiFeatureType,
    val tagline: String,
    val prompt: String,
    val accentHex: String,
    val defaultTargets: List<AiDisplayTarget>,
    val previewBlueprint: AiFeatureBlueprint
)

object AiStarterTemplates {
    val all: List<AiFeatureTemplate> = listOf(
        AiFeatureTemplate(
            id = "tpl_special_match",
            name = "Special Match Design (El Clásico)",
            category = AiFeatureType.SPECIAL_MATCH_THEME,
            tagline = "Blue & gold theme, animated crests, premium scoreboard",
            prompt = "Create a special match design for the SG Football Match Center. Use a premium blue and gold theme for important matches. Add a special match banner, animated team logos, custom scoreboard and special match background.",
            accentHex = "#FFC928",
            defaultTargets = listOf(AiDisplayTarget.MATCH_CENTER, AiDisplayTarget.HOME),
            previewBlueprint = AiFeatureBlueprint(
                featureName = "El Clásico Gold Broadcast",
                summary = "Premium blue & gold special match theme with animated crests and broadcast scoreboard (read-only overlay; never alters official scores).",
                featureType = AiFeatureType.SPECIAL_MATCH_THEME.name,
                analysis = AiFeatureAnalysis(
                    featureName = "El Clásico Gold Broadcast",
                    purpose = "Elevate flagship derby fixtures in Match Center with custom branding.",
                    requiredPages = listOf("Match Center", "Match Detail Header"),
                    uiComponents = listOf("Hero Banner", "Animated Scoreboard", "Badge Strip"),
                    requiredData = listOf("Official Match Score", "Team Colors", "Kickoff Status"),
                    requiredPermissions = listOf(AiFeaturePermissions.VIEW, AiFeaturePermissions.PUBLISH),
                    dependencies = listOf("SG Match Engine (read-only)", "Compose Animations"),
                    backendRequirements = listOf("aiFeatures feature flag")
                ),
                theme = AiFeatureTheme(
                    primaryHex = "#004D98",
                    secondaryHex = "#00A8FF",
                    accentHex = "#FFC928",
                    backgroundHex = "#07101E",
                    surfaceHex = "#102038",
                    gradientStyle = "DIAGONAL",
                    animationStyle = "SHIMMER",
                    featuredBadge = "SPECIAL MATCH"
                ),
                blocks = listOf(
                    AiFeatureBlock("b1", AiBlockType.HERO_BANNER.name, "CHAMPIONSHIP DERBY", "Special Match Broadcast Theme", "EL CLÁSICO EDITION", "Open Match Center", "#FFC928"),
                    AiFeatureBlock("b2", AiBlockType.SPECIAL_SCOREBOARD.name, "LIVE BROADCAST OVERLAY", "Animated team crests & gold scoreboard frame", "GOLD PREMIUM", "", "#00A8FF",
                        metrics = listOf(AiMetricItem("Atmosphere", "DERBY", "#FFC928"), AiMetricItem("Overlay", "SAFE", "#00D26A"), AiMetricItem("Theme", "BLUE/GOLD", "#38BDF8"))
                    )
                ),
                specialMatchTheme = SpecialMatchThemeConfig(
                    bannerTitle = "FLAGSHIP DERBY SHOWDOWN",
                    subtitle = "Special Broadcast Theme · Blue & Gold",
                    homeColorHex = "#004D98",
                    awayColorHex = "#FFC928",
                    backgroundHex = "#07101E",
                    accentHex = "#FFC928",
                    scoreboardStyle = "GOLD_PREMIUM",
                    animationStyle = "SHIMMER",
                    featuredBadge = "SPECIAL MATCH",
                    showAnimatedCrests = true
                )
            )
        ),
        AiFeatureTemplate(
            id = "tpl_champions_cup",
            name = "Champions Tournament Showcase",
            category = AiFeatureType.TOURNAMENT,
            tagline = "Trophy banner, custom colors, standings & knockout brackets",
            prompt = "Create a Champions Tournament feature with a special trophy, tournament banner, custom colors, team cards, standings and knockout brackets.",
            accentHex = "#00A8FF",
            defaultTargets = listOf(AiDisplayTarget.TOURNAMENT_PAGES, AiDisplayTarget.HOME),
            previewBlueprint = AiFeatureBlueprint(
                featureName = "Champions Cup Experience",
                summary = "Dedicated trophy showcase, competition standings snapshot, and knockout bracket preview.",
                featureType = AiFeatureType.TOURNAMENT.name,
                analysis = AiFeatureAnalysis(
                    featureName = "Champions Cup Experience",
                    purpose = "Highlight premier knockout tournaments across SG Football.",
                    requiredPages = listOf("Tournaments", "Home"),
                    uiComponents = listOf("Trophy Showcase", "Knockout Bracket", "Stats Grid"),
                    requiredData = listOf("Tournament Standings", "Bracket Fixtures", "Participating Clubs"),
                    requiredPermissions = listOf(AiFeaturePermissions.VIEW, AiFeaturePermissions.PUBLISH),
                    dependencies = listOf("Tournaments Collection"),
                    backendRequirements = listOf("aiFeatures feature flag")
                ),
                theme = AiFeatureTheme("#00A8FF", "#38BDF8", "#FFC928", "#070D19", "#131E32", "#FFFFFF", "VERTICAL", "SHIMMER", "CHAMPIONS"),
                blocks = listOf(
                    AiFeatureBlock("c1", AiBlockType.TROPHY_SHOWCASE.name, "CHAMPIONS TOURNAMENT", "Road to the Final · Knockout Stage", "OFFICIAL CUP", "View Standings", "#FFC928"),
                    AiFeatureBlock("c2", AiBlockType.TOURNAMENT_BRACKET.name, "KNOCKOUT BRACKET PREVIEW", "Quarter-Finals → Semi-Finals → Final", "LIVE PATH", "", "#00A8FF",
                        options = listOf("QF1: Group A #1 vs Group B #2", "QF2: Group C #1 vs Group D #2", "SF1: Winner QF1 vs Winner QF2", "GRAND FINAL")
                    )
                )
            )
        ),
        AiFeatureTemplate(
            id = "tpl_live_scoreboard",
            name = "Modern Live Scoreboard",
            category = AiFeatureType.MATCH,
            tagline = "Animated score pulse, match clock & goal alert strip",
            prompt = "Create a new live scoreboard with a modern design, animated score changes, team logos, match clock and goal notifications.",
            accentHex = "#00D26A",
            defaultTargets = listOf(AiDisplayTarget.MATCH_CENTER, AiDisplayTarget.HOME),
            previewBlueprint = AiFeatureBlueprint(
                featureName = "Pulse Live Scoreboard",
                summary = "High-contrast animated matchday scoreboard with real-time clock pulse and goal alert bar.",
                featureType = AiFeatureType.MATCH.name,
                theme = AiFeatureTheme("#00A8FF", "#00D26A", "#FF304F", "#080B10", "#191F2A", "#FFFFFF", "DIAGONAL", "PULSE", "LIVE PULSE"),
                blocks = listOf(
                    AiFeatureBlock("s1", AiBlockType.SPECIAL_SCOREBOARD.name, "PULSE MATCH SCOREBOARD", "Live clock & instant goal flash banner", "LIVE NOW", "Open Match", "#00D26A",
                        metrics = listOf(AiMetricItem("Clock", "LIVE", "#00D26A"), AiMetricItem("Alerts", "GOALS", "#FF304F"), AiMetricItem("Style", "MODERN", "#38BDF8"))
                    ),
                    AiFeatureBlock("s2", AiBlockType.BADGE_STRIP.name, "KEY EVENTS FEED", "Instant goal, card & VAR notifications", "REAL-TIME", "", "#38BDF8",
                        options = listOf("GOAL ALERT", "YELLOW / RED CARD", "VAR CHECK", "FULL-TIME")
                    )
                )
            )
        ),
        AiFeatureTemplate(
            id = "tpl_potm",
            name = "Player of the Month Voting",
            category = AiFeatureType.FOOTBALL,
            tagline = "Featured player spotlight, key stats & fan vote card",
            prompt = "Create a Player of the Month feature with player photos, statistics, voting and a featured player banner.",
            accentHex = "#38BDF8",
            defaultTargets = listOf(AiDisplayTarget.HOME, AiDisplayTarget.PLAYER_PAGES),
            previewBlueprint = AiFeatureBlueprint(
                featureName = "Player of the Month",
                summary = "Interactive spotlight card featuring nominee metrics and fan voting preview.",
                featureType = AiFeatureType.FOOTBALL.name,
                theme = AiFeatureTheme("#38BDF8", "#00A8FF", "#FFC928", "#080B10", "#191F2A", "#FFFFFF", "RADIAL", "SHIMMER", "POTM"),
                blocks = listOf(
                    AiFeatureBlock("p1", AiBlockType.FEATURED_PLAYER.name, "PLAYER OF THE MONTH", "Cast your vote for this month's standout performer", "AWARD VOTING", "Vote Now", "#FFC928",
                        metrics = listOf(AiMetricItem("Nominees", "4", "#38BDF8"), AiMetricItem("Category", "MVP", "#FFC928"), AiMetricItem("Status", "OPEN", "#00D26A"))
                    ),
                    AiFeatureBlock("p2", AiBlockType.VOTING_CARD.name, "CHOOSE YOUR WINNER", "Select a nominee to preview interactive voting", "FAN POLL", "Submit Vote", "#00A8FF",
                        options = listOf("Top Scorer Nominee", "Playmaker Nominee", "Midfield Maestro", "Golden Glove GK")
                    )
                )
            )
        ),
        AiFeatureTemplate(
            id = "tpl_comp_cards",
            name = "Special Competition Cards",
            category = AiFeatureType.DESIGN,
            tagline = "Gradient league cards with custom emblems & visual polish",
            prompt = "Create special tournament cards with custom backgrounds, competition logos, gradients and unique visual effects.",
            accentHex = "#9B87F5",
            defaultTargets = listOf(AiDisplayTarget.TOURNAMENT_PAGES, AiDisplayTarget.HOME),
            previewBlueprint = AiFeatureBlueprint(
                featureName = "Gradient Competition Cards",
                summary = "Visual deck of signature tournament cards with glowing borders and seasonal badges.",
                featureType = AiFeatureType.DESIGN.name,
                theme = AiFeatureTheme("#00A8FF", "#9B87F5", "#FFC928", "#080B10", "#191F2A", "#FFFFFF", "DIAGONAL", "SHIMMER", "PREMIUM CARDS"),
                blocks = listOf(
                    AiFeatureBlock("k1", AiBlockType.COMPETITION_CARDS.name, "SIGNATURE COMPETITIONS", "Custom gradient competition showcase", "2026/27 SEASON", "Explore Cups", "#9B87F5",
                        options = listOf("SG Premier Cup", "Continental Champions", "Youth Rising League", "Women's Super Series")
                    ),
                    AiFeatureBlock("k2", AiBlockType.CTA_BANNER.name, "LAUNCH YOUR OWN CUP", "Create tournaments with instant brackets & live scores", "ORGANIZER READY", "Create Tournament", "#00A8FF")
                )
            )
        )
    )
}
