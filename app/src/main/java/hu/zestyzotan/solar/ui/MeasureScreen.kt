package hu.zestyzotan.solar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.zestyzotan.solar.R
import hu.zestyzotan.solar.sensor.LightLevel
import hu.zestyzotan.solar.sensor.formatLux

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeasureScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    if (!viewModel.sensor.isAvailable) {
        NoSensor(modifier)
        return
    }

    val readings = remember { viewModel.sensor.readings() }
    val current by readings.collectAsStateWithLifecycle(initialValue = null)
    val state by viewModel.measureState.collectAsStateWithLifecycle()
    val recentPlaces by viewModel.recentPlaces.collectAsStateWithLifecycle()

    var place by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var showPlaceError by remember { mutableStateOf(false) }
    val measuring = state is MeasureState.Measuring

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.measure_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))

        val lux = current
        Text(
            if (lux == null) "–" else "${formatLux(lux)} ${stringResource(R.string.lux_unit)}",
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        if (lux != null) {
            Text(stringResource(LightLevel.of(lux).label), style = MaterialTheme.typography.bodyLarge)
        }

        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = place,
            onValueChange = {
                place = it
                showPlaceError = false
                viewModel.clearMeasureState()
            },
            label = { Text(stringResource(R.string.place_name)) },
            placeholder = { Text(stringResource(R.string.place_name_hint)) },
            isError = showPlaceError,
            supportingText = if (showPlaceError) {
                { Text(stringResource(R.string.place_required)) }
            } else null,
            singleLine = true,
            enabled = !measuring,
            modifier = Modifier.fillMaxWidth(),
        )

        if (recentPlaces.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.recent_places),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                recentPlaces.forEach { name ->
                    SuggestionChip(
                        onClick = {
                            place = name
                            showPlaceError = false
                        },
                        label = { Text(name) },
                        enabled = !measuring,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.note)) },
            singleLine = true,
            enabled = !measuring,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                if (place.isBlank()) showPlaceError = true
                else viewModel.measureAndSave(place, note)
            },
            enabled = !measuring,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            when (val s = state) {
                is MeasureState.Measuring -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(12.dp))
                    Text(stringResource(R.string.measuring, s.secondsLeft))
                }
                else -> Text(stringResource(R.string.start_measurement))
            }
        }

        (state as? MeasureState.Saved)?.let { s ->
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.saved, s.placeName, formatLux(s.luxAvg)),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.measure_explanation, MainViewModel.MEASURE_SECONDS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
