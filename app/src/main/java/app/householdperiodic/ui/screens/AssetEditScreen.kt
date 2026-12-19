package app.householdperiodic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.householdperiodic.data.Asset
import app.householdperiodic.domain.AssetType
import app.householdperiodic.domain.Presets
import app.householdperiodic.ui.AppViewModel
import app.householdperiodic.ui.DateField
import app.householdperiodic.ui.FormSpacing
import app.householdperiodic.ui.NumberField
import app.householdperiodic.ui.Picker
import app.householdperiodic.ui.label
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetEditScreen(vm: AppViewModel, assetId: String?, done: () -> Unit) {
    var loaded by remember { mutableStateOf<Asset?>(null) }
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AssetType.CAR) }
    var odo by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val isNew = assetId == null
    // Suggested items are offered only when creating, with a shared first due date the user then adjusts per item.
    val chosen = remember { mutableStateListOf<String>() }
    var presetsDue by remember { mutableStateOf(LocalDate.now().plusMonths(1)) }

    LaunchedEffect(assetId) {
        if (assetId != null) vm.repo.getAsset(assetId)?.let {
            loaded = it; name = it.name; type = it.type; odo = it.odometerKm?.toString().orEmpty(); notes = it.notes
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (isNew) "New asset" else "Edit asset") },
            navigationIcon = { IconButton(onClick = done) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            actions = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    val base = loaded ?: Asset(name = name, type = type)
                    val asset = base.copy(name = name.trim(), type = type, odometerKm = odo.toIntOrNull(), notes = notes.trim())
                    val presets = Presets.forType(type).filter { it.title in chosen }
                    vm.saveAsset(asset, presets, presetsDue)
                    done()
                }) { Text("Save") }
            },
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = FormSpacing,
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("Name, e.g. Skoda Octavia B-123-ABC") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Picker("Type", type, AssetType.entries, { it.label }, { type = it; chosen.clear() }, Modifier.fillMaxWidth())
            if (type == AssetType.CAR) NumberField("Odometer (km)", odo, { odo = it }, Modifier.fillMaxWidth())
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())

            val presets = Presets.forType(type)
            if (isNew && presets.isNotEmpty()) {
                Text("Start with suggested items", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Pick the ones that apply. They all start with the date below; open each item afterwards to set its real due date.",
                    style = MaterialTheme.typography.bodySmall,
                )
                DateField("First due date", presetsDue, { presetsDue = it }, Modifier.fillMaxWidth())
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    presets.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = p.title in chosen, onCheckedChange = { on -> if (on) chosen.add(p.title) else chosen.remove(p.title) })
                            Text(p.title)
                        }
                    }
                }
            }
        }
    }
}
