package app.householdperiodic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.householdperiodic.domain.AssetType
import app.householdperiodic.ui.AppViewModel
import app.householdperiodic.ui.ItemCard
import app.householdperiodic.ui.NumberField
import app.householdperiodic.ui.SectionHeader
import app.householdperiodic.ui.label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailScreen(
    vm: AppViewModel, assetId: String,
    back: () -> Unit, edit: () -> Unit, addItem: () -> Unit, openItem: (String) -> Unit,
) {
    val asset by vm.repo.asset(assetId).collectAsStateWithLifecycle(null)
    val rows by vm.rows.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var odoDialog by remember { mutableStateOf(false) }
    val a = asset ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(a.name) },
                navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = edit) { Icon(Icons.Default.Edit, "Edit") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "Delete") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = addItem, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add item") })
        },
    ) { padding ->
        val mine = rows.filter { it.asset.id == a.id }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(a.type.label, style = MaterialTheme.typography.bodyMedium)
                if (a.notes.isNotBlank()) Text(a.notes, style = MaterialTheme.typography.bodySmall)
            }
            if (a.type == AssetType.CAR) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        a.odometerKm?.let { "Odometer: %,d km".format(it) } ?: "Odometer not set",
                        modifier = androidx.compose.ui.Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { odoDialog = true }) { Text("Update km") }
                }
            }
            item { SectionHeader("Items") }
            if (mine.isEmpty()) item { Text("No items yet.") }
            items(mine, key = { it.item.id }) { row -> ItemCard(row, showAsset = false) { openItem(row.item.id) } }
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${a.name}?") },
        text = { Text("This also deletes all of its items, on every phone that syncs with your Drive.") },
        confirmButton = { TextButton(onClick = { vm.deleteAsset(a.id); confirmDelete = false; back() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )

    if (odoDialog) {
        var km by remember { mutableStateOf(a.odometerKm?.toString().orEmpty()) }
        AlertDialog(
            onDismissRequest = { odoDialog = false },
            title = { Text("Current odometer") },
            text = { NumberField("Kilometres", km, { km = it }) },
            confirmButton = {
                TextButton(enabled = km.toIntOrNull() != null, onClick = {
                    km.toIntOrNull()?.let { vm.updateOdometer(a.id, it) }
                    odoDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { odoDialog = false }) { Text("Cancel") } },
        )
    }
}
