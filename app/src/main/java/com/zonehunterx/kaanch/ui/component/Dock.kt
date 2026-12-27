package com.zonehunterx.kaanch.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.ui.glass.GlassSurface

data class DockTab(val id: String, @StringRes val labelRes: Int, val icon: ImageVector)

val AllDockTabs: List<DockTab> = listOf(
    DockTab("home", R.string.tab_home, Icons.Rounded.Home),
    DockTab("songs", R.string.tab_songs, Icons.Rounded.QueueMusic),
    DockTab("folders", R.string.tab_folders, Icons.Rounded.Folder),
    DockTab("library", R.string.tab_library, Icons.Rounded.LibraryMusic)
)

fun dockTabs(configured: List<String>): List<DockTab> {
    val byId = AllDockTabs.associateBy { it.id }
    val chosen = configured.mapNotNull { byId[it] }.distinctBy { it.id }
    return chosen.ifEmpty { AllDockTabs }
}

/** Bottom navigation pill. Tabs and order come from the layout editor (nav.tabs). */
@Composable
fun Dock(
    tabs: List<DockTab>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    useGlass: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = selectedRoute == tab.id
                val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(tab.id) }
                        .padding(vertical = 6.dp)
                ) {
                    Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                    Text(
                        text = LocalContext.current.getString(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
    Row(modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
        if (useGlass) {
            GlassSurface(modifier = Modifier.fillMaxWidth(), shape = shape) { row() }
        } else {
            Column(modifier = Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)) { row() }
        }
    }
}
