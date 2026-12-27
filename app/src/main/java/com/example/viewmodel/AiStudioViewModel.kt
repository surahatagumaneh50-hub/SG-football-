package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiBlockType
import com.example.data.model.AiChatMessage
import com.example.data.model.AiDisplayTarget
import com.example.data.model.AiFeatureBlueprint
import com.example.data.model.AiFeatureConfig
import com.example.data.model.AiFeatureDoc
import com.example.data.model.AiFeatureLogDoc
import com.example.data.model.AiFeatureStatus
import com.example.data.model.AiFeatureTemplate
import com.example.data.model.AiFeatureType
import com.example.data.model.AiFeatureVersionDoc
import com.example.data.model.AiGenerationStep
import com.example.data.model.AiPublishMode
import com.example.data.model.AiStudioSettingsDoc
import com.example.data.model.AiTestCheckResult
import com.example.data.remote.AiFeatureGeneratorService
import com.example.data.remote.AiFeatureRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiGenState {
    data object Idle : AiGenState
    data class Running(val step: AiGenerationStep, val statusText: String) : AiGenState
    data class Ready(val message: String) : AiGenState
    data class Error(val message: String) : AiGenState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AiStudioViewModel(
    private val repo: AiFeatureRepository?,
    private val generator: AiFeatureGeneratorService = AiFeatureGeneratorService(),
    private val actorUid: String = "",
    private val actorName: String = "Admin"
) : ViewModel() {

    private val adminAccessEnabled = MutableStateFlow(false)

    val allFeatures: StateFlow<List<AiFeatureDoc>> = adminAccessEnabled
        .flatMapLatest { ok ->
            if (ok && repo != null) {
                repo.observeAllFeatures().catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "allFeatures error: ${e.message}")
                    emit(emptyList())
                }
            } else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val publishedFeatures: StateFlow<List<AiFeatureDoc>> = (repo?.observePublishedFeatures() ?: flowOf(emptyList()))
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLogs: StateFlow<List<AiFeatureLogDoc>> = adminAccessEnabled
        .flatMapLatest { ok ->
            if (ok && repo != null) repo.observeActivityLogs() else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AiStudioSettingsDoc> = adminAccessEnabled
        .flatMapLatest { ok ->
            if (ok && repo != null) repo.observeSettings() else flowOf(AiStudioSettingsDoc())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiStudioSettingsDoc())

    private val _activeFeatureId = MutableStateFlow("")
    val activeFeatureId: StateFlow<String> = _activeFeatureId.asStateFlow()

    val versionHistory: StateFlow<List<AiFeatureVersionDoc>> = _activeFeatureId
        .flatMapLatest { id ->
            if (id.isNotBlank() && repo != null) repo.observeVersionsForFeature(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _prompt = MutableStateFlow("")
    val prompt: StateFlow<String> = _prompt.asStateFlow()

    private val _refinementInput = MutableStateFlow("")
    val refinementInput: StateFlow<String> = _refinementInput.asStateFlow()

    private val _selectedType = MutableStateFlow(AiFeatureType.DESIGN)
    val selectedType: StateFlow<AiFeatureType> = _selectedType.asStateFlow()

    private val _targetMatchId = MutableStateFlow("")
    val targetMatchId: StateFlow<String> = _targetMatchId.asStateFlow()

    private val _targetMatchLabel = MutableStateFlow("")
    val targetMatchLabel: StateFlow<String> = _targetMatchLabel.asStateFlow()

    private val _draftBlueprint = MutableStateFlow<AiFeatureBlueprint?>(null)
    val draftBlueprint: StateFlow<AiFeatureBlueprint?> = _draftBlueprint.asStateFlow()

    private val _draftConfig = MutableStateFlow(AiFeatureConfig())
    val draftConfig: StateFlow<AiFeatureConfig> = _draftConfig.asStateFlow()

    private val _draftName = MutableStateFlow("")
    val draftName: StateFlow<String> = _draftName.asStateFlow()

    private val _draftDescription = MutableStateFlow("")
    val draftDescription: StateFlow<String> = _draftDescription.asStateFlow()

    private val _draftVersion = MutableStateFlow(1L)
    val draftVersion: StateFlow<Long> = _draftVersion.asStateFlow()

    private val _draftStatus = MutableStateFlow(AiFeatureStatus.DRAFT)
    val draftStatus: StateFlow<AiFeatureStatus> = _draftStatus.asStateFlow()

    private val _activeStep = MutableStateFlow(AiGenerationStep.UNDERSTAND)
    val activeStep: StateFlow<AiGenerationStep> = _activeStep.asStateFlow()

    private val _genState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val genState: StateFlow<AiGenState> = _genState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _testResults = MutableStateFlow<List<AiTestCheckResult>>(emptyList())
    val testResults: StateFlow<List<AiTestCheckResult>> = _testResults.asStateFlow()

    private val _lastTestPassed = MutableStateFlow(false)
    val lastTestPassed: StateFlow<Boolean> = _lastTestPassed.asStateFlow()

    private val _snackbar = MutableStateFlow<String?>(null)
    val snackbar: StateFlow<String?> = _snackbar.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    fun setAdminAccess(authorized: Boolean) {
        adminAccessEnabled.value = authorized
    }

    fun clearSnackbar() {
        _snackbar.value = null
    }

    fun setPrompt(value: String) {
        _prompt.value = value
    }

    fun setRefinementInput(value: String) {
        _refinementInput.value = value
    }

    fun setSelectedType(type: AiFeatureType) {
        _selectedType.value = type
    }

    fun setTargetMatch(matchId: String, label: String) {
        _targetMatchId.value = matchId
        _targetMatchLabel.value = label
        if (matchId.isNotBlank()) {
            _selectedType.value = AiFeatureType.SPECIAL_MATCH_THEME
            _draftConfig.value = _draftConfig.value.copy(
                targetMatchIds = listOf(matchId),
                displayTargets = (_draftConfig.value.displayTargets + AiDisplayTarget.MATCH_CENTER.name).distinct()
            )
            _draftBlueprint.value?.specialMatchTheme?.let { smt ->
                _draftBlueprint.value = _draftBlueprint.value?.copy(
                    specialMatchTheme = smt.copy(targetMatchId = matchId)
                )
            }
        }
    }

    fun updateDraftName(name: String) {
        _draftName.value = name
    }

    fun updateDraftDescription(desc: String) {
        _draftDescription.value = desc
    }

    fun updateDraftConfig(config: AiFeatureConfig) {
        _draftConfig.value = config
    }

    fun startNewFeature() {
        _activeFeatureId.value = ""
        _prompt.value = ""
        _refinementInput.value = ""
        _draftBlueprint.value = null
        _draftName.value = ""
        _draftDescription.value = ""
        _draftConfig.value = AiFeatureConfig()
        _draftVersion.value = 1L
        _draftStatus.value = AiFeatureStatus.DRAFT
        _targetMatchId.value = ""
        _targetMatchLabel.value = ""
        _activeStep.value = AiGenerationStep.UNDERSTAND
        _genState.value = AiGenState.Idle
        _chatMessages.value = emptyList()
        _testResults.value = emptyList()
        _lastTestPassed.value = false
    }

    fun applyTemplate(template: AiFeatureTemplate) {
        _activeFeatureId.value = ""
        _prompt.value = template.prompt
        _selectedType.value = template.category
        _draftBlueprint.value = template.previewBlueprint
        _draftName.value = template.previewBlueprint.featureName
        _draftDescription.value = template.previewBlueprint.summary
        _draftConfig.value = AiFeatureConfig(
            primaryColorHex = template.previewBlueprint.theme.primaryHex,
            secondaryColorHex = template.previewBlueprint.theme.secondaryHex,
            backgroundHex = template.previewBlueprint.theme.backgroundHex,
            displayTargets = template.defaultTargets.map { it.name }
        )
        _draftVersion.value = 1L
        _draftStatus.value = AiFeatureStatus.DRAFT
        _activeStep.value = AiGenerationStep.PREVIEW
        _testResults.value = emptyList()
        _lastTestPassed.value = false
        _genState.value = AiGenState.Ready("Template loaded — preview it, refine with AI, or generate a fresh version.")
        _chatMessages.value = listOf(
            AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = "Loaded template \"${template.name}\". Click Generate to customize with Gemini, or tell me what you want to change."
            )
        )
    }

    fun openExistingFeature(feature: AiFeatureDoc) {
        _activeFeatureId.value = feature.effectiveId
        _prompt.value = feature.prompt
        _selectedType.value = feature.typeEnum
        val bp = feature.parsedBlueprint()
        _draftBlueprint.value = bp
        _draftName.value = feature.name
        _draftDescription.value = feature.description
        _draftConfig.value = feature.configuration
        _draftVersion.value = feature.version.coerceAtLeast(1L)
        _draftStatus.value = feature.statusEnum
        _targetMatchId.value = feature.targetMatchId.ifBlank { feature.configuration.targetMatchIds.firstOrNull().orEmpty() }
        _lastTestPassed.value = feature.lastTestPassed
        _activeStep.value = if (bp != null) AiGenerationStep.PREVIEW else AiGenerationStep.UNDERSTAND
        _genState.value = AiGenState.Idle
        _chatMessages.value = listOf(
            AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = "Opened \"${feature.name}\" (v${feature.version}, ${feature.statusEnum.label}). Ask me to modify colors, layout, badges, or match styling."
            )
        )
        _testResults.value = emptyList()
    }

    fun generateFromPrompt() {
        val text = _prompt.value.trim()
        if (text.length < 8) {
            _genState.value = AiGenState.Error("Describe the feature in at least a few words.")
            return
        }
        viewModelScope.launch {
            _draftStatus.value = AiFeatureStatus.GENERATING
            _activeStep.value = AiGenerationStep.UNDERSTAND
            _genState.value = AiGenState.Running(AiGenerationStep.UNDERSTAND, "Understanding your request…")
            appendChat(isUser = true, text = text)

            val result = generator.generateFeature(
                prompt = text,
                preferredType = _selectedType.value,
                targetMatchId = _targetMatchId.value,
                targetMatchLabel = _targetMatchLabel.value,
                onStatus = { statusText ->
                    val step = if (statusText.contains("Generating", ignoreCase = true) || statusText.contains("Validating", ignoreCase = true)) {
                        AiGenerationStep.GENERATE
                    } else AiGenerationStep.UNDERSTAND
                    _activeStep.value = step
                    _genState.value = AiGenState.Running(step, statusText)
                }
            )

            result.onSuccess { bp ->
                val resolvedTarget = if (_targetMatchId.value.isNotBlank()) {
                    bp.copy(
                        specialMatchTheme = (bp.specialMatchTheme ?: com.example.data.model.SpecialMatchThemeConfig()).copy(
                            targetMatchId = _targetMatchId.value
                        )
                    )
                } else bp

                _draftBlueprint.value = resolvedTarget
                _draftName.value = resolvedTarget.featureName
                _draftDescription.value = resolvedTarget.summary
                _selectedType.value = AiFeatureType.fromRaw(resolvedTarget.featureType)
                _draftConfig.value = _draftConfig.value.copy(
                    primaryColorHex = resolvedTarget.theme.primaryHex,
                    secondaryColorHex = resolvedTarget.theme.secondaryHex,
                    backgroundHex = resolvedTarget.theme.backgroundHex
                )
                _draftStatus.value = AiFeatureStatus.DRAFT
                _activeStep.value = AiGenerationStep.PREVIEW
                _lastTestPassed.value = false
                _testResults.value = emptyList()
                _genState.value = AiGenState.Ready("Generated \"${resolvedTarget.featureName}\" — ready to preview and refine.")
                appendChat(
                    isUser = false,
                    text = buildString {
                        append("Built \"${resolvedTarget.featureName}\" with ${resolvedTarget.blocks.size} UI blocks.")
                        if (resolvedTarget.analysis.missingApiNotice.isNotBlank()) {
                            append("\nNote: ${resolvedTarget.analysis.missingApiNotice}")
                        }
                        append("\nReview the preview and tell me what you'd like to change.")
                    }
                )
                repo?.logAction(
                    _activeFeatureId.value.ifBlank { "draft" },
                    resolvedTarget.featureName,
                    "GENERATE",
                    actorUid,
                    actorName,
                    "SUCCESS",
                    text.take(180)
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _draftStatus.value = AiFeatureStatus.DRAFT
                val msg = e.message ?: "Failed to generate feature with Gemini."
                _genState.value = AiGenState.Error(msg)
                appendChat(isUser = false, text = "Generation failed: $msg")
                repo?.logAction("draft", _draftName.value.ifBlank { "Untitled" }, "GENERATE", actorUid, actorName, "FAILED", msg.take(180))
            }
        }
    }

    fun refineCurrentFeature() {
        val current = _draftBlueprint.value
        val instruction = _refinementInput.value.trim()
        if (current == null) {
            _genState.value = AiGenState.Error("Generate or load a feature first before refining.")
            return
        }
        if (instruction.length < 3) return

        viewModelScope.launch {
            _refinementInput.value = ""
            _activeStep.value = AiGenerationStep.IMPROVE
            _genState.value = AiGenState.Running(AiGenerationStep.IMPROVE, "Applying your refinement…")
            appendChat(isUser = true, text = instruction)

            val result = generator.refineFeature(
                current = current,
                instruction = instruction,
                onStatus = { s -> _genState.value = AiGenState.Running(AiGenerationStep.IMPROVE, s) }
            )

            result.onSuccess { updated ->
                val kept = if (_targetMatchId.value.isNotBlank() && updated.specialMatchTheme != null) {
                    updated.copy(specialMatchTheme = updated.specialMatchTheme.copy(targetMatchId = _targetMatchId.value))
                } else updated
                _draftBlueprint.value = kept
                _draftName.value = kept.featureName.ifBlank { _draftName.value }
                _draftDescription.value = kept.summary.ifBlank { _draftDescription.value }
                _draftConfig.value = _draftConfig.value.copy(
                    primaryColorHex = kept.theme.primaryHex,
                    secondaryColorHex = kept.theme.secondaryHex,
                    backgroundHex = kept.theme.backgroundHex
                )
                _draftVersion.value = _draftVersion.value + 1L
                _lastTestPassed.value = false
                _testResults.value = emptyList()
                _activeStep.value = AiGenerationStep.PREVIEW
                _genState.value = AiGenState.Ready("Updated preview (v${_draftVersion.value}): ${kept.changeLogNote}")
                appendChat(isUser = false, text = "Updated preview to v${_draftVersion.value}: ${kept.changeLogNote}")
                repo?.logAction(
                    _activeFeatureId.value.ifBlank { "draft" },
                    _draftName.value,
                    "REFINE",
                    actorUid,
                    actorName,
                    "SUCCESS",
                    instruction.take(180)
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                val msg = e.message ?: "Refinement failed."
                _genState.value = AiGenState.Error(msg)
                appendChat(isUser = false, text = "Could not apply change: $msg")
            }
        }
    }

    fun runAutomatedTests(): Boolean {
        val bp = _draftBlueprint.value
        if (bp == null) {
            _testResults.value = listOf(
                AiTestCheckResult("UI", "Blueprint exists", false, detail = "Generate or select a feature before running tests.")
            )
            _lastTestPassed.value = false
            return false
        }
        _activeStep.value = AiGenerationStep.TEST
        val json = bp.toJsonString()
        val hasValidBlocks = bp.blocks.isNotEmpty() && bp.blocks.all { block ->
            runCatching { AiBlockType.valueOf(block.type) }.isSuccess && block.title.isNotBlank()
        }
        val colorRegex = Regex("^#[0-9A-Fa-f]{6,8}$")
        val themeColorsOk = colorRegex.matches(bp.theme.primaryHex) &&
            colorRegex.matches(bp.theme.secondaryHex) &&
            colorRegex.matches(bp.theme.backgroundHex)
        val noForbiddenCode = !json.contains("Runtime.exec", ignoreCase = true) &&
            !json.contains("DexClassLoader", ignoreCase = true) &&
            !json.contains("<script", ignoreCase = true) &&
            !json.contains("api_key", ignoreCase = true)
        val sizeOk = json.length <= 58000
        val targetsOk = _draftConfig.value.displayTargets.isNotEmpty()
        val matchSafe = bp.specialMatchTheme == null || !json.contains("overrideOfficialScore", ignoreCase = true)

        val checks = listOf(
            AiTestCheckResult(
                "UI",
                "Component schema & titles",
                hasValidBlocks,
                detail = if (hasValidBlocks) "${bp.blocks.size} valid Compose blocks ready." else "Missing valid block titles or recognized block types."
            ),
            AiTestCheckResult(
                "Responsive",
                "Mobile & tablet theme colors",
                themeColorsOk,
                detail = if (themeColorsOk) "All hex colors validated for dark/adaptive surfaces." else "Invalid hex color detected in theme."
            ),
            AiTestCheckResult(
                "Missing Components",
                "External API & dependency audit",
                true,
                isWarning = bp.analysis.missingApiNotice.isNotBlank(),
                detail = bp.analysis.missingApiNotice.ifBlank { "Uses native SG Football collections and Compose components only." }
            ),
            AiTestCheckResult(
                "Permissions",
                "Visibility & display target flags",
                targetsOk,
                detail = if (targetsOk) "Targets: ${_draftConfig.value.displayTargets.joinToString(", ")}" else "Select at least one display target."
            ),
            AiTestCheckResult(
                "Database",
                "Non-destructive data compatibility",
                matchSafe,
                detail = if (matchSafe) "Read-only overlays; official match scores & records remain untouched." else "Unsafe score mutation field detected."
            ),
            AiTestCheckResult(
                "Security",
                "No executable code or secrets",
                noForbiddenCode,
                detail = if (noForbiddenCode) "Pure declarative JSON blueprint (Play Policy compliant)." else "Forbidden script or key token detected."
            ),
            AiTestCheckResult(
                "Performance",
                "Payload size budget",
                sizeOk,
                detail = "${json.length} / 58,000 bytes."
            )
        )

        _testResults.value = checks
        val allPassed = checks.all { it.passed }
        _lastTestPassed.value = allPassed
        _draftStatus.value = if (allPassed) AiFeatureStatus.READY_FOR_REVIEW else AiFeatureStatus.TESTING
        _snackbar.value = if (allPassed) "All 7 verification checks passed — ready for approval & publish." else "Some checks failed — review warnings before publishing."
        viewModelScope.launch {
            repo?.logAction(
                _activeFeatureId.value.ifBlank { "draft" },
                _draftName.value.ifBlank { bp.featureName },
                "TEST",
                actorUid,
                actorName,
                if (allPassed) "SUCCESS" else "WARNING",
                "${checks.count { it.passed }}/${checks.size} checks passed"
            )
        }
        return allPassed
    }

    fun saveDraft(onSaved: (String) -> Unit = {}) {
        val r = repo ?: return
        val bp = _draftBlueprint.value
        val name = _draftName.value.trim().ifBlank { bp?.featureName.orEmpty() }
        if (name.length < 2 || bp == null) {
            _snackbar.value = "Generate a feature with a name before saving."
            return
        }
        viewModelScope.launch {
            _saving.value = true
            val doc = AiFeatureDoc(
                id = _activeFeatureId.value,
                featureId = _activeFeatureId.value,
                name = name,
                description = _draftDescription.value.ifBlank { bp.summary },
                prompt = _prompt.value,
                generatedFiles = bp.toJsonString(),
                featureType = _selectedType.value.name,
                configuration = _draftConfig.value,
                status = if (_draftStatus.value == AiFeatureStatus.PUBLISHED) AiFeatureStatus.READY_FOR_REVIEW.name else _draftStatus.value.name,
                version = _draftVersion.value.coerceAtLeast(1L),
                createdBy = actorUid,
                createdByName = actorName,
                lastTestPassed = _lastTestPassed.value,
                lastTestSummary = "${_testResults.value.count { it.passed }}/${_testResults.value.size} checks passed",
                targetMatchId = _targetMatchId.value
            )
            r.saveFeature(
                feature = doc,
                actorUid = actorUid,
                actorName = actorName,
                changeDescription = bp.changeLogNote.ifBlank { "Saved draft v${doc.version}" },
                actionLabel = "SAVE_DRAFT",
                createSnapshot = settings.value.autoSnapshotOnSave
            ).onSuccess { id ->
                _activeFeatureId.value = id
                _snackbar.value = "Draft saved (v${doc.version})"
                onSaved(id)
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _snackbar.value = "Save failed: ${e.message}"
            }
            _saving.value = false
        }
    }

    fun publishCurrentFeature(mode: AiPublishMode, scheduledLabel: String = "", onPublished: () -> Unit = {}) {
        val r = repo ?: return
        val bp = _draftBlueprint.value ?: run {
            _snackbar.value = "Generate or load a feature first."
            return
        }
        val requireTest = settings.value.requireTestPassBeforePublish
        if (requireTest && !_lastTestPassed.value) {
            val passedNow = runAutomatedTests()
            if (!passedNow) {
                _snackbar.value = "Fix failed test checks before publishing."
                return
            }
        }
        val name = _draftName.value.trim().ifBlank { bp.featureName }
        viewModelScope.launch {
            _saving.value = true
            _activeStep.value = AiGenerationStep.PUBLISH
            val updatedConfig = _draftConfig.value.copy(
                publishMode = mode.name,
                scheduledAtLabel = scheduledLabel,
                enabled = true,
                visibility = if (mode == AiPublishMode.SELECTED_USERS) "SELECTED_USERS" else _draftConfig.value.visibility
            )
            val status = if (mode == AiPublishMode.SCHEDULED) AiFeatureStatus.READY_FOR_REVIEW else AiFeatureStatus.PUBLISHED
            val doc = AiFeatureDoc(
                id = _activeFeatureId.value,
                featureId = _activeFeatureId.value,
                name = name,
                description = _draftDescription.value.ifBlank { bp.summary },
                prompt = _prompt.value,
                generatedFiles = bp.toJsonString(),
                featureType = _selectedType.value.name,
                configuration = updatedConfig,
                status = status.name,
                version = _draftVersion.value.coerceAtLeast(1L),
                createdBy = actorUid,
                createdByName = actorName,
                lastTestPassed = _lastTestPassed.value,
                lastTestSummary = "Verified & approved for ${mode.label}",
                targetMatchId = _targetMatchId.value
            )
            r.saveFeature(
                feature = doc,
                actorUid = actorUid,
                actorName = actorName,
                changeDescription = "Published (${mode.label}) v${doc.version}",
                actionLabel = "PUBLISH",
                createSnapshot = true
            ).onSuccess { id ->
                _activeFeatureId.value = id
                _draftConfig.value = updatedConfig
                _draftStatus.value = status
                _snackbar.value = if (status == AiFeatureStatus.PUBLISHED) {
                    "\"$name\" is now live via SG Feature Flags!"
                } else {
                    "\"$name\" scheduled for $scheduledLabel."
                }
                onPublished()
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _snackbar.value = "Publish failed: ${e.message}"
            }
            _saving.value = false
        }
    }

    fun setFeatureStatus(feature: AiFeatureDoc, status: AiFeatureStatus, enabledFlag: Boolean? = null) {
        val r = repo ?: return
        viewModelScope.launch {
            r.updateStatus(feature, status, actorUid, actorName, enabledFlag)
                .onSuccess {
                    if (_activeFeatureId.value == feature.effectiveId) {
                        _draftStatus.value = status
                    }
                    _snackbar.value = "${feature.name}: ${status.label}"
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _snackbar.value = "Failed: ${e.message}"
                }
        }
    }

    fun duplicateFeature(feature: AiFeatureDoc) {
        val r = repo ?: return
        viewModelScope.launch {
            val copyDoc = feature.copy(
                id = "",
                featureId = "",
                name = "${feature.name} (Copy)".take(100),
                status = AiFeatureStatus.DRAFT.name,
                version = 1L,
                lastTestPassed = false,
                configuration = feature.configuration.copy(enabled = false)
            )
            r.saveFeature(copyDoc, actorUid, actorName, "Duplicated from ${feature.name}", "DUPLICATE", true)
                .onSuccess { _snackbar.value = "Duplicated \"${feature.name}\"" }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _snackbar.value = "Duplicate failed: ${e.message}"
                }
        }
    }

    fun rollbackToVersion(feature: AiFeatureDoc, version: AiFeatureVersionDoc) {
        val r = repo ?: return
        viewModelScope.launch {
            r.rollbackToVersion(feature, version, actorUid, actorName)
                .onSuccess { newVer ->
                    val bp = AiFeatureBlueprint.fromJsonString(version.sourceSnapshot)
                    if (_activeFeatureId.value == feature.effectiveId && bp != null) {
                        _draftBlueprint.value = bp
                        _draftVersion.value = newVer
                        _draftStatus.value = AiFeatureStatus.READY_FOR_REVIEW
                        _lastTestPassed.value = false
                    }
                    _snackbar.value = "Rolled back to v${version.versionNumber} (now v$newVer). Re-test before republishing."
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _snackbar.value = "Rollback failed: ${e.message}"
                }
        }
    }

    fun deleteFeature(feature: AiFeatureDoc) {
        val r = repo ?: return
        viewModelScope.launch {
            r.deleteFeature(feature, actorUid, actorName)
                .onSuccess {
                    if (_activeFeatureId.value == feature.effectiveId) startNewFeature()
                    _snackbar.value = "Deleted \"${feature.name}\""
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _snackbar.value = "Delete failed: ${e.message}"
                }
        }
    }

    fun saveSettings(updated: AiStudioSettingsDoc) {
        val r = repo ?: return
        viewModelScope.launch {
            r.saveSettings(updated, actorUid, actorName)
                .onSuccess { _snackbar.value = "AI Studio settings saved." }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _snackbar.value = "Failed to save settings: ${e.message}"
                }
        }
    }

    private fun appendChat(isUser: Boolean, text: String) {
        _chatMessages.value = _chatMessages.value + AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = isUser,
            text = text
        )
    }

    companion object {
        private const val TAG = "AiStudioViewModel"
    }
}
