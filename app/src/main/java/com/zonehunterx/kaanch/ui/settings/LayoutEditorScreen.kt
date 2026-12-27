package com.zonehunterx.kaanch.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.prefs.SettingSection
import com.zonehunterx.kaanch.data.prefs.SettingsSpec
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ReorderableColumn
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import kotlinx.coroutines.launch

private val homeSectionChoices = listOf("chips", "carousel", "playlists", "recent")
private val navTabChoices = listOf("home", "songs", "folders", "library")

@Composable
private fun OrderEditor(
    key: String,
    title: String,
    all: List<String>,
    ordered: List<String>,
    onChange: (String) -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        val shown = remember(key, ordered) { ordered.filter { it in all }.distinct() }
        val hidden = all.filter { it !in shown }
        ReorderableColumn(
            items = shown,
            key = { it },
            onMove = { from, to ->
                if (from in shown.indices && to in shown.indices) {
                    val next = shown.toMutableList()
                    val moved = next.removeAt(from)
                    next.add(to, moved)
                    onChange(next.joinToString(","))
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { item, _, handle, dragging ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = stringResource(R.string.layout_drag_handle),
                    modifier = handle.size(32.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = settingOptionLabel(context, key, item),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(start = 6.dp)
                )
                IconButton(onClick = { onChange(shown.filter { it != item }.joinToString(",")) }) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = stringResource(R.string.layout_hide))
                }
            }
        }
        hidden.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp).padding(6.dp)
                )
                Text(
                    text = settingOptionLabel(context, key, item),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(start = 6.dp)
                )
                IconButton(onClick = {
                    val next = shown.ifEmpty { emptyList() } + item
                    onChange(next.joinToString(","))
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.layout_show))
                }
            }
        }
    }
}

/** Reorder and hide home sections and dock tabs, pick player buttons and list layout. */
@Composable
fun LayoutEditorScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.layout_editor_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            OrderEditor(
                key = "home.sections",
                title = stringResource(R.string.set_home_sections),
                all = homeSectionChoices,
                ordered = settings.list("home.sections"),
                onChange = { vm.setSetting("home.sections", it) }
            )

            Spacer(Modifier.height(4.dp))

            OrderEditor(
                key = "nav.tabs",
                title = stringResource(R.string.set_nav_tabs),
                all = navTabChoices,
                ordered = settings.list("nav.tabs"),
                onChange = { vm.setSetting("nav.tabs", it) }
            )
            SettingsCaption(stringResource(R.string.layout_player_section))
            listOf("nav.startTab", "player.style", "player.buttons", "home.greeting").forEach { key ->
                SettingsSpec.def(key)?.let { def ->
                    SettingRow(def = def, value = settings.str(def.key), onChange = { vm.setSetting(def.key, it) })
                }
            }
            SettingsCaption(stringResource(R.string.layout_list_section))
            listOf("list.showArt", "list.showDuration", "list.showFileInfo", "list.gridColumns").forEach { key ->
                SettingsSpec.def(key)?.let { def ->
                    SettingRow(def = def, value = settings.str(def.key), onChange = { vm.setSetting(def.key, it) })
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        runCatching { vm.container.settingsStore.resetSection(SettingSection.LAYOUT) }
                            .onSuccess { vm.notify(R.string.msg_settings_reset) }
                            .onFailure { vm.notify(R.string.msg_action_failed) }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.action_reset)) }
            Spacer(Modifier.height(16.dp))
        }
    }
}
