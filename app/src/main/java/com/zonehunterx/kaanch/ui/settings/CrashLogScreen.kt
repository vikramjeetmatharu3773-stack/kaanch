package com.zonehunterx.kaanch.ui.settings

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shows files/crash.txt so problems can be reported without any automatic upload. */
@Composable
fun CrashLogScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }
    val log by produceState(initialValue = null as String?, tick) {
        value = withContext(AppDispatchers.io) { CrashLog.read() }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.crash_log_title), onBack = onBack)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            OutlinedButton(onClick = { tick++ }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.action_refresh))
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val intent = withContext(AppDispatchers.io) { CrashLog.shareIntent(context) }
                        if (intent == null) {
                            vm.notify(R.string.crash_log_empty)
                        } else {
                            runCatching {
                                val chooser = Intent.createChooser(intent, context.getString(R.string.crash_log_share))
                                if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(chooser)
                            }.onFailure { vm.notify(R.string.msg_share_unavailable) }
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.crash_log_share)) }
            OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.action_clear))
            }
        }
        Text(
            text = stringResource(R.string.crash_log_privacy),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(6.dp))
        val text = log
        if (text == null) {
            Text(
                text = stringResource(R.string.crash_log_loading),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        } else if (text.isBlank()) {
            Text(
                text = stringResource(R.string.crash_log_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.crash_log_clear_title),
            message = stringResource(R.string.crash_log_clear_message),
            confirmLabel = stringResource(R.string.action_clear),
            onConfirm = {
                confirmClear = false
                scope.launch {
                    withContext(AppDispatchers.io) { runCatching { CrashLog.clear() } }
                    tick++
                    vm.notify(R.string.msg_crash_log_cleared)
                }
            },
            onDismiss = { confirmClear = false }
        )
    }
}
