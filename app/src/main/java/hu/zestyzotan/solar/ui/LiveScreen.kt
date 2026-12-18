package hu.zestyzotan.solar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import hu.zestyzotan.solar.R
import hu.zestyzotan.solar.sensor.LightLevel
import hu.zestyzotan.solar.sensor.LightSensor
import hu.zestyzotan.solar.sensor.formatLux
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.max

private const val WINDOW_SECONDS = 30
private const val TICK_MS = 200L

/** Pillanatnyi érték folyamatos kijelzése + az utolsó 30 mp grafikonja. Nem ment semmit. */
@Composable
fun LiveScreen(sensor: LightSensor, modifier: Modifier = Modifier) {
    if (!sensor.isAvailable) {
        NoSensor(modifier)
        return
    }

    var current by remember { mutableStateOf<Float?>(null) }
    var sessionMin by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var sessionMax by remember { mutableFloatStateOf(0f) }
    // (időbélyeg ms, lux) párok az utolsó WINDOW_SECONDS másodpercből
    val history = remember { mutableStateListOf<Pair<Long, Float>>() }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(sensor) {
        // Csak akkor fut az érzékelő, ha az app látható.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                sensor.readings().collect { lux ->
                    current = lux
                    sessionMin = minOf(sessionMin, lux)
                    sessionMax = maxOf(sessionMax, lux)
                }
            }
            // Egyenletes mintavétel a grafikonhoz (a szenzor csak változáskor küld eseményt).
            while (true) {
                val now = System.currentTimeMillis()
                current?.let { history += now to it }
                val cutoff = now - WINDOW_SECONDS * 1_000L
                while (history.isNotEmpty() && history.first().first < cutoff) history.removeAt(0)
                delay(TICK_MS)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.live_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(24.dp))

        val lux = current
        if (lux == null) {
            Text(stringResource(R.string.waiting_for_sensor), style = MaterialTheme.typography.bodyLarge)
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    formatLux(lux),
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    " " + stringResource(R.string.lux_unit),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
            Text(
                stringResource(LightLevel.of(lux).label),
                style = MaterialTheme.typography.titleLarge,
            )
        }

        Spacer(Modifier.height(24.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.live_chart_label, WINDOW_SECONDS),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.height(8.dp))
                LuxChart(
                    points = history,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val hasRange = sessionMin != Float.MAX_VALUE
            StatValue(stringResource(R.string.session_min), if (hasRange) formatLux(sessionMin) else "–")
            StatValue(stringResource(R.string.session_max), if (hasRange) formatLux(sessionMax) else "–")
            OutlinedButton(onClick = {
                sessionMin = current ?: Float.MAX_VALUE
                sessionMax = current ?: 0f
                history.clear()
            }) { Text(stringResource(R.string.reset)) }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.sensor_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatValue(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(value + " lx", style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * Egyszerű vonaldiagram logaritmikus y tengellyel (a lux 0-tól ~100 000-ig terjed,
 * lineáris skálán a beltéri értékek nem látszanának).
 */
@Composable
private fun LuxChart(points: List<Pair<Long, Float>>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        // vízszintes rácsvonalak
        for (i in 0..4) {
            val y = size.height * i / 4f
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        if (points.size < 2) return@Canvas

        val now = points.last().first
        val start = now - WINDOW_SECONDS * 1_000L
        val logs = points.map { log10(it.second + 1f) }
        val maxLog = max(logs.max(), 1f) * 1.1f
        val minLog = (logs.min() * 0.9f).coerceAtMost(maxLog - 0.5f).coerceAtLeast(0f)

        val path = Path()
        points.forEachIndexed { i, (t, _) ->
            val x = size.width * (t - start) / (WINDOW_SECONDS * 1_000f)
            val y = size.height * (1f - (logs[i] - minLog) / (maxLog - minLog))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, lineColor, style = Stroke(width = 3.dp.toPx()))
    }
}

@Composable
fun NoSensor(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.no_sensor), style = MaterialTheme.typography.titleMedium)
    }
}
