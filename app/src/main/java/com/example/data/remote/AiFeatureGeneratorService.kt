package com.example.data.remote

import android.util.Log
import com.example.data.model.AiFeatureBlueprint
import com.example.data.model.AiFeatureType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiFeatureGenerator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Generates and refines structured SG Football feature blueprints via Firebase AI Logic (`Firebase.ai`).
 * Uses `gemini-4-hydrogen` (ThinkingLevel.LOW) with automatic transient failover to
 * `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL). No client-side API keys required.
 */
class AiFeatureGeneratorService {

    private val systemPrompt = content {
        text(
            """
            You are the SG Football AI Feature Builder architect.
            Convert natural-language administrator requests into structured, declarative JSON feature blueprints
            that render natively inside the SG Football Android app (Jetpack Compose).

            DESIGN SYSTEM:
            - Default dark background: #080B10, cards: #191F2A, primary blue: #00A8FF, accent blue: #38BDF8, white text: #FFFFFF.
            - Use high-contrast football-premium palettes when requested (e.g., El Clásico blue #004D98, gold #FFC928, white #FFFFFF).

            SAFETY & DATA RULES:
            - Never produce executable code, shell scripts, dynamic code loading, or destructive database mutations.
            - Special Match Design features are visual overlays ONLY; they never alter official scores, match clocks, or statistics.
            - Never claim unavailable live third-party APIs are connected; if an external feed would be needed, describe it in analysis.missingApiNotice.
            - Allowed block types: HERO_BANNER, SPECIAL_SCOREBOARD, VOTING_CARD, STATS_GRID, TOURNAMENT_BRACKET, TROPHY_SHOWCASE, COMPETITION_CARDS, FEATURED_PLAYER, PREDICTION_POLL, BADGE_STRIP, CTA_BANNER.
            - Allowed featureType values: DESIGN, FOOTBALL, TOURNAMENT, MATCH, PLATFORM, SPECIAL_MATCH_THEME.
            - Allowed scoreboardStyle values: CLASSIC, BROADCAST, GOLD_PREMIUM, NEON_DERBY.
            - Allowed animationStyle values: SHIMMER, PULSE, STATIC.
            - Keep text crisp, concise, and professional for a live football platform.
            - Output 2 to 4 well-structured UI blocks.
            """.trimIndent()
        )
    }

    private val blueprintSchema: Schema = Schema.obj(
        properties = mapOf(
            "featureName" to Schema.string("Short professional feature name (max 48 chars)"),
            "summary" to Schema.string("1-2 sentence explanation of what this feature does"),
            "featureType" to Schema.string("One of: DESIGN, FOOTBALL, TOURNAMENT, MATCH, PLATFORM, SPECIAL_MATCH_THEME"),
            "changeLogNote" to Schema.string("Brief note describing this generation or refinement"),
            "analysis" to Schema.obj(
                properties = mapOf(
                    "featureName" to Schema.string("Feature name"),
                    "purpose" to Schema.string("Clear purpose statement"),
                    "requiredPages" to Schema.array(Schema.string("App screen/page")),
                    "uiComponents" to Schema.array(Schema.string("UI component name")),
                    "requiredData" to Schema.array(Schema.string("Firestore data/entity needed")),
                    "requiredPermissions" to Schema.array(Schema.string("Permission key")),
                    "dependencies" to Schema.array(Schema.string("Existing SG Football module dependency")),
                    "backendRequirements" to Schema.array(Schema.string("Backend or flag requirement")),
                    "missingApiNotice" to Schema.string("Empty string if none, or honest note if external API is missing")
                ),
                optionalProperties = listOf("missingApiNotice")
            ),
            "theme" to Schema.obj(
                properties = mapOf(
                    "primaryHex" to Schema.string("Hex color like #00A8FF"),
                    "secondaryHex" to Schema.string("Hex color like #38BDF8"),
                    "accentHex" to Schema.string("Hex color like #FFC928"),
                    "backgroundHex" to Schema.string("Hex color like #080B10"),
                    "surfaceHex" to Schema.string("Hex color like #191F2A"),
                    "textHex" to Schema.string("Hex color like #FFFFFF"),
                    "gradientStyle" to Schema.string("DIAGONAL, VERTICAL, or RADIAL"),
                    "animationStyle" to Schema.string("SHIMMER, PULSE, or STATIC"),
                    "featuredBadge" to Schema.string("Short uppercase badge text")
                )
            ),
            "blocks" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string("Short unique block ID"),
                        "type" to Schema.string("HERO_BANNER, SPECIAL_SCOREBOARD, VOTING_CARD, STATS_GRID, TOURNAMENT_BRACKET, TROPHY_SHOWCASE, COMPETITION_CARDS, FEATURED_PLAYER, PREDICTION_POLL, BADGE_STRIP, or CTA_BANNER"),
                        "title" to Schema.string("Block headline"),
                        "subtitle" to Schema.string("Block subtitle"),
                        "badgeText" to Schema.string("Short uppercase badge label"),
                        "ctaLabel" to Schema.string("Action button label or empty string"),
                        "accentHex" to Schema.string("Hex accent color"),
                        "metrics" to Schema.array(
                            Schema.obj(
                                properties = mapOf(
                                    "label" to Schema.string("Metric label"),
                                    "value" to Schema.string("Metric value"),
                                    "accentHex" to Schema.string("Hex color")
                                )
                            )
                        ),
                        "options" to Schema.array(Schema.string("Choice, bracket round, tag, or card title"))
                    ),
                    optionalProperties = listOf("metrics", "options", "ctaLabel", "badgeText")
                )
            ),
            "specialMatchTheme" to Schema.obj(
                properties = mapOf(
                    "targetMatchId" to Schema.string("Target match ID or empty string"),
                    "bannerTitle" to Schema.string("Special match banner headline"),
                    "subtitle" to Schema.string("Short subtitle"),
                    "homeColorHex" to Schema.string("Home team theme hex"),
                    "awayColorHex" to Schema.string("Away team theme hex"),
                    "backgroundHex" to Schema.string("Match background hex"),
                    "accentHex" to Schema.string("Highlight accent hex"),
                    "scoreboardStyle" to Schema.string("CLASSIC, BROADCAST, GOLD_PREMIUM, or NEON_DERBY"),
                    "animationStyle" to Schema.string("SHIMMER, PULSE, or STATIC"),
                    "featuredBadge" to Schema.string("Badge text like SPECIAL MATCH"),
                    "showAnimatedCrests" to Schema.boolean("Whether team crests animate")
                ),
                optionalProperties = listOf("targetMatchId")
            )
        ),
        optionalProperties = listOf("specialMatchTheme")
    )

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = blueprintSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects ThinkingLevel.MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    suspend fun generateFeature(
        prompt: String,
        preferredType: AiFeatureType,
        targetMatchId: String = "",
        targetMatchLabel: String = "",
        onStatus: (String) -> Unit = {}
    ): Result<AiFeatureBlueprint> {
        val fullPrompt = buildString {
            appendLine("Create an SG Football feature blueprint for this administrator request:")
            appendLine(prompt.trim())
            appendLine()
            appendLine("Preferred featureType: ${preferredType.name}")
            if (targetMatchId.isNotBlank() || targetMatchLabel.isNotBlank()) {
                appendLine("Selected special match: $targetMatchLabel (id: $targetMatchId)")
                appendLine("Include specialMatchTheme configured with targetMatchId='$targetMatchId'. Remember: visual overlay only, do not alter official match score or data.")
            }
        }
        return runStructuredInference(fullPrompt, onStatus)
    }

    suspend fun refineFeature(
        current: AiFeatureBlueprint,
        instruction: String,
        onStatus: (String) -> Unit = {}
    ): Result<AiFeatureBlueprint> {
        val fullPrompt = buildString {
            appendLine("Update the existing SG Football feature blueprint based ONLY on the administrator's refinement request below while preserving unrelated fields and work:")
            appendLine("Refinement request: ${instruction.trim()}")
            appendLine()
            appendLine("Current blueprint JSON:")
            appendLine(current.toJsonString())
        }
        return runStructuredInference(fullPrompt, onStatus)
    }

    private suspend fun runStructuredInference(
        promptText: String,
        onStatus: (String) -> Unit
    ): Result<AiFeatureBlueprint> {
        onStatus("Analyzing prompt with Gemini…")
        val rawJson = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                collectStream(primaryModel, promptText, onStatus)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
            onStatus("Primary model busy — switching to fast fallback…")
            tryFallback(promptText, onStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isTransientAiFailure(e)) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Transient failure on primary model (${e.message}); failing over", e)
                onStatus("Retrying with fast Gemini fallback…")
                tryFallback(promptText, onStatus)
            } else {
                Log.e(TAG, "Non-transient Firebase AI error", e)
                return Result.failure(e)
            }
        } ?: return Result.failure(IllegalStateException("Empty response from Gemini."))

        onStatus("Validating generated blueprint…")
        val parsed = AiFeatureBlueprint.fromJsonString(rawJson)
            ?: return Result.failure(IllegalStateException("Gemini returned unreadable blueprint JSON. Please retry with a clearer prompt."))
        return Result.success(parsed)
    }

    private suspend fun tryFallback(
        promptText: String,
        onStatus: (String) -> Unit
    ): String? {
        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                collectStream(fallbackModel, promptText, onStatus)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.e(TAG, "Fallback model timed out", e)
            throw IllegalStateException("AI request timed out. Please try a shorter prompt and retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback model failed", e)
            throw e
        }
    }

    private suspend fun collectStream(
        model: GenerativeModel,
        promptText: String,
        onStatus: (String) -> Unit
    ): String {
        val sb = StringBuilder()
        var announced = false
        model.generateContentStream(promptText).collect { chunk ->
            val part = chunk.text
            if (!part.isNullOrEmpty()) {
                sb.append(part)
                if (!announced) {
                    announced = true
                    onStatus("Generating interface & configuration…")
                }
            }
        }
        return sb.toString()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }
}
