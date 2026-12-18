package hu.zestyzotan.solar.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.zestyzotan.solar.data.AppDatabase
import hu.zestyzotan.solar.data.Measurement
import hu.zestyzotan.solar.sensor.LightSensor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface MeasureState {
    data object Idle : MeasureState
    data class Measuring(val secondsLeft: Int) : MeasureState
    data class Saved(val placeName: String, val luxAvg: Float) : MeasureState
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val sensor = LightSensor(app)
    private val dao = AppDatabase.get(app).measurementDao()

    val measurements: StateFlow<List<Measurement>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Korábban használt helynevek, a legutóbbi elöl (gyors kiválasztáshoz). */
    val recentPlaces: StateFlow<List<String>> = measurements
        .map { list -> list.map { it.placeName }.distinct().take(8) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _measureState = MutableStateFlow<MeasureState>(MeasureState.Idle)
    val measureState: StateFlow<MeasureState> = _measureState.asStateFlow()

    private var measureJob: Job? = null

    /**
     * [MEASURE_SECONDS] másodpercig gyűjti a szenzor értékeit, majd elmenti az átlagot/min/max-ot.
     * A szenzor csak változáskor küld eseményt, ezért ha közben nem jött új érték,
     * a legutolsó ismert érték számít egy mintának.
     */
    fun measureAndSave(placeName: String, note: String) {
        val name = placeName.trim()
        if (name.isEmpty() || measureJob?.isActive == true) return
        measureJob = viewModelScope.launch {
            val samples = mutableListOf<Float>()
            val countdown = launch {
                for (s in MEASURE_SECONDS downTo 1) {
                    _measureState.value = MeasureState.Measuring(s)
                    delay(1_000)
                }
            }
            withTimeoutOrNull(MEASURE_SECONDS * 1_000L) {
                sensor.readings().collect { samples += it }
            }
            countdown.cancel()
            if (samples.isEmpty()) {
                _measureState.value = MeasureState.Idle
                return@launch
            }
            val m = Measurement(
                placeName = name,
                luxAvg = samples.average().toFloat(),
                luxMin = samples.min(),
                luxMax = samples.max(),
                sampleCount = samples.size,
                timestamp = System.currentTimeMillis(),
                note = note.trim().ifEmpty { null },
            )
            dao.insert(m)
            _measureState.value = MeasureState.Saved(m.placeName, m.luxAvg)
        }
    }

    fun clearMeasureState() {
        if (_measureState.value is MeasureState.Saved) _measureState.value = MeasureState.Idle
    }

    fun delete(measurement: Measurement) {
        viewModelScope.launch { dao.delete(measurement) }
    }

    companion object {
        const val MEASURE_SECONDS = 3
    }
}
