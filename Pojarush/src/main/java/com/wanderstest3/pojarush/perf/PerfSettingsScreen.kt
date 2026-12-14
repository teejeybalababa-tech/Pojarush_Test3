package com.wanderstest3.pojarush.perf

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PerfSettingsScreen(store: PerfStore, suggested: PerfPreset, onClose: () -> Unit) {
    var s by remember { mutableStateOf(store.load()) }
    fun update(n: PerfSettings) { s = n.copy(preset = PerfPreset.CUSTOM); store.save(s) }
    fun applyPreset(p: PerfPreset) { s = PerfSettings.forPreset(p); store.save(s) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Performance", style = MaterialTheme.typography.headlineSmall)
        Text("Suggested for this phone: ${suggested.label}", style = MaterialTheme.typography.bodyMedium)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(PerfPreset.POTATO, PerfPreset.LOW, PerfPreset.BALANCED, PerfPreset.HIGH).forEach { p ->
                FilterChip(selected = s.preset == p, onClick = { applyPreset(p) }, label = { Text(p.label) })
            }
        }

        SliderRow("Render distance: ${s.renderDistance} chunks", s.renderDistance.toFloat(), 2f..16f, 13) {
            update(s.copy(renderDistance = it.roundToInt()))
        }
        SliderRow("Resolution scale: ${(s.resolutionScale * 100).roundToInt()}%", s.resolutionScale, 0.4f..1f, 0) {
            update(s.copy(resolutionScale = it))
        }
        SliderRow("FPS cap: ${s.fpsCap}", s.fpsCap.toFloat(), 20f..120f, 9) {
            update(s.copy(fpsCap = (it / 10).roundToInt() * 10))
        }
        SliderRow("Entity distance: ${(s.entityDistance * 100).roundToInt()}%", s.entityDistance, 0.5f..1f, 0) {
            update(s.copy(entityDistance = it))
        }

        Text("Shaders: " + listOf("Off", "Low", "Medium", "High")[s.shaderQuality])
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Off", "Low", "Med", "High").forEachIndexed { i, l ->
                SegmentedButton(selected = s.shaderQuality == i, onClick = { update(s.copy(shaderQuality = i)) },
                    shape = SegmentedButtonDefaults.itemShape(i, 4)) { Text(l) }
            }
        }

        Text("Particles: " + listOf("Minimal", "Decreased", "All")[s.particles])
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Min", "Less", "All").forEachIndexed { i, l ->
                SegmentedButton(selected = s.particles == i, onClick = { update(s.copy(particles = i)) },
                    shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
            }
        }

        SwitchRow("Smooth lighting", s.smoothLighting) { update(s.copy(smoothLighting = it)) }
        SwitchRow("Clouds", s.clouds) { update(s.copy(clouds = it)) }
        SwitchRow("Low-memory mode", s.lowMemoryMode) { update(s.copy(lowMemoryMode = it)) }
        SwitchRow("Pause when app is in background", s.pauseWhenBackgrounded) { update(s.copy(pauseWhenBackgrounded = it)) }

        Button(onClick = onClose, Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit) {
    Column { Text(label); Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps) }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f)); Switch(checked = checked, onCheckedChange = onChange)
    }
}
