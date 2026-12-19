package app.householdperiodic.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Category
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.householdperiodic.domain.AssetType
import app.householdperiodic.domain.DueStatus
import app.householdperiodic.ui.AppViewModel
import app.householdperiodic.ui.label

fun AssetType.icon(): ImageVector = when (this) {
    AssetType.CAR -> Icons.Default.DirectionsCar
    AssetType.HOUSE -> Icons.Default.Home
    AssetType.APARTMENT -> Icons.Default.Apartment
    AssetType.OTHER -> Icons.Default.Category
}

@Composable
fun AssetsScreen(vm: AppViewModel, padding: PaddingValues, openAsset: (String) -> Unit) {
    val assets by vm.assets.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()
    if (assets.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Text("Tap + to add a car, house or apartment")
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(assets, key = { it.id }) { a ->
            val mine = rows.filter { it.asset.id == a.id }
            val urgent = mine.count { it.status >= DueStatus.DUE }
            val soon = mine.count { it.status == DueStatus.UPCOMING }
            Card(Modifier.fillMaxWidth().clickable { openAsset(a.id) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(a.type.icon(), null)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            buildList {
                                add(a.type.label)
                                add("${mine.size} items")
                                if (urgent > 0) add("$urgent due or overdue")
                                if (soon > 0) add("$soon coming up")
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (urgent > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
