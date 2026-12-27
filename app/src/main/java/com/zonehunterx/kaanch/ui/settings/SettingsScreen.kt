package com.zonehunterx.kaanch.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DriveEta
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.prefs.SettingSection
import com.zonehunterx.kaanch.data.prefs.SettingsSpec
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ActionTile
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import kotlinx.coroutines.launch

private data class ToolTile(val labelRes: Int, val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val toolTiles = listOf(
    ToolTile(R.string.tool_glass_lab, "glass_lab", Icons.Rounded.Palette),
    ToolTile(R.string.tool_layout_editor, "layout_editor", Icons.Rounded.Dashboard),
    ToolTile(R.string.tool_gestures, "gestures", Icons.Rounded.Gesture),
    ToolTile(R.string.tool_backup, "backup", Icons.Rounded.Backup),
    ToolTile(R.string.tool_stats, "stats", Icons.Rounded.Insights),
    ToolTile(R.string.tool_recap, "recap", Icons.Rounded.Share),
    ToolTile(R.string.tool_health, "health", Icons.Rounded.HealthAndSafety),
    ToolTile(R.string.tool_duplicates, "duplicates", Icons.Rounded.ContentCut),
    ToolTile(R.string.tool_tag_editor, "tag_editor", Icons.Rounded.Edit),
    ToolTile(R.string.tool_eq, "eq", Icons.Rounded.GraphicEq),
    ToolTile(R.string.tool_driving, "driving", Icons.Rounded.DriveEta),
    ToolTile(R.string.tool_about, "about", Icons.Rounded.Info),
    ToolTile(R.string.tool_crash_log, "crash_log", Icons.Rounded.BugReport)
)

/** All settings grouped by section, plus search and the tool shortcuts. */
@Composable
fun SettingsScreen(
    vm: MusicViewModel,
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
    scrollToSection: String? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    var confirmResetAll by remember { mutableStateOf(false) }

    val sections = SettingSection.entries
    val needle = query.trim().lowercase()
    val matches = remember(needle) {
        if (needle.isBlank()) emptyList()
        else SettingsSpec.defs.filter { !it.hidden }.filter {
            runCatching { context.getString(it.labelRes).lowercase().contains(needle) }.getOrDefault(false)
        }
    }
    val targetOrdinal = remember(scrollToSection) {
        scrollToSection?.let { name -> sections.indexOfFirst { it.name.equals(name, true) } } ?: -1
    }
    LaunchedEffect(targetOrdinal) {
        if (targetOrdinal >= 0 && query.isBlank()) {
            // Items: 0 = search box, 1 = rows/tiles header block, 2.. = sections.
            runCatching { listState.animateScrollToItem(2 + targetOrdinal) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.settings_title), onBack = onBack)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    },
                    placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                )
            }
            if (needle.isNotBlank()) {
                if (matches.isEmpty()) {
                    item(key = "no_results") {
                        Text(
                            text = stringResource(R.string.settings_no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(matches, key = { it.key }) { def ->
                        SettingRow(
                            def = def,
                            value = settings.str(def.key),
                            onChange = { vm.setSetting(def.key, it) }
                        )
                    }
                }
            } else {
                item(key = "tools") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.settings_tools),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                        toolTiles.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { tile ->
                                    ActionTile(
                                        label = stringResource(tile.labelRes),
                                        onClick = { onOpenRoute(tile.route) },
                                        icon = tile.icon,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                items(sections, key = { it.name }) { section ->
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(section.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f).padding(top = 10.dp)
                            )
                            OutlinedButton(onClick = {
                                scope.launch {
                                    runCatching { vm.container.settingsStore.resetSection(section) }
                                        .onSuccess { vm.notify(R.string.msg_settings_reset) }
                                        .onFailure { vm.notify(R.string.msg_action_failed) }
                                }
                            }) {
                                Text(stringResource(R.string.set_reset_section))
                            }
                        }
                        SettingsSpec.sectionDefs(section).forEach { def ->
                            SettingRow(
                                def = def,
                                value = settings.str(def.key),
                                onChange = { vm.setSetting(def.key, it) }
                            )
                        }
                    }
                }
                item(key = "reset_all") {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Button(onClick = { confirmResetAll = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.set_reset_all))
                        }
                        Text(
                            text = stringResource(R.string.settings_reset_all_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
    if (confirmResetAll) {
        ConfirmDialog(
            title = stringResource(R.string.set_reset_all),
            message = stringResource(R.string.settings_reset_all_confirm),
            confirmLabel = stringResource(R.string.action_reset),
            onConfirm = {
                confirmResetAll = false
                scope.launch {
                    runCatching { vm.container.settingsStore.resetAll() }
                        .onSuccess { vm.notify(R.string.msg_settings_reset) }
                        .onFailure { vm.notify(R.string.msg_action_failed) }
                }
            },
            onDismiss = { confirmResetAll = false }
        )
    }
    if (false) Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(0.dp))
}
