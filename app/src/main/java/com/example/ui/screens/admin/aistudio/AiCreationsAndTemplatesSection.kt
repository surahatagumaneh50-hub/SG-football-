package com.example.ui.screens.admin.aistudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiFeatureDoc
import com.example.data.model.AiFeatureStatus
import com.example.data.model.AiFeatureTemplate
import com.example.data.model.AiStarterTemplates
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
import com.example.viewmodel.AiStudioViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCreationsSection(
    aiVm: AiStudioViewModel,
    canEdit: Boolean,
    canPublish: Boolean,
    canDisable: Boolean,
    canDelete: Boolean,
    onOpenInBuilder: (AiFeatureDoc) -> Unit,
    onOpenPreviewTest: (AiFeatureDoc) -> Unit
) {
    val features by aiVm.allFeatures.collectAsStateWithLifecycle()
    val versionHistory by aiVm.versionHistory.collectAsStateWithLifecycle()
    var statusFilter by remember { mutableStateOf<AiFeatureStatus?>(null) }
    var historyTarget by remember { mutableStateOf<AiFeatureDoc?>(null) }
    var deleteTarget by remember { mutableStateOf<AiFeatureDoc?>(null) }
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    val filtered = remember(features, statusFilter) {
        features.filter { statusFilter == null || it.statusEnum == statusFilter }
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminSectionHeader(
                title = "My AI Creations",
                subtitle = "${features.size} saved features with full version history & instant rollback"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All (${features.size})", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                items(AiFeatureStatus.entries) { st ->
                    val count = features.count { it.statusEnum == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text("${st.label} ($count)", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                AdminCard {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SgPrimaryBlue, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No AI Features Yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                        Text("Use Feature Builder or pick a Feature Template to generate your first SG Football feature.", style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                }
            }
        } else {
            items(filtered, key = { it.effectiveId }) { feature ->
                AdminCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(feature.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${feature.typeEnum.label} · v${feature.version} · By ${feature.createdByName.ifBlank { "Admin" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SgSecondaryBlue
                            )
                        }
                        AdminStatusPill(feature.statusEnum.label, parseHexColor(feature.statusEnum.badgeHex))
                    }
                    if (feature.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(feature.description, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Targets: ${feature.configuration.displayTargets.joinToString(", ").ifBlank { "Home" }} · Updated ${feature.updatedAt?.toDate()?.let { fmt.format(it) } ?: "just now"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SgTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    feature.parsedBlueprint()?.let { bp ->
                        AiFeatureBlueprintPreview(blueprint = bp, compact = true)
                        Spacer(Modifier.height(8.dp))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onOpenInBuilder(feature) }, modifier = Modifier.testTag("ai_open_${feature.effectiveId}")) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit with AI")
                        }
                        OutlinedButton(onClick = { onOpenPreviewTest(feature) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Preview / Test")
                        }
                        OutlinedButton(onClick = {
                            aiVm.openExistingFeature(feature)
                            historyTarget = feature
                        }) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Versions")
                        }
                        if (canEdit) {
                            OutlinedButton(onClick = { aiVm.duplicateFeature(feature) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Duplicate")
                            }
                        }
                        if (canPublish && feature.statusEnum != AiFeatureStatus.PUBLISHED) {
                            Button(
                                onClick = { aiVm.setFeatureStatus(feature, AiFeatureStatus.PUBLISHED, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = SgSuccessGreen, contentColor = Color(0xFF001A0B))
                            ) {
                                Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Publish")
                            }
                        }
                        if (canDisable && feature.statusEnum == AiFeatureStatus.PUBLISHED) {
                            OutlinedButton(onClick = { aiVm.setFeatureStatus(feature, AiFeatureStatus.DISABLED, false) }) {
                                Icon(Icons.Default.PauseCircle, contentDescription = null, tint = SgWarningYellow, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Disable", color = SgWarningYellow)
                            }
                        }
                        if (canDelete && feature.statusEnum != AiFeatureStatus.ARCHIVED) {
                            OutlinedButton(onClick = { aiVm.setFeatureStatus(feature, AiFeatureStatus.ARCHIVED, false) }) {
                                Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Archive")
                            }
                        }
                        if (canDelete) {
                            TextButton(onClick = { deleteTarget = feature }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = SgLiveRed, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = SgLiveRed)
                            }
                        }
                    }
                }
            }
        }
    }

    historyTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { historyTarget = null },
            containerColor = SgCard,
            title = { Text("Version History · ${target.name}", color = SgTextMain) },
            text = {
                LazyColumn(Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (versionHistory.isEmpty()) {
                        item { Text("No saved version snapshots yet.", color = SgTextSecondary) }
                    } else {
                        items(versionHistory, key = { it.effectiveId }) { ver ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SgBgSecondary,
                                border = BorderStroke(1.dp, SgBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Version v${ver.versionNumber}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                                        Text(ver.changeDescription.ifBlank { "Snapshot" }, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary, maxLines = 2)
                                        Text("By ${ver.createdByName.ifBlank { "Admin" }}", style = MaterialTheme.typography.labelSmall, color = SgSecondaryBlue)
                                    }
                                    if (canEdit) {
                                        OutlinedButton(onClick = {
                                            aiVm.rollbackToVersion(target, ver)
                                            historyTarget = null
                                        }) {
                                            Text("Rollback")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { historyTarget = null }) { Text("Close") } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = SgCard,
            title = { Text("Delete AI Feature?", color = SgTextMain) },
            text = { Text("Permanently remove \"${target.name}\"? You can also archive it instead to keep records.", color = SgTextSecondary) },
            confirmButton = {
                Button(
                    onClick = { aiVm.deleteFeature(target); deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = SgLiveRed, contentColor = Color.White)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AiTemplatesSection(
    onUseTemplate: (AiFeatureTemplate) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            AdminSectionHeader(
                title = "Feature Templates",
                subtitle = "Start from proven SG Football blueprints — customize them with Gemini in seconds"
            )
        }
        items(AiStarterTemplates.all, key = { it.id }) { tpl ->
            AdminCard(borderColor = parseHexColor(tpl.accentHex).copy(alpha = 0.45f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tpl.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgTextMain)
                        Text(tpl.tagline, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
                    }
                    AdminStatusPill(tpl.category.shortTag, parseHexColor(tpl.accentHex))
                }
                Spacer(Modifier.height(8.dp))
                AiFeatureBlueprintPreview(blueprint = tpl.previewBlueprint, compact = true)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onUseTemplate(tpl) },
                    colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("use_template_${tpl.id}")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Template in AI Builder", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
