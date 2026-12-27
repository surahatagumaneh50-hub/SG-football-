package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TournamentDoc
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentMatchDoc
import com.example.data.model.TournamentTeamDoc
import com.example.domain.TournamentEngine
import com.example.ui.components.FixtureCalendarView
import com.example.ui.components.FixtureConflictWarningsPanel
import com.example.ui.components.KnockoutBracketViewer
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgWarningYellow

@Composable
fun AdminFixtureGeneratorSection(
    tournament: TournamentDoc?,
    teams: List<TournamentTeamDoc>,
    matches: List<TournamentMatchDoc>,
    isBusy: Boolean,
    onGenerateFixtures: () -> Unit,
    onGenerateNextSwissRound: () -> Unit,
    onOpenMatchInLiveControl: (TournamentMatchDoc) -> Unit
) {
    if (tournament == null) {
        Text("Select a tournament above to launch the Automatic Fixture Generator.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val activeTeams = remember(teams) { teams.filter { it.registrationStatus != "REMOVED" } }
    val format = TournamentFormat.fromRaw(tournament.format)
    val validationError = remember(format, activeTeams.size, tournament.groupCount) {
        TournamentEngine.validateScheduleRequest(format, activeTeams.size, tournament.groupCount.toInt())
    }
    val conflicts = remember(matches, activeTeams, tournament.doubleRoundRobin) {
        TournamentEngine.detectFixtureConflicts(matches, activeTeams, tournament.doubleRoundRobin)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("AUTOMATIC FIXTURE GENERATOR", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = SgPrimaryBlue)
            Text("${tournament.name} · ${format.title} · ${activeTeams.size} active teams · ${matches.size} fixtures", style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (validationError != null) SgWarningYellow else SgSuccessGreen.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Supported Formats", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    Text(TournamentFormat.entries.joinToString(" · ") { it.title }, style = MaterialTheme.typography.bodySmall, color = SgSecondaryBlue)
                    if (validationError != null) {
                        Text("⚠ $validationError", style = MaterialTheme.typography.bodySmall, color = SgWarningYellow)
                    } else {
                        Text(
                            if (activeTeams.size % 2 != 0) "✓ Valid request (${activeTeams.size} odd teams → automatic BYE rotation enabled)."
                            else "✓ Valid request (${activeTeams.size} teams balanced for ${format.title}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = SgSuccessGreen
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !isBusy && validationError == null,
                            onClick = onGenerateFixtures,
                            colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = Color(0xFF001423)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Generate")
                        }
                        if (format == TournamentFormat.SWISS) {
                            OutlinedButton(
                                enabled = !isBusy && activeTeams.size >= 2,
                                onClick = onGenerateNextSwissRound,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Layers, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Next Swiss Rd")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("CONFLICT DETECTION", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgWarningYellow)
            Spacer(Modifier.height(6.dp))
            FixtureConflictWarningsPanel(conflicts)
        }

        item {
            Text("BRACKET PREVIEW (TAP MATCH FOR LIVE CONTROL)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgPrimaryBlue)
            Spacer(Modifier.height(6.dp))
            KnockoutBracketViewer(matches = matches, onOpenMatch = onOpenMatchInLiveControl)
        }

        item {
            Text("FIXTURE CALENDAR", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SgSecondaryBlue)
            Spacer(Modifier.height(6.dp))
            FixtureCalendarView(matches = matches, onOpenMatch = onOpenMatchInLiveControl)
        }
    }
}
