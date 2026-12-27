package com.zonehunterx.kaanch.ui.onboarding

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.Permissions
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.addFolder
import com.zonehunterx.kaanch.ui.scanNow
import com.zonehunterx.kaanch.ui.glass.GlassSurface
import com.zonehunterx.kaanch.ui.theme.MusicColors
import com.zonehunterx.kaanch.ui.theme.musicTypography

/** First run: privacy promise and audio access, library source, then a live theme preview. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(vm: MusicViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) }
    var hasAudio by remember { mutableStateOf(Permissions.hasAudio(context)) }
    var denied by remember { mutableStateOf(false) }
    var folderHint by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Permissions.audioPermission()] ?: Permissions.hasAudio(context)
        hasAudio = granted || Permissions.hasAudio(context)
        if (hasAudio) {
            denied = false
            vm.scanNow()
            step = 1
        } else {
            denied = true
        }
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            vm.setSetting("scan.mode", "folders")
            vm.addFolder(uri.toString(), include = true)
            vm.scanNow()
            step = 2
        } else {
            folderHint = true
        }
    }
    fun requestAudio() {
        val perms = buildList {
            add(Permissions.audioPermission())
            if (Permissions.needsNotificationPermission()) add(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), contentAlignment = Alignment.Center) {
        GlassSurface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = musicTypography(settings.float("theme.textScale")).headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.onb_step, step + 1), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                when (step) {
                    0 -> StepAccess(
                        hasAudio = hasAudio,
                        denied = denied,
                        onAllow = { requestAudio() },
                        onChooseFolder = {
                            vm.setSetting("scan.mode", "folders")
                            folderLauncher.launch(null)
                        },
                        onContinue = { step = 1 }
                    )
                    1 -> StepSource(
                        folderHint = folderHint,
                        onAll = {
                            vm.setSetting("scan.mode", "all")
                            vm.scanNow()
                            step = 2
                        },
                        onFolders = {
                            vm.setSetting("scan.mode", "folders")
                            folderLauncher.launch(null)
                        },
                        onBack = { step = 0 }
                    )
                    else -> StepTheme(
                        current = settings.str("theme.mode"),
                        colorSource = settings.str("theme.colorSource"),
                        accent = settings.str("theme.accent"),
                        onMode = { vm.setSetting("theme.mode", it) },
                        onUseArtwork = { vm.setSetting("theme.colorSource", "artwork") },
                        onAccent = { hex ->
                            vm.setSetting("theme.colorSource", "custom")
                            vm.setSetting("theme.accent", hex)
                        },
                        onBack = { step = 1 },
                        onFinish = {
                            vm.setSetting("ui.onboardingDone", "true")
                            if (settings.str("scan.onLaunch") == "true") vm.scanNow()
                            vm.clearSelection()
                            onDone()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StepAccess(hasAudio: Boolean, denied: Boolean, onAllow: () -> Unit, onChooseFolder: () -> Unit, onContinue: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.onb_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.onb_private_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (denied) {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.onb_denied_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            Text(stringResource(R.string.onb_denied_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = if (hasAudio) onContinue else onAllow, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (hasAudio) R.string.onb_continue else R.string.onb_allow_audio))
        }
        if (!hasAudio) {
            OutlinedButton(onClick = onChooseFolder, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.onb_choose_folder_instead))
            }
        }
    }
}

@Composable
private fun StepSource(folderHint: Boolean, onAll: () -> Unit, onFolders: () -> Unit, onBack: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.onb_how_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(stringResource(R.string.onb_how_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        SourceCard(Icons.Rounded.LibraryMusic, stringResource(R.string.onb_all_music), stringResource(R.string.onb_all_music_desc), onAll)
        Spacer(Modifier.height(10.dp))
        SourceCard(Icons.Rounded.Folder, stringResource(R.string.onb_choose_folders), stringResource(R.string.onb_choose_folders_desc), onFolders)
        if (folderHint) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.onb_folder_pick_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
    }
}

@Composable
private fun SourceCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepTheme(
    current: String,
    colorSource: String,
    accent: String,
    onMode: (String) -> Unit,
    onUseArtwork: () -> Unit,
    onAccent: (String) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    val modes = listOf("system" to R.string.onb_theme_system, "light" to R.string.onb_theme_light, "dark" to R.string.onb_theme_dark, "amoled" to R.string.onb_theme_amoled)
    val swatches = listOf("#F5A524" to R.string.color_marigold, "#F06292" to R.string.color_rani, "#4DD0BD" to R.string.color_teal, "#8E7CFF" to R.string.color_indigo)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.onb_theme_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(stringResource(R.string.onb_theme_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        GlassSurface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.onb_preview_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {}) { Text(stringResource(R.string.onb_preview_play)) }
                    OutlinedButton(onClick = {}) { Text(stringResource(R.string.onb_preview_queue)) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modes.forEach { (mode, label) ->
                FilterChip(selected = current == mode, onClick = { onMode(mode) }, label = { Text(stringResource(label)) })
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(selected = colorSource == "artwork", onClick = onUseArtwork, label = { Text(stringResource(R.string.onb_use_artwork)) })
            FilterChip(selected = colorSource == "preset", onClick = { onMode(current); onUseArtwork(); onAccent("#F5A524") }, label = { Text(stringResource(R.string.onb_use_preset)) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            swatches.forEach { (hex, name) ->
                val selected = colorSource == "custom" && accent.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onAccent(hex) }
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 34.dp else 28.dp)
                            .clip(CircleShape)
                            .background(com.zonehunterx.kaanch.ui.theme.parseHexColor(hex) ?: Color.Gray)
                    )
                }
                Text(stringResource(name), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.onb_finish)) }
        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
    }
}
