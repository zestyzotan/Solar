package hu.zestyzotan.solar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.zestyzotan.solar.R
import hu.zestyzotan.solar.data.Measurement
import hu.zestyzotan.solar.sensor.formatLux
import java.text.DateFormat
import java.util.Date

/** Mentett mérések helyenként csoportosítva; a legutóbb mért hely kerül felülre. */
@Composable
fun HistoryScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Measurement?>(null) }
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    if (measurements.isEmpty()) {
        Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    // groupBy megtartja az első előfordulás sorrendjét → a lista már időrendben csökkenő
    val groups = remember(measurements) { measurements.groupBy { it.placeName } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(stringResource(R.string.history_title), style = MaterialTheme.typography.titleMedium)
        }
        groups.forEach { (place, items) ->
            item(key = "header-$place") {
                Column(Modifier.padding(top = 12.dp)) {
                    Text(place, style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(
                            R.string.measurements_count,
                            items.size,
                            formatLux(items.map { it.luxAvg }.average().toFloat()),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(items, key = { it.id }) { m ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${formatLux(m.luxAvg)} lx",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                stringResource(
                                    R.string.avg_min_max,
                                    formatLux(m.luxAvg), formatLux(m.luxMin), formatLux(m.luxMax),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                dateFormat.format(Date(m.timestamp)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            m.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        }
                        IconButton(onClick = { toDelete = m }) {
                            Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete))
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = {
                Text(stringResource(R.string.delete_confirm_text, m.placeName, dateFormat.format(Date(m.timestamp))))
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(m)
                    toDelete = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
