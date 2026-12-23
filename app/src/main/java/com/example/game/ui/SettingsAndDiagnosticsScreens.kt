package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.DiagnosticsState
import com.example.game.Strings
import com.example.game.data.SettingsData
import com.example.ui.theme.BeamWhite
import com.example.ui.theme.DangerRose
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBgDeep
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.PanelSurfaceElevated
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsDialog(
    settings: SettingsData,
    onUpdateSettings: ((SettingsData) -> SettingsData) -> Unit,
    onResetProgress: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showConfirmReset by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelSurface,
        titleContentColor = BeamWhite,
        title = {
            Text(Strings.SETTINGS_TITLE, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsToggleRow(
                    title = Strings.SETTING_SOUND,
                    subtitle = Strings.SETTING_SOUND_DESC,
                    checked = settings.soundEnabled,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(soundEnabled = checked) } },
                    tag = "setting_sound_toggle",
                )
                SettingsToggleRow(
                    title = Strings.SETTING_VIBRATION,
                    subtitle = Strings.SETTING_VIBRATION_DESC,
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(vibrationEnabled = checked) } },
                    tag = "setting_vibration_toggle",
                )
                SettingsToggleRow(
                    title = Strings.SETTING_REDUCED_MOTION,
                    subtitle = Strings.SETTING_REDUCED_MOTION_DESC,
                    checked = settings.reducedMotion,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(reducedMotion = checked) } },
                    tag = "setting_reduced_motion_toggle",
                )

                HorizontalDivider(color = PanelBorder, modifier = Modifier.padding(vertical = 4.dp))

                OutlinedButton(
                    onClick = onOpenDiagnostics,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_diagnostics_button"),
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(Strings.DIAGNOSTICS_BUTTON, color = TextPrimary)
                }

                OutlinedButton(
                    onClick = { showConfirmReset = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_progress_button"),
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = DangerRose, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(Strings.SETTING_RESET, color = DangerRose)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = NightBg),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("settings_close_button"),
            ) {
                Text(Strings.ACTION_CLOSE, fontWeight = FontWeight.Bold)
            }
        },
    )

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            containerColor = PanelSurfaceElevated,
            title = { Text(Strings.RESET_CONFIRM_TITLE, color = BeamWhite) },
            text = { Text(Strings.RESET_CONFIRM_BODY, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmReset = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRose, contentColor = NightBg),
                    modifier = Modifier.testTag("confirm_reset_yes"),
                ) {
                    Text(Strings.CONFIRM_YES, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmReset = false },
                    modifier = Modifier.testTag("confirm_reset_cancel"),
                ) {
                    Text(Strings.CONFIRM_CANCEL, color = TextPrimary)
                }
            },
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NightBg,
                checkedTrackColor = GoldAccent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = NightBg,
            ),
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
fun DiagnosticsScreen(
    state: DiagnosticsState,
    onRerun: () -> Unit,
    onBack: () -> Unit,
) {
    val totalChecks = state.ruleResults.size + state.levelResults.size
    val passedChecks = state.ruleResults.count { it.passed } + state.levelResults.count { it.passed }
    val failedChecks = totalChecks - passedChecks

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(PanelSurface)
                    .border(1.dp, PanelBorder, CircleShape)
                    .testTag("diagnostics_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = Strings.CD_BACK, tint = TextPrimary)
            }
            Text(Strings.DIAGNOSTICS_TITLE, style = MaterialTheme.typography.titleLarge, color = BeamWhite)
            IconButton(
                onClick = onRerun,
                enabled = !state.isRunning,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(PanelSurface)
                    .border(1.dp, PanelBorder, CircleShape)
                    .testTag("diagnostics_rerun_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = Strings.DIAGNOSTICS_RERUN, tint = GoldAccent)
            }
        }

        if (state.isRunning) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = GoldAccent)
                    Spacer(Modifier.height(14.dp))
                    Text(Strings.DIAGNOSTICS_RUNNING, color = TextSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    val ok = failedChecks == 0 && totalChecks > 0
                    Surface(
                        color = if (ok) SuccessMint.copy(alpha = 0.14f) else DangerRose.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (ok) SuccessMint else DangerRose, RoundedCornerShape(16.dp)),
                    ) {
                        Text(
                            text = if (ok) Strings.DIAGNOSTICS_SUMMARY_PASS.format(passedChecks, totalChecks)
                            else Strings.DIAGNOSTICS_SUMMARY_FAIL.format(failedChecks, totalChecks),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (ok) SuccessMint else DangerRose,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(Strings.DIAGNOSTICS_RULE_TESTS, style = MaterialTheme.typography.titleLarge, color = BeamWhite)
                }

                items(state.ruleResults) { res ->
                    DiagnosticRow(title = res.name, detail = res.detail, passed = res.passed)
                }

                item {
                    Spacer(Modifier.height(12.dp))
                    Text(Strings.DIAGNOSTICS_LEVEL_TESTS, style = MaterialTheme.typography.titleLarge, color = BeamWhite)
                }

                items(state.levelResults) { lr ->
                    val detail = if (lr.passed) {
                        "أدنى نقرات: ${lr.minTaps} · الحلول: ${lr.solutionCount}"
                    } else {
                        lr.issues.joinToString(" | ")
                    }
                    DiagnosticRow(
                        title = "${Strings.worldName(lr.world)} · ${lr.index} (${lr.levelId})",
                        detail = detail,
                        passed = lr.passed,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(title: String, detail: String, passed: Boolean) {
    Surface(
        color = PanelSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (passed) PanelBorder else DangerRose.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (passed) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                contentDescription = if (passed) Strings.DIAGNOSTICS_PASS else Strings.DIAGNOSTICS_FAIL,
                tint = if (passed) SuccessMint else DangerRose,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                if (detail.isNotBlank()) {
                    Text(detail, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
    }
}
