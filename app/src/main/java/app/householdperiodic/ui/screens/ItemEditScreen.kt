package app.householdperiodic.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.householdperiodic.data.Item
import app.householdperiodic.domain.Anchor
import app.householdperiodic.domain.AssetType
import app.householdperiodic.domain.Category
import app.householdperiodic.domain.IntervalUnit
import app.householdperiodic.ui.AppViewModel
import app.householdperiodic.ui.DateField
import app.householdperiodic.ui.FormSpacing
import app.householdperiodic.ui.NumberField
import app.householdperiodic.ui.Picker
import app.householdperiodic.ui.label
import app.householdperiodic.ui.parseMoney
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditScreen(vm: AppViewModel, itemId: String?, presetAssetId: String?, done: () -> Unit) {
    val assets by vm.assets.collectAsStateWithLifecycle()
    var loaded by remember { mutableStateOf<Item?>(null) }
    var assetId by remember { mutableStateOf(presetAssetId) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(Category.OTHER) }
    var count by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf(IntervalUnit.YEARS) }
    var km by remember { mutableStateOf("") }
    var anchor by remember { mutableStateOf(Anchor.FIXED_SCHEDULE) }
    var due by remember { mutableStateOf(LocalDate.now().plusMonths(1)) }
    var dueKm by remember { mutableStateOf("") }
    var lead by remember { mutableStateOf("14") }
    var repeat by remember { mutableStateOf("3") }
    var cost by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("RON") }
    var notes by remember { mutableStateOf("") }
    var paused by remember { mutableStateOf(false) }

    LaunchedEffect(itemId) {
        if (itemId != null) vm.repo.getItem(itemId)?.let {
            loaded = it; assetId = it.assetId; title = it.title; category = it.category
            count = it.intervalCount.toString(); unit = it.intervalUnit; km = it.intervalKm?.toString().orEmpty()
            anchor = it.anchor; due = it.nextDue; dueKm = it.nextDueKm?.toString().orEmpty()
            lead = it.leadDays.toString(); repeat = it.overdueRepeatDays.toString()
            cost = it.estimatedCostMinor?.let { m -> BigDecimal.valueOf(m, 2).toPlainString() }.orEmpty()
            currency = it.currency; notes = it.notes; paused = it.paused
        }
    }
    if (assetId == null && assets.isNotEmpty()) assetId = assets.first().id
    val asset = assets.firstOrNull { it.id == assetId }
    val isCar = asset?.type == AssetType.CAR
    val valid = title.isNotBlank() && asset != null && (count.toIntOrNull() ?: 0) > 0

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (itemId == null) "New item" else "Edit item") },
            navigationIcon = { IconButton(onClick = done) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            actions = {
                TextButton(enabled = valid, onClick = {
                    val base = loaded ?: Item(assetId = asset!!.id, title = title, nextDue = due)
                    vm.saveItem(
                        base.copy(
                            assetId = asset!!.id, title = title.trim(), category = category,
                            intervalCount = count.toInt(), intervalUnit = unit,
                            intervalKm = if (isCar) km.toIntOrNull() else null,
                            anchor = anchor, nextDue = due,
                            nextDueKm = if (isCar) dueKm.toIntOrNull() else null,
                            leadDays = lead.toIntOrNull() ?: 14,
                            overdueRepeatDays = (repeat.toIntOrNull() ?: 3).coerceAtLeast(1),
                            estimatedCostMinor = parseMoney(cost), currency = currency.trim().uppercase().ifEmpty { "RON" },
                            notes = notes.trim(), paused = paused,
                        )
                    )
                    done()
                }) { Text("Save") }
            },
        )
    }) { padding ->
        if (assets.isEmpty()) {
            Text("Add an asset first.", Modifier.padding(padding).padding(16.dp))
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = FormSpacing,
        ) {
            OutlinedTextField(title, { title = it }, label = { Text("What, e.g. RCA insurance") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Picker("Asset", asset ?: assets.first(), assets, { it.name }, { assetId = it.id }, Modifier.fillMaxWidth())
            Picker("Category", category, Category.entries, { it.label }, { category = it }, Modifier.fillMaxWidth())

            Text("Repeats", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = FormSpacing) {
                NumberField("Every", count, { count = it }, Modifier.weight(1f))
                Picker("Unit", unit, IntervalUnit.entries, { it.label }, { unit = it }, Modifier.weight(1f))
            }
            if (isCar) NumberField("…or every N km (optional)", km, { km = it }, Modifier.fillMaxWidth())
            Picker("After marking done", anchor, Anchor.entries, { it.label }, { anchor = it }, Modifier.fillMaxWidth())

            Text("Next due", style = MaterialTheme.typography.titleSmall)
            DateField("Date", due, { due = it }, Modifier.fillMaxWidth())
            if (isCar) NumberField("…or at odometer km (optional)", dueKm, { dueKm = it }, Modifier.fillMaxWidth())

            Text("Reminders", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = FormSpacing) {
                NumberField("Days before", lead, { lead = it }, Modifier.weight(1f))
                NumberField("Overdue: every N days", repeat, { repeat = it }, Modifier.weight(1f))
            }

            Row(horizontalArrangement = FormSpacing) {
                NumberField("Expected cost", cost, { cost = it }, Modifier.weight(2f), decimal = true)
                OutlinedTextField(currency, { currency = it.take(3) }, label = { Text("Currency") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes (provider, policy no., contact)") }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Paused (no reminders)", Modifier.weight(1f))
                Switch(paused, { paused = it })
            }
        }
    }
}
