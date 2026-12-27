package com.example.ui.screens.admin.aistudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiFeatureDoc
import com.example.data.model.AiFeatureStatus
import com.example.data.model.AiPublishMode
import com.example.ui.components.AiFeatureBlueprintPreview
import com.example.ui.screens.admin.AdminCard
import com.example.ui.screens.admin.AdminSectionHeader
import com.example.ui.screens.admin.AdminStatusPill
import com.example.ui.screens.admin.parseHexColor
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.example.ui.theme.SgWarningYellow
import com.example.viewmodel.AiStudioViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AiPreviewTestingSection(
    aiVm: AiStudioViewModel,
    canPublish: Boolean
) {
    val blueprint by aiVm.draftBlueprint.collectAsStateWithLifecycle()
    val name by aiVm.draftName.collectAsStateWithLifecycle()
    val results by aiVm.testResults.collectAsStateWithLifecycle()
    val passed by aiVm.lastTestPassed.collectAsStateWithLifecycle()

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader(
                title = "Preview & Testing",
                subtitle = "Isolated sandbox & 7-point safety check before approving a feature for users",
                trailing = {
                    Button(
                        onClick = { aiVm.runAutomatedTests() },
                        colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                        modifier = Modifier.testTag("ai_run_tests_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Run Tests", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
        if (blueprint == null) {
            item {
                AdminCard {
                    Text("No active feature selected. Open one from My AI Creations or generate a feature in Feature Builder.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            item {
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(name.ifBlank { blueprint!!.featureName }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                        AdminStatusPill(
                            if (results.isEmpty()) "UNTESTED" else if (passed) "VERIFIED" else "NEEDS FIX",
                            if (results.isEmpty()) SgTextSecondary else if (passed) SgSuccessGreen else SgLiveRed
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    AiFeatureBlueprintPreview(blueprint = blueprint!!)
                }
            }
            if (results.isNotEmpty()) {
                items(results, key = { it.category + it.title }) { res ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SgBgSecondary,
                        border = BorderStroke(1.dp, if (!res.passed) SgLiveRed.copy(alpha = 0.5f) else if (res.isWarning) SgWarningYellow.copy(alpha = 0.4f) else SgSuccessGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (res.passed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (!res.passed) SgLiveRed else if (res.isWarning) SgWarningYellow else SgSuccessGreen
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${res.category} — ${res.title}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                Text(res.detail, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                            }
                        }
                    }
                }
            }
            if (canPublish && passed) {
                item {
                    Button(
                        onClick = { aiVm.publishCurrentFeature(AiPublishMode.IMMEDIATE) },
                        colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0B)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Approve & Publish Live", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AiPublishedFeaturesSection(
    aiVm: AiStudioViewModel,
    canDisable: Boolean,
    onOpenInBuilder: (AiFeatureDoc) -> Unit
) {
    val all by aiVm.allFeatures.collectAsStateWithLifecycle()
    val published = remember(all) {
        all.filter { it.statusEnum == AiFeatureStatus.PUBLISHED || it.statusEnum == AiFeatureStatus.DISABLED }
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader(
                title = "Published Features",
                subtitle = "Live SG Football feature flags — toggle visibility or disable immediately"
            )
        }
        if (published.isEmpty()) {
            item {
                AdminCard {
                    Text("No published AI features yet. Test and approve a feature to ship it live.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            items(published, key = { it.effectiveId }) { feature ->
                val isLive = feature.statusEnum == AiFeatureStatus.PUBLISHED && feature.configuration.enabled
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(feature.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            Text("v${feature.version} · ${feature.configuration.displayTargets.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                        }
                        AdminStatusPill(if (isLive) "LIVE" else "DISABLED", if (isLive) SgSuccessGreen else SgWarningYellow)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenInBuilder(feature) }) {
                            Text("Inspect / Edit")
                        }
                        if (canDisable) {
                            OutlinedButton(
                                onClick = {
                                    if (isLive) aiVm.setFeatureStatus(feature, AiFeatureStatus.DISABLED, false)
                                    else aiVm.setFeatureStatus(feature, AiFeatureStatus.PUBLISHED, true)
                                }
                            ) {
                                Icon(if (isLive) Icons.Default.PauseCircle else Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isLive) "Disable" else "Re-Enable")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiSettingsSection(
    aiVm: AiStudioViewModel,
    canManage: Boolean
) {
    val saved by aiVm.settings.collectAsStateWithLifecycle()
    var aiEnabled by remember(saved) { mutableStateOf(saved.aiStudioEnabled) }
    var requireTest by remember(saved) { mutableStateOf(saved.requireTestPassBeforePublish) }
    var allowThemes by remember(saved) { mutableStateOf(saved.allowSpecialMatchThemes) }
    var allowSchedule by remember(saved) { mutableStateOf(saved.allowScheduledPublishing) }
    var restrictSuper by remember(saved) { mutableStateOf(saved.restrictedToSuperAdmin) }
    var autoSnap by remember(saved) { mutableStateOf(saved.autoSnapshotOnSave) }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader(
                title = "AI Studio Settings",
                subtitle = "Governance, publishing guardrails & model status (Firebase AI Logic)"
            )
        }
        item {
            AdminCard {
                Text("Runtime Engine", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                Text("Primary: gemini-4-hydrogen (LOW thinking)\nFallback: gemini-3.5-flash-lite (MINIMAL thinking)\nSecurity: Firebase App Check enabled · Zero client-side API keys", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
            }
        }
        item {
            AdminCard {
                SettingsToggleRow("AI Studio Enabled", "Allow prompt generation inside Admin Panel", aiEnabled, canManage) { aiEnabled = it }
                SettingsToggleRow("Require Test Pass Before Publish", "Block publishing until all 7 checks pass", requireTest, canManage) { requireTest = it }
                SettingsToggleRow("Allow Special Match Themes", "Enable blue/gold overlay themes in Match Center", allowThemes, canManage) { allowThemes = it }
                SettingsToggleRow("Allow Scheduled Publishing", "Queue approved features for future release windows", allowSchedule, canManage) { allowSchedule = it }
                SettingsToggleRow("Restrict Publishing to Super Admin", "Keep platform approvals under Super Admin control", restrictSuper, canManage) { restrictSuper = it }
                SettingsToggleRow("Auto-Snapshot Version History", "Save immutable snapshots on every draft update", autoSnap, canManage) { autoSnap = it }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        aiVm.saveSettings(
                            saved.copy(
                                aiStudioEnabled = aiEnabled,
                                requireTestPassBeforePublish = requireTest,
                                allowSpecialMatchThemes = allowThemes,
                                allowScheduledPublishing = allowSchedule,
                                restrictedToSuperAdmin = restrictSuper,
                                autoSnapshotOnSave = autoSnap
                            )
                        )
                    },
                    enabled = canManage,
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save AI Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = SgTextMain)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SgTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun AiActivityLogsSection(aiVm: AiStudioViewModel) {
    val logs by aiVm.activityLogs.collectAsStateWithLifecycle()
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()) }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            AdminSectionHeader(
                title = "AI Activity Logs",
                subtitle = "Immutable audit trail of generations, refinements, tests, rollbacks & publishes"
            )
        }
        if (logs.isEmpty()) {
            item {
                AdminCard {
                    Text("No AI Studio activity logged yet.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                }
            }
        } else {
            items(logs, key = { it.id.ifBlank { it.logId + it.action } }) { log ->
                val color = when (log.result.uppercase()) {
                    "SUCCESS" -> SgSuccessGreen
                    "WARNING" -> SgWarningYellow
                    else -> SgLiveRed
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SgBgSecondary,
                    border = BorderStroke(1.dp, SgBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${log.action} · ${log.featureName.ifBlank { log.featureId }}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                            AdminStatusPill(log.result, color)
                        }
                        if (log.details.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text("By ${log.performedByName.ifBlank { "Admin" }} · ${log.timestamp?.toDate()?.let { fmt.format(it) } ?: "just now"}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                    }
                }
            }
        }
    }
}
