package com.zonehunterx.kaanch.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.prefs.GlassPreset
import com.zonehunterx.kaanch.data.prefs.SettingsSpec
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.shareTextFile
import com.zonehunterx.kaanch.ui.component.TextInputDialog
import com.zonehunterx.kaanch.ui.glass.GlassSurface
import com.zonehunterx.kaanch.ui.glass.rememberGlassTier
import com.zonehunterx.kaanch.ui.theme.rememberBackdropBrush
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Live preview and tuning for glass blur, refraction, tint, highlight and presets. */
@Composable
fun GlassLabScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val presets by vm.presets.collectAsStateWithLifecycle()
    val store = vm.container.glassPresetStore
    val tier = rememberGlassTier()
    var showSave by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(AppDispatchers.io) {
                    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                }
                val parsed = text?.let { store.parse(it) }
                if (parsed != null && parsed.isSuccess) {
                    runCatching { store.replaceAll(parsed.getOrDefault(emptyList())) }
                        .onSuccess { vm.notify(R.string.msg_presets_imported) }
                        .onFailure { vm.notify(R.string.msg_action_failed) }
                } else {
                    vm.notify(R.string.msg_presets_import_failed)
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.glass_lab_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            val accent = MaterialTheme.colorScheme.primary
            val brush = rememberBackdropBrush(accent, isSystemInDarkTheme(), false)
            val corner = settings.float("theme.corner").coerceIn(0f, 32f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(corner.dp))
                    .background(brush)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(corner.dp),
                    modifier = Modifier.fillMaxWidth().height(104.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.glass_lab_preview), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.glass_lab_tier, tier.name),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { showSave = true }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.glass_lab_save_preset))
                }
                val glassLabTitle = stringResource(R.string.glass_lab_title)
                OutlinedButton(
                    onClick = { vm.shareTextFile("glass-presets.musicglass", "application/json", store.exportText(), glassLabTitle) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_export))
                }
                OutlinedButton(onClick = { runCatching { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) } }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_import))
                }
            }

            SettingsCaption(stringResource(R.string.glass_lab_tuning))
            val keys = listOf("glass.tier", "glass.blur", "glass.refraction", "glass.tintAlpha", "glass.highlight", "theme.corner")
            keys.forEach { key ->
                SettingsSpec.def(key)?.let { def ->
                    SettingRow(def = def, value = settings.str(def.key), onChange = { vm.setSetting(def.key, it) })
                }
            }

            SettingsCaption(stringResource(R.string.glass_lab_presets))
            if (presets.isEmpty()) {
                Text(
                    text = stringResource(R.string.glass_lab_no_presets),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            presets.forEach { preset ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        vm.setSetting("glass.blur", formatStoreFloat(preset.blur))
                        vm.setSetting("glass.refraction", formatStoreFloat(preset.refraction))
                        vm.setSetting("glass.tintAlpha", formatStoreFloat(preset.tintAlpha))
                        vm.setSetting("glass.highlight", preset.highlight.toString())
                        vm.setSetting("theme.corner", formatStoreFloat(preset.corner))
                        vm.notify(R.string.msg_preset_applied)
                    }) { Text(stringResource(R.string.action_apply)) }
                    TextButton(onClick = {
                        scope.launch {
                            runCatching { store.delete(preset.name) }
                                .onSuccess { vm.notify(R.string.msg_preset_deleted) }
                                .onFailure { vm.notify(R.string.msg_action_failed) }
                        }
                    }) { Text(stringResource(R.string.action_delete)) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showSave) {
        val current = GlassPreset(
            name = "",
            blur = settings.float("glass.blur"),
            refraction = settings.float("glass.refraction"),
            tintAlpha = settings.float("glass.tintAlpha"),
            highlight = settings.bool("glass.highlight"),
            corner = settings.float("theme.corner")
        )
        TextInputDialog(
            title = stringResource(R.string.glass_lab_save_preset),
            label = stringResource(R.string.preset_name),
            confirmLabel = stringResource(R.string.action_save),
            onConfirm = { name ->
                showSave = false
                scope.launch {
                    runCatching { store.save(current.copy(name = name.trim())) }
                        .onSuccess { vm.notify(R.string.msg_preset_saved) }
                        .onFailure { vm.notify(R.string.msg_action_failed) }
                }
            },
            onDismiss = { showSave = false }
        )
    }
}
