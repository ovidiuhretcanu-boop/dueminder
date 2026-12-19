package app.householdperiodic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.householdperiodic.domain.DueStatus
import app.householdperiodic.ui.AppViewModel
import app.householdperiodic.ui.ItemCard
import app.householdperiodic.ui.SectionHeader

@Composable
fun HomeScreen(vm: AppViewModel, padding: PaddingValues, openItem: (String) -> Unit) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    if (rows.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nothing tracked yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Add your cars and homes under Assets. Each one can start with suggested items like insurance, inspections and service.",
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        return
    }
    val groups = listOf(
        "Overdue" to rows.filter { it.status == DueStatus.OVERDUE },
        "Due today" to rows.filter { it.status == DueStatus.DUE },
        "Coming up" to rows.filter { it.status == DueStatus.UPCOMING },
        "Later" to rows.filter { it.status == DueStatus.OK },
    ).filter { it.second.isNotEmpty() }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { (title, list) ->
            item(key = "h-$title") { SectionHeader("$title (${list.size})") }
            items(list, key = { it.item.id }) { row -> ItemCard(row) { openItem(row.item.id) } }
        }
    }
}
