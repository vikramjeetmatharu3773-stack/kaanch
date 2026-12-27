package com.zonehunterx.kaanch.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.data.prefs.SettingDef
import com.zonehunterx.kaanch.data.prefs.SettingKind
import java.util.Locale

/** Resolves a choice label from opt_<key>_<choice>, then opt_<choice>, then the raw choice. */
fun settingOptionLabel(context: Context, key: String, choice: String): String {
    val res = context.resources
    val pkg = context.packageName
    val byKey = res.getIdentifier("opt_" + key.replace('.', '_') + "_" + choice, "string", pkg)
    val id = if (byKey != 0) byKey else res.getIdentifier("opt_$choice", "string", pkg)
    return if (id != 0) runCatching { res.getString(id) }.getOrDefault(choice) else choice
}

fun formatStoreFloat(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString()
    else String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')

fun formatSliderNumber(value: Float): String =
    if (kotlin.math.abs(value - value.toInt()) < 0.005f) value.toInt().toString()
    else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

/** Slider that keeps a local value while dragging and commits once on release. */
@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueText: String? = null
) {
    val steps = remember(range, step) {
        val raw = ((range.endInclusive - range.start) / step.coerceAtLeast(0.001f)) - 1f
        raw.toInt().coerceIn(0, 60)
    }
    var dragging by remember { mutableStateOf(false) }
    var local by remember { mutableFloatStateOf(value) }
    val shown = (if (dragging) local else value).coerceIn(range.start, range.endInclusive)
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                text = valueText ?: formatSliderNumber(shown),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = shown,
            onValueChange = { dragging = true; local = it },
            onValueChangeFinished = {
                dragging = false
                onCommit(local.coerceIn(range.start, range.endInclusive))
            },
            valueRange = range,
            steps = steps
        )
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoiceSettingRow(
    label: String,
    key: String,
    choices: List<String>,
    selected: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { choice ->
                FilterChip(
                    selected = selected == choice,
                    onClick = { if (selected != choice) onChange(choice) },
                    label = { Text(settingOptionLabel(context, key, choice)) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiChoiceRow(
    label: String,
    key: String,
    choices: List<String>,
    selected: List<String>,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { choice ->
                val checked = choice in selected
                FilterChip(
                    selected = checked,
                    onClick = {
                        val next = if (checked) selected - choice else selected + choice
                        onChange(next.joinToString(","))
                    },
                    label = { Text(settingOptionLabel(context, key, choice)) }
                )
            }
        }
    }
}

@Composable
fun SettingTextRow(label: String, value: String, onCommit: (String) -> Unit, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(value)
    LaunchedEffect(value) { if (!focused && value != text) text = value }
    val commit = {
        if (text != latest) onCommit(text)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit() }),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .onFocusChanged { state ->
                if (state.isFocused) {
                    focused = true
                } else if (focused) {
                    focused = false
                    commit()
                }
            }
    )
}

/** Renders one stored setting according to its kind. */
@Composable
fun SettingRow(def: SettingDef, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(def.labelRes)
    val resolved = value.ifBlank { def.defaultValue }
    when (def.kind) {
        SettingKind.TOGGLE -> ToggleRow(
            label = label,
            checked = resolved.toBooleanStrictOrNull() ?: false,
            onChange = { onChange(it.toString()) },
            modifier = modifier
        )
        SettingKind.CHOICE -> ChoiceSettingRow(
            label = label,
            key = def.key,
            choices = def.choices,
            selected = resolved,
            onChange = onChange,
            modifier = modifier
        )
        SettingKind.SLIDER -> LabeledSlider(
            label = label,
            value = resolved.toFloatOrNull() ?: def.min,
            range = def.min..def.max,
            step = def.step,
            onCommit = { onChange(formatStoreFloat(it)) },
            modifier = modifier
        )
        SettingKind.MULTI -> MultiChoiceRow(
            label = label,
            key = def.key,
            choices = def.choices,
            selected = resolved.split(',').map { it.trim() }.filter { it.isNotEmpty() },
            onChange = onChange,
            modifier = modifier
        )
        SettingKind.TEXT -> SettingTextRow(label = label, value = value, onCommit = onChange, modifier = modifier)
    }
}

/** Small centered caption used between groups of settings. */
@Composable
fun SettingsCaption(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Start,
        modifier = modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp)
    )
}
