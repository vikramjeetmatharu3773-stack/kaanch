package com.zonehunterx.kaanch.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.prefs.SettingSection
import com.zonehunterx.kaanch.data.prefs.SettingsSpec
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader

/** Gesture and motion settings on one page (swipes, double tap, shake, haptics). */
@Composable
fun GestureSettingsScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.gestures_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            SettingsCaption(stringResource(SettingSection.GESTURES.titleRes))
            SettingsSpec.sectionDefs(SettingSection.GESTURES).forEach { def ->
                SettingRow(def = def, value = settings.str(def.key), onChange = { vm.setSetting(def.key, it) })
            }
            Text(
                text = stringResource(R.string.gestures_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )
            SettingsCaption(stringResource(SettingSection.MOTION.titleRes))
            SettingsSpec.sectionDefs(SettingSection.MOTION).forEach { def ->
                SettingRow(def = def, value = settings.str(def.key), onChange = { vm.setSetting(def.key, it) })
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
