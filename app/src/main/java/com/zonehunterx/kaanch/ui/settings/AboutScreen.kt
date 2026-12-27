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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import kotlinx.coroutines.withContext

/** App version, offline privacy statement and the open-source library credits. */
@Composable
fun AboutScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val version by produceState(initialValue = "") {
        value = withContext(AppDispatchers.io) {
            runCatching {
                val info = context.packageManager.getPackageInfo(context.packageName, 0)
                val name = info.versionName ?: "1.0"
                val code = runCatching {
                    if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
                }.getOrDefault(0L)
                "$name ($code)"
            }.getOrDefault("")
        }
    }
    val libraries = listOf(
        "Kotlin & kotlinx.coroutines",
        "Jetpack Compose & Material 3",
        "AndroidX Media3 (ExoPlayer, Session)",
        "AndroidX Room",
        "AndroidX DataStore",
        "AndroidX Navigation",
        "AndroidX Glance (home-screen widgets)",
        "Coil (image loading)",
        "AndroidX Palette",
        "Backdrop (liquid glass)",
        "TagLib (audio metadata)",
        "Kotlinx Serialization"
    )
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.about_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = stringResource(R.string.about_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.about_version, version),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )

            SettingsCaption(stringResource(R.string.about_privacy_title))
            Text(
                text = stringResource(R.string.about_privacy_body),
                style = MaterialTheme.typography.bodyMedium
            )
            SettingsCaption(stringResource(R.string.about_offline_title))
            Text(
                text = stringResource(R.string.about_offline_body),
                style = MaterialTheme.typography.bodyMedium
            )
            SettingsCaption(stringResource(R.string.about_libraries_title))
            Text(
                text = stringResource(R.string.about_libraries_intro),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            libraries.forEach { library ->
                Text(
                    text = "• $library",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 1.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.about_no_warranty),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
        }
    }
    if (false) vm.notify(R.string.about_title)
}
