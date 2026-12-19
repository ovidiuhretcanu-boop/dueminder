package app.householdperiodic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.householdperiodic.data.Asset
import app.householdperiodic.data.Item
import app.householdperiodic.domain.AssetType
import app.householdperiodic.ui.AppViewModel
import app.householdperiodic.ui.DateField
import app.householdperiodic.ui.FormSpacing
import app.householdperiodic.ui.NumberField
import app.householdperiodic.ui.SectionHeader
import app.householdperiodic.ui.StatusChip
import app.householdperiodic.ui.describeDue
import app.householdperiodic.ui.describeInterval
import app.householdperiodic.ui.formatDate
import app.householdperiodic.ui.formatMoney
import app.householdperiodic.ui.label
import app.householdperiodic.ui.parseMoney
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(vm: AppViewModel, itemId: String, back: () -> Unit, edit: () -> Unit) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val history by vm.repo.history(itemId).collectAsStateWithLifecycle(emptyList())
    var markDone by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val row = rows.firstOrNull { it.item.id == itemId } ?: return
    val item = row.item

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.title) },
                navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = edit) { Icon(Icons.Default.Edit, "Edit") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "Delete") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { markDone = true }, icon = { Icon(Icons.Default.Check, null) }, text = { Text("Mark done") })
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                StatusChip(row.status)
                Text(row.asset.name, style = MaterialTheme.typography.titleMedium)
                Text(if (item.paused) "Paused" else describeDue(item, row.asset).replaceFirstChar { it.uppercase() })
                Text("${describeInterval(item)} · ${item.category.label}", style = MaterialTheme.typography.bodyMedium)
                Text(item.anchor.label, style = MaterialTheme.typography.bodySmall)
                Text("Heads-up ${item.leadDays} days before; overdue reminder every ${item.overdueRepeatDays} days",
                    style = MaterialTheme.typography.bodySmall)
                formatMoney(item.estimatedCostMinor, item.currency)?.let { Text("Expected cost ≈ $it") }
                if (item.notes.isNotBlank()) Text(item.notes, style = MaterialTheme.typography.bodyMedium)
            }
            item { SectionHeader("History") }
            if (history.isEmpty()) item { Text("Not marked done yet.") }
            items(history, key = { it.id }) { c ->
                Column(Modifier.fillMaxWidth()) {
                    Text(formatDate(c.doneOn), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        listOfNotNull(
                            "was due ${formatDate(c.forDue)}",
                            c.odometerKm?.let { "%,d km".format(it) },
                            formatMoney(c.costMinor, item.currency),
                            c.notes.takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    HorizontalDivider(Modifier.padding(top = 6.dp))
                }
            }
        }
    }

    if (markDone) MarkDoneDialog(item, row.asset, onDismiss = { markDone = false }) { on, km, cost, notes ->
        vm.markDone(item.id, on, km, cost, notes)
        markDone = false
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${item.title}?") },
        confirmButton = { TextButton(onClick = { vm.deleteItem(item.id); confirmDelete = false; back() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

@Composable
private fun MarkDoneDialog(item: Item, asset: Asset, onDismiss: () -> Unit, onSave: (LocalDate, Int?, Long?, String) -> Unit) {
    var on by remember { mutableStateOf(LocalDate.now()) }
    var km by remember { mutableStateOf(asset.odometerKm?.toString().orEmpty()) }
    var cost by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark done") },
        text = {
            Column(verticalArrangement = FormSpacing) {
                DateField("Done on", on, { on = it })
                if (asset.type == AssetType.CAR) NumberField("Odometer (km)", km, { km = it })
                NumberField("Cost (${item.currency})", cost, { cost = it }, decimal = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes, e.g. policy number") })
            }
        },
        confirmButton = { TextButton(onClick = { onSave(on, km.toIntOrNull(), parseMoney(cost), notes.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
