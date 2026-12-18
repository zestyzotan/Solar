package hu.zestyzotan.solar.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Egy elmentett fénymérés: egy rövid mintavétel átlaga, minimuma és maximuma luxban. */
@Entity(tableName = "measurements")
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val placeName: String,
    val luxAvg: Float,
    val luxMin: Float,
    val luxMax: Float,
    val sampleCount: Int,
    val timestamp: Long,
    val note: String? = null,
)
