package hu.zestyzotan.solar.sensor

import androidx.annotation.StringRes
import hu.zestyzotan.solar.R
import java.util.Locale

/** Durva, szöveges fényszint-kategóriák lux alapján. */
enum class LightLevel(val upperLux: Float, @StringRes val label: Int) {
    DARK(10f, R.string.level_dark),
    DIM(100f, R.string.level_dim),
    INDOOR(500f, R.string.level_indoor),
    BRIGHT_INDOOR(5_000f, R.string.level_bright_indoor),
    DAYLIGHT(30_000f, R.string.level_daylight),
    SUNLIGHT(Float.MAX_VALUE, R.string.level_sunlight);

    companion object {
        fun of(lux: Float): LightLevel = entries.first { lux < it.upperLux }
    }
}

/** 10 lux alatt egy tizedesjegy, fölötte egész szám ezres tagolással. */
fun formatLux(lux: Float): String =
    if (lux < 10f) String.format(Locale.getDefault(), "%.1f", lux)
    else String.format(Locale.getDefault(), "%,d", lux.toLong())
