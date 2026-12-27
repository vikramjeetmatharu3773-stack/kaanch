package com.zonehunterx.kaanch.ui.player

import android.media.audiofx.Equalizer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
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
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.playback.AudioProfile
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.settings.ChoiceSettingRow
import com.zonehunterx.kaanch.ui.settings.LabeledSlider
import com.zonehunterx.kaanch.ui.settings.SettingsCaption
import com.zonehunterx.kaanch.ui.settings.ToggleRow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val presets = listOf("device", "flat", "rock", "pop", "jazz", "classical", "bass", "treble", "vocal")

private fun presetLabel(preset: String): Int = when (preset) {
    "device" -> R.string.eq_preset_device
    "flat" -> R.string.eq_preset_flat
    "rock" -> R.string.eq_preset_rock
    "pop" -> R.string.eq_preset_pop
    "jazz" -> R.string.eq_preset_jazz
    "classical" -> R.string.eq_preset_classical
    "bass" -> R.string.eq_preset_bass
    "treble" -> R.string.eq_preset_treble
    else -> R.string.eq_preset_vocal
}

private fun routeLabel(route: String): Int = when (route) {
    "wired" -> R.string.route_wired
    "bluetooth" -> R.string.route_bluetooth
    "usb" -> R.string.route_usb
    else -> R.string.route_speaker
}

