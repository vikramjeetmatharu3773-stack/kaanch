package com.zonehunterx.kaanch

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.ui.HomeScreen
import com.zonehunterx.kaanch.ui.KaanchTheme
import com.zonehunterx.kaanch.ui.PlayerViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()

    private val audioPermission: String
        get() = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    private fun isGranted() =
        ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KaanchTheme {
                var granted by remember { mutableStateOf(isGranted()) }
                val launcher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted = it }

                // Catches a permission changed in system settings.
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = isGranted() }
                LaunchedEffect(granted) { if (granted) viewModel.scan() }

                val state by viewModel.state.collectAsStateWithLifecycle()
                HomeScreen(
                    state = state,
                    hasPermission = granted,
                    onAllow = { launcher.launch(audioPermission) },
                    onPlay = viewModel::play,
                    onToggle = viewModel::toggle,
                    onNext = viewModel::next
                )
            }
        }
    }
}
