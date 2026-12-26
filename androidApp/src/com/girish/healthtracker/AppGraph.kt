package com.girish.healthtracker

import android.app.Application
import android.content.Context
import android.util.Log
import com.girish.healthtracker.data.RoomMeasurementRepository
import com.girish.healthtracker.data.RoomProfileRepository
import com.girish.healthtracker.data.createDatabase
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.WeightExportCoordinator
import com.girish.healthtracker.platform.AndroidScaleScanner
import com.girish.healthtracker.platform.AndroidWeightHealthStore
import kotlinx.coroutines.sync.Mutex
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

class TrackerApplication : Application() {
    val dependencies: TrackerDependencies by lazy { AppGraph(this).dependencies }
}

class AppGraph(context: Context) {
    private val database = createDatabase(context.applicationContext)
    private val profiles = RoomProfileRepository(database)
    private val measurements = RoomMeasurementRepository(database)
    private val healthStore = AndroidWeightHealthStore(context.applicationContext)

    val dependencies = TrackerDependencies(
        profiles = profiles,
        measurements = measurements,
        scanner = AndroidScaleScanner(context.applicationContext),
        healthStore = healthStore,
        exporter = WeightExportCoordinator(measurements, healthStore),
        localWrites = Mutex(),
        createMeasurement = { reading, composition ->
            Measurement(
                id = UUID.randomUUID().toString(),
                measuredAtEpochMs = reading.measuredAtEpochMs,
                zoneOffsetSeconds = ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(reading.measuredAtEpochMs)).totalSeconds,
                weightKg = reading.weightKg,
                impedanceOhms = reading.impedanceOhms,
                heartRateBpm = reading.heartRateBpm,
                composition = composition.toDomain(),
            )
        },
        reportError = { error -> Log.e("WeightTracker", "App operation failed", error) },
    )
}