/** Equalizer, effects, speed/pitch, ReplayGain and per-output profiles. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val effects = vm.container.outputProfiles
    val effectAvailable = remember { runCatching { Equalizer(0, 0).also { it.release() } }.isSuccess }
    var tick by remember { mutableIntStateOf(0) }
    val profiles by produceState<Map<String, AudioProfile>>(initialValue = emptyMap(), settings, tick) {
        value = withContext(AppDispatchers.io) {
            runCatching { effects.loadAll() }.getOrDefault(emptyMap())
        }
    }
    val currentRoute = remember(tick) { effects.currentRoute() }
    val routes = remember { effects.routes }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.eq_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            SettingsCaption(stringResource(R.string.set_section_audio))
            if (!effectAvailable) {
                Text(
                    stringResource(R.string.eq_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                ToggleRow(
                    label = stringResource(R.string.set_audio_eq_enabled),
                    checked = settings.bool("audio.eqEnabled"),
                    onChange = { vm.setSetting("audio.eqEnabled", it.toString()) }
                )
                Text(stringResource(R.string.eq_preset_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = settings.str("audio.eqPreset") == preset && settings.str("audio.eqBands").isBlank(),
                            onClick = {
                                vm.setSetting("audio.eqPreset", preset)
                                vm.setSetting("audio.eqBands", "")
                            },
                            label = { Text(stringResource(presetLabel(preset))) }
                        )
                    }
                }
                LabeledSlider(
                    label = stringResource(R.string.set_audio_bass),
                    value = settings.float("audio.bass"),
                    range = 0f..1000f,
                    step = 10f,
                    onCommit = { vm.setSetting("audio.bass", it.toInt().toString()) }
                )
                LabeledSlider(
                    label = stringResource(R.string.set_audio_virtualizer),
                    value = settings.float("audio.virtualizer"),
                    range = 0f..1000f,
                    step = 10f,
                    onCommit = { vm.setSetting("audio.virtualizer", it.toInt().toString()) }
                )
                Text(
                    stringResource(R.string.eq_virtualizer_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LabeledSlider(
                    label = stringResource(R.string.set_audio_loudness),
                    value = settings.float("audio.loudness"),
                    range = 0f..1000f,
                    step = 10f,
                    onCommit = { vm.setSetting("audio.loudness", it.toInt().toString()) }
                )
            }

            SettingsCaption(stringResource(R.string.eq_section_playback))
            LabeledSlider(
                label = stringResource(R.string.set_audio_speed),
                value = settings.float("audio.speed"),
                range = 0.25f..3f,
                step = 0.05f,
                onCommit = { vm.setSetting("audio.speed", it.toString()) },
                valueText = "${com.zonehunterx.kaanch.ui.settings.formatSliderNumber(settings.float("audio.speed"))}x"
            )
            LabeledSlider(
                label = stringResource(R.string.set_audio_pitch),
                value = settings.float("audio.pitch"),
                range = 0.5f..2f,
                step = 0.05f,
                onCommit = { vm.setSetting("audio.pitch", it.toString()) }
            )
            ToggleRow(
                label = stringResource(R.string.set_audio_skip_silence),
                checked = settings.bool("audio.skipSilence"),
                onChange = { vm.setSetting("audio.skipSilence", it.toString()) }
            )
            ToggleRow(
                label = stringResource(R.string.set_audio_mono),
                checked = settings.bool("audio.mono"),
                onChange = { vm.setSetting("audio.mono", it.toString()) }
            )
            LabeledSlider(
                label = stringResource(R.string.set_audio_balance),
                value = settings.float("audio.balance"),
                range = -1f..1f,
                step = 0.05f,
                onCommit = { vm.setSetting("audio.balance", it.toString()) }
            )

            SettingsCaption(stringResource(R.string.eq_section_replaygain))
            ChoiceSettingRow(
                label = stringResource(R.string.set_audio_replay_gain),
                key = "audio.replayGain",
                choices = listOf("off", "track", "album"),
                selected = settings.str("audio.replayGain"),
                onChange = { vm.setSetting("audio.replayGain", it) }
            )
            LabeledSlider(
                label = stringResource(R.string.set_audio_preamp_db),
                value = settings.float("audio.preampDb"),
                range = -12f..12f,
                step = 0.5f,
                onCommit = { vm.setSetting("audio.preampDb", it.toString()) },
                valueText = "${com.zonehunterx.kaanch.ui.settings.formatSliderNumber(settings.float("audio.preampDb"))} dB"
            )

            SettingsCaption(stringResource(R.string.eq_profiles_title))
            ToggleRow(
                label = stringResource(R.string.set_audio_per_output_profiles),
                checked = settings.bool("audio.perOutputProfiles"),
                onChange = { vm.setSetting("audio.perOutputProfiles", it.toString()) }
            )
            Text(
                text = stringResource(R.string.eq_profiles_current, stringResource(routeLabel(currentRoute))),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                routes.forEach { route ->
                    FilterChip(
                        selected = route == currentRoute,
                        onClick = {},
                        label = {
                            val mark = if (profiles.containsKey(route)) " ●" else ""
                            Text(stringResource(routeLabel(route)) + mark)
                        }
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Button(onClick = {
                    scope.launch {
                        runCatching {
                            withContext(AppDispatchers.io) { effects.saveCurrentForOutput(settings) }
                        }.onSuccess {
                            tick++
                            vm.notify(R.string.eq_profile_saved)
                        }.onFailure { vm.notify(R.string.msg_action_failed) }
                    }
                }) { Text(stringResource(R.string.eq_profile_save)) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                withContext(AppDispatchers.io) { effects.deleteProfile(currentRoute) }
                            }.onSuccess {
                                tick++
                                vm.notify(R.string.eq_profile_deleted)
                            }.onFailure { vm.notify(R.string.msg_action_failed) }
                        }
                    },
                    enabled = profiles.containsKey(currentRoute)
                ) { Text(stringResource(R.string.eq_profile_delete)) }
            }
            Text(
                stringResource(if (profiles.containsKey(currentRoute)) R.string.eq_profile_exists else R.string.eq_profile_none),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SettingsCaption(stringResource(R.string.eq_section_output))
            ToggleRow(
                label = stringResource(R.string.set_audio_usb_bit_perfect),
                checked = settings.bool("audio.usbBitPerfect"),
                onChange = { vm.setSetting("audio.usbBitPerfect", it.toString()) }
            )
            Spacer(Modifier.height(16.dp))
        }
    }
    if (false) context
}
