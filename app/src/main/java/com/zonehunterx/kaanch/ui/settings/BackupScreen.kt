package com.zonehunterx.kaanch.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.repo.BackupOutcome
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import kotlinx.coroutines.launch

/** Exports and restores the whole local library state as one JSON file; nothing leaves the phone unless shared. */
@Composable
fun BackupScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = vm.container.backupManager
    var busy by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<BackupOutcome?>(null) }
    var confirmClearStats by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val ok = runCatching { manager.exportTo(uri) }.getOrDefault(false)
            busy = false
            vm.notify(if (ok) R.string.msg_backup_exported else R.string.msg_backup_export_failed)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val result = runCatching { manager.importFrom(uri) }.getOrNull()
                ?: BackupOutcome(false, "read_failed")
            busy = false
            outcome = result
            vm.notify(if (result.success) R.string.msg_backup_restored else R.string.msg_backup_restore_failed)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.backup_title), onBack = onBack)
        if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(R.string.backup_includes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Button(
                onClick = { runCatching { exportLauncher.launch("music-backup.musicbackup") } },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.backup_export)) }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { runCatching { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) } },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.backup_import)) }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val intent = runCatching { manager.shareIntent() }.getOrNull()
                        if (intent == null) {
                            vm.notify(R.string.msg_share_unavailable)
                        } else {
                            runCatching {
                                val chooser = Intent.createChooser(intent, context.getString(R.string.backup_share))
                                if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(chooser)
                            }.onFailure { vm.notify(R.string.msg_share_unavailable) }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.backup_share)) }

            outcome?.let { result ->
                Spacer(Modifier.height(14.dp))
                SettingsCaption(stringResource(R.string.backup_result_title))
                Text(
                    text = outcomeText(result),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(24.dp))
            SettingsCaption(stringResource(R.string.backup_danger_zone))
            OutlinedButton(
                onClick = { confirmClearStats = true },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.backup_clear_stats)) }
            Text(
                text = stringResource(R.string.backup_clear_stats_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmClearStats) {
        ConfirmDialog(
            title = stringResource(R.string.backup_clear_stats),
            message = stringResource(R.string.backup_clear_stats_confirm),
            confirmLabel = stringResource(R.string.action_clear),
            onConfirm = {
                confirmClearStats = false
                scope.launch {
                    runCatching { vm.statsRepo.clear() }
                        .onSuccess { vm.notify(R.string.msg_stats_cleared) }
                        .onFailure { vm.notify(R.string.msg_action_failed) }
                }
            },
            onDismiss = { confirmClearStats = false }
        )
    }
}

@Composable
private fun outcomeText(result: BackupOutcome): String = when (result.message) {
    "restored" -> stringResource(R.string.backup_restore_success, result.playlists, result.userData, result.events)
    "invalid_file" -> stringResource(R.string.backup_error_invalid)
    "restore_failed" -> stringResource(R.string.backup_error_restore)
    else -> stringResource(R.string.backup_error_read)
}
