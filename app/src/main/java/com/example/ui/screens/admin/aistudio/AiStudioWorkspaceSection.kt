package com.example.ui.screens.admin.aistudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiDisplayTarget
import com.example.data.model.AiFeatureConfig
import com.example.data.model.AiFeatureType
import com.example.data.model.AiGenerationStep
import com.example.data.model.AiPublishMode
import com.example.data.model.AiStarterTemplates
import com.example.data.model.TournamentMatchDoc
import com.example.ui.components.AiFeatureBlueprintPreview
import com.example.ui.screens.admin.AdminCard
import com.example.ui.screens.admin.AdminSectionHeader
import com.example.ui.screens.admin.AdminStatusPill
import com.example.ui.screens.admin.parseHexColor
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
import com.example.viewmodel.AiGenState
import com.example.viewmodel.AiStudioViewModel

/**
 * Split-screen AI Feature Builder workspace inside the SG Football Super Admin Dashboard.
 * Switches cleanly between side-by-side panels (tablets/desktop) and tabbed view (phones).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioWorkspaceSection(
    aiVm: AiStudioViewModel,
    matches: List<TournamentMatchDoc>,
    canPublish: Boolean,
    canEdit: Boolean
) {
    val prompt by aiVm.prompt.collectAsStateWithLifecycle()
    val refinement by aiVm.refinementInput.collectAsStateWithLifecycle()
    val selectedType by aiVm.selectedType.collectAsStateWithLifecycle()
    val targetMatchId by aiVm.targetMatchId.collectAsStateWithLifecycle()
    val targetMatchLabel by aiVm.targetMatchLabel.collectAsStateWithLifecycle()
    val blueprint by aiVm.draftBlueprint.collectAsStateWithLifecycle()
    val config by aiVm.draftConfig.collectAsStateWithLifecycle()
    val draftName by aiVm.draftName.collectAsStateWithLifecycle()
    val draftDesc by aiVm.draftDescription.collectAsStateWithLifecycle()
    val draftVersion by aiVm.draftVersion.collectAsStateWithLifecycle()
    val draftStatus by aiVm.draftStatus.collectAsStateWithLifecycle()
    val activeStep by aiVm.activeStep.collectAsStateWithLifecycle()
    val genState by aiVm.genState.collectAsStateWithLifecycle()
    val chatMessages by aiVm.chatMessages.collectAsStateWithLifecycle()
    val testResults by aiVm.testResults.collectAsStateWithLifecycle()
    val lastTestPassed by aiVm.lastTestPassed.collectAsStateWithLifecycle()
    val saving by aiVm.saving.collectAsStateWithLifecycle()

    var showConfigDialog by remember { mutableStateOf(false) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var showMatchPicker by remember { mutableStateOf(false) }
    var mobileTab by remember { mutableIntStateOf(0) }

    val isRunning = genState is AiGenState.Running

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            title = "AI Feature Builder",
            subtitle = "Describe a feature or Special Match theme — Gemini builds a native SG Football blueprint.",
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { showConfigDialog = true }, modifier = Modifier.testTag("ai_config_btn")) {
                        Icon(Icons.Default.Tune, contentDescription = "Configure", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Config", maxLines = 1)
                    }
                    OutlinedButton(onClick = { aiVm.startNewFeature() }) {
                        Icon(Icons.Default.Add, contentDescription = "New feature", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", maxLines = 1)
                    }
                }
            }
        )

        // 6-Step Generation Progress Bar
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AiGenerationStep.entries) { step ->
                val done = step.index < activeStep.index
                val active = step == activeStep
                val c = when {
                    active -> SgPrimaryBlue
                    done -> SgSuccessGreen
                    else -> SgTextSecondary
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (active) SgPrimaryBlue.copy(alpha = 0.2f) else SgBgSecondary,
                    border = BorderStroke(1.dp, if (active || done) c else SgBorder)
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${step.index}. ${step.label}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal), color = c)
                    }
                }
            }
        }

        // Left: Prompt & Refinement Chat
        val promptPanel: @Composable () -> Unit = {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    AdminCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("1. Feature Prompt", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            AdminStatusPill("v$draftVersion · ${draftStatus.label}", parseHexColor(draftStatus.badgeHex))
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(AiFeatureType.entries) { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { aiVm.setSelectedType(type) },
                                    label = { Text(type.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        // Optional Special Match binding
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SgBgSecondary,
                            border = BorderStroke(1.dp, if (targetMatchId.isNotBlank()) SgWarningYellow else SgBorder),
                            modifier = Modifier.fillMaxWidth().clickable { showMatchPicker = true }
                        ) {
                            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Special Match Target (optional)", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    Text(
                                        targetMatchLabel.ifBlank { "Tap to attach a custom theme to a match" },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (targetMatchId.isNotBlank()) SgWarningYellow else SgTextMain,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(if (targetMatchId.isNotBlank()) "Change" else "Pick", style = MaterialTheme.typography.labelSmall, color = SgPrimaryBlue)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = aiVm::setPrompt,
                            label = { Text("Describe the SG Football feature you want") },
                            placeholder = { Text("e.g. Create a special match design with blue and gold theme, animated crests and custom scoreboard…") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        // Quick prompt chips from user's 5 examples
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AiStarterTemplates.all.take(5).forEach { tpl ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SgPrimaryBlue.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.35f)),
                                    modifier = Modifier.clickable { aiVm.setPrompt(tpl.prompt); aiVm.setSelectedType(tpl.category) }
                                ) {
                                    Text(tpl.name.substringBefore(" ("), style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { aiVm.generateFromPrompt() },
                            enabled = !isRunning && canEdit,
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_generate_btn")
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF001423))
                                Spacer(Modifier.width(8.dp))
                                Text((genState as AiGenState.Running).statusText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate with AI", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Refinement Chat
                item {
                    AdminCard {
                        Text("AI Refinement Assistant", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                        Spacer(Modifier.height(6.dp))
                        if (chatMessages.isEmpty()) {
                            Text("Generate a feature or pick a template, then ask AI to adjust colors, animations, buttons, or layout.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                chatMessages.takeLast(8).forEach { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (msg.isUser) SgPrimaryBlue.copy(alpha = 0.2f) else SgBgSecondary,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            (if (msg.isUser) "You: " else "AI: ") + msg.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (msg.isUser) Color.White else SgTextMain,
                                            modifier = Modifier.padding(9.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = refinement,
                                onValueChange = aiVm::setRefinementInput,
                                placeholder = { Text("Tell AI what you want to change…", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("ai_refine_input")
                            )
                            Spacer(Modifier.width(6.dp))
                            IconButton(
                                onClick = { aiVm.refineCurrentFeature() },
                                enabled = !isRunning && blueprint != null && canEdit,
                                modifier = Modifier.testTag("ai_refine_send_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send refinement", tint = if (blueprint != null) SgPrimaryBlue else SgTextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Right: Live Isolated Preview + Analysis
        val previewPanel: @Composable () -> Unit = {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    if (blueprint == null) {
                        AdminCard {
                            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Isolated Feature Preview", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                Text("Submit a prompt or load a template to interact with the live native preview before publishing.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            }
                        }
                    } else {
                        AiFeatureBlueprintPreview(blueprint = blueprint!!)
                    }
                }

                blueprint?.let { bp ->
                    item {
                        AdminCard {
                            Text("AI Blueprint Analysis", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            Spacer(Modifier.height(4.dp))
                            Text(bp.analysis.purpose.ifBlank { bp.summary }, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            Spacer(Modifier.height(6.dp))
                            if (bp.analysis.requiredPages.isNotEmpty()) {
                                Text("Pages: ${bp.analysis.requiredPages.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                            }
                            if (bp.analysis.uiComponents.isNotEmpty()) {
                                Text("Components: ${bp.analysis.uiComponents.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = SgTextMain)
                            }
                            if (bp.analysis.requiredData.isNotEmpty()) {
                                Text("Data: ${bp.analysis.requiredData.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                            }
                            if (bp.analysis.missingApiNotice.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                AdminStatusPill("API NOTE: ${bp.analysis.missingApiNotice}", SgWarningYellow)
                            }
                        }
                    }
                }

                if (testResults.isNotEmpty()) {
                    item {
                        AdminCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Verification Checks", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                AdminStatusPill(if (lastTestPassed) "PASS" else "FIX REQUIRED", if (lastTestPassed) SgSuccessGreen else SgLiveRed)
                            }
                            Spacer(Modifier.height(6.dp))
                            testResults.forEach { res ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (res.passed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = when {
                                            !res.passed -> SgLiveRed
                                            res.isWarning -> SgWarningYellow
                                            else -> SgSuccessGreen
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("${res.category}: ${res.title}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                        Text(res.detail, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Responsive Split-Screen / Mobile Tabs
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if (maxWidth >= 760.dp) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f).fillMaxSize()) { promptPanel() }
                    Box(Modifier.weight(1f).fillMaxSize()) { previewPanel() }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    TabRow(selectedTabIndex = mobileTab, containerColor = SgCard, contentColor = SgPrimaryBlue) {
                        Tab(selected = mobileTab == 0, onClick = { mobileTab = 0 }, text = { Text("Prompt & Chat", maxLines = 1) })
                        Tab(selected = mobileTab == 1, onClick = { mobileTab = 1 }, text = { Text("Live Preview", maxLines = 1) })
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (mobileTab == 0) promptPanel() else previewPanel()
                    }
                }
            }
        }

        // Bottom Status & Action Bar
        Surface(color = SgBgSecondary, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, SgBorder), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val statusBanner = when (val s = genState) {
                    is AiGenState.Idle -> "Ready · Gemini via Firebase AI Logic (zero client API keys)" to SgTextSecondary
                    is AiGenState.Running -> s.statusText to SgPrimaryBlue
                    is AiGenState.Ready -> s.message to SgSuccessGreen
                    is AiGenState.Error -> s.message to SgLiveRed
                }
                Text(statusBanner.first, style = MaterialTheme.typography.labelSmall, color = statusBanner.second, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { aiVm.saveDraft() },
                        enabled = blueprint != null && !saving && canEdit,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ai_save_draft_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Draft", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { aiVm.runAutomatedTests(); mobileTab = 1 },
                        enabled = blueprint != null && !saving,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ai_test_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Test", maxLines = 1)
                    }
                    Button(
                        onClick = { showPublishDialog = true },
                        enabled = blueprint != null && !saving && canPublish,
                        colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0B)),
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("ai_publish_btn")
                    ) {
                        Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Publish", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showMatchPicker) {
        AlertDialog(
            onDismissRequest = { showMatchPicker = false },
            containerColor = SgCard,
            title = { Text("Select Match for Special Theme", color = SgTextMain) },
            text = {
                LazyColumn(Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        TextButton(onClick = { aiVm.setTargetMatch("", ""); showMatchPicker = false }) {
                            Text("Clear target match", color = SgTextSecondary)
                        }
                    }
                    items(matches, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SgBgSecondary,
                            modifier = Modifier.fillMaxWidth().clickable {
                                aiVm.setTargetMatch(m.id, "${m.homeTeamName} vs ${m.awayTeamName}")
                                showMatchPicker = false
                            }
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text("${m.homeTeamName} vs ${m.awayTeamName}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                Text("${m.status} · ${m.roundName}", style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMatchPicker = false }) { Text("Close") } }
        )
    }

    if (showConfigDialog) {
        AiFeatureConfigDialog(
            name = draftName,
            description = draftDesc,
            config = config,
            onDismiss = { showConfigDialog = false },
            onSave = { n, d, cfg ->
                aiVm.updateDraftName(n)
                aiVm.updateDraftDescription(d)
                aiVm.updateDraftConfig(cfg)
                showConfigDialog = false
            }
        )
    }

    if (showPublishDialog) {
        var mode by remember { mutableStateOf(AiPublishMode.IMMEDIATE) }
        var scheduleText by remember { mutableStateOf(config.scheduledAtLabel.ifBlank { "2027-01-15 18:00 UTC" }) }
        AlertDialog(
            onDismissRequest = { showPublishDialog = false },
            containerColor = SgCard,
            title = { Text("Approve & Publish Feature", color = SgTextMain) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Publishing enables this feature via SG Feature Flags without altering official match data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SgTextSecondary
                    )
                    AiPublishMode.entries.forEach { m ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { mode = m }
                        ) {
                            RadioButton(selected = mode == m, onClick = { mode = m })
                            Text(m.label, color = SgTextMain, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (mode == AiPublishMode.SCHEDULED) {
                        OutlinedTextField(
                            value = scheduleText,
                            onValueChange = { scheduleText = it },
                            label = { Text("Publish Window") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPublishDialog = false
                        aiVm.publishCurrentFeature(mode, if (mode == AiPublishMode.SCHEDULED) scheduleText else "")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0B))
                ) {
                    Text("Approve & Publish", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showPublishDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiFeatureConfigDialog(
    name: String,
    description: String,
    config: AiFeatureConfig,
    onDismiss: () -> Unit,
    onSave: (String, String, AiFeatureConfig) -> Unit
) {
    var localName by remember { mutableStateOf(name) }
    var localDesc by remember { mutableStateOf(description) }
    var visibility by remember { mutableStateOf(config.visibility) }
    var targets by remember { mutableStateOf(config.displayTargets.toSet()) }
    var startDate by remember { mutableStateOf(config.startDate) }
    var endDate by remember { mutableStateOf(config.endDate) }
    var countries by remember { mutableStateOf(config.targetCountries.joinToString(", ")) }
    var enabled by remember { mutableStateOf(config.enabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        title = { Text("Feature Configuration", color = SgTextMain) },
        text = {
            LazyColumn(Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(value = localName, onValueChange = { localName = it }, label = { Text("Feature Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = localDesc, onValueChange = { localDesc = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Feature Enabled", color = SgTextMain, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }
                item {
                    Text("Visibility", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PUBLIC", "ADMIN_ONLY", "SELECTED_USERS").forEach { v ->
                            FilterChip(selected = visibility == v, onClick = { visibility = v }, label = { Text(v.replace('_', ' '), style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
                item {
                    Text("Display Locations", style = MaterialTheme.typography.labelMedium, color = SgSecondaryBlue)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiDisplayTarget.entries.forEach { t ->
                            val active = t.name in targets
                            FilterChip(
                                selected = active,
                                onClick = { targets = if (active) targets - t.name else targets + t.name },
                                label = { Text(t.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date") }, placeholder = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End Date") }, placeholder = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = countries, onValueChange = { countries = it }, label = { Text("Countries (comma-separated, optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        localName.trim(),
                        localDesc.trim(),
                        config.copy(
                            visibility = visibility,
                            displayTargets = targets.toList().ifEmpty { listOf(AiDisplayTarget.HOME.name) },
                            startDate = startDate.trim(),
                            endDate = endDate.trim(),
                            targetCountries = countries.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            enabled = enabled
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423))
            ) {
                Text("Apply Config", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
