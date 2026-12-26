package com.girish.healthtracker.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.girish.healthtracker.domain.BodyCompositionSex
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.ExportStatus
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomRepositoriesTest {
    @Test
    fun missingExportStatusUpdateFails() = runTest {
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        try {
            val error = assertFailsWith<IllegalStateException> {
                RoomMeasurementRepository(db).setExportStatus("missing", ExportStatus.WRITTEN)
            }
            assertEquals("No export row for measurement: missing", error.message)
        } finally {
            db.close()
        }
    }

    @Test
    fun historyAndPendingExportsHaveStableOrdering() = runTest {
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        try {
            val repo = RoomMeasurementRepository(db)
            val readings = listOf(
                Measurement("b", 200, null, 70.0, null, null),
                Measurement("old", 100, null, 71.0, null, null),
                Measurement("a", 200, null, 72.0, null, null),
                Measurement("written", 300, null, 73.0, null, null),
            )
            readings.forEach { repo.saveWithPendingExport(it) }
            repo.setExportStatus("old", ExportStatus.NEEDS_PERMISSION)
            repo.setExportStatus("b", ExportStatus.RETRYABLE_FAILURE)
            repo.setExportStatus("written", ExportStatus.WRITTEN)

            assertEquals(listOf("written", "a", "b", "old"), repo.observeAll().first().map { it.id })
            assertEquals(listOf("old", "a", "b"), repo.pendingExports().map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun outboxAndRecalculationPreserveRawData() = runTest {
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        try {
            val measurements = RoomMeasurementRepository(db)
            val profiles = RoomProfileRepository(db)
            val reading = Measurement("id", 100, 3600, 75.0, 500.0, 70)
            measurements.saveWithPendingExport(reading)
            assertEquals(reading, measurements.observeAll().first().single())
            assertEquals(ExportStatus.PENDING, measurements.observeExports().first()["id"])
            assertEquals(listOf(reading), measurements.pendingExports())

            val profile = Profile(175, 1990, 5, BodyCompositionSex.MALE, 200)
            profiles.saveWithRecalculatedMeasurements(profile, listOf(reading.copy(weightKg = 999.0, composition = Composition(bmi = 24.5))))
            assertEquals(profile, profiles.observe().first())
            assertEquals(reading.copy(composition = Composition(bmi = 24.5)), measurements.observeAll().first().single())
            assertEquals(ExportStatus.PENDING, measurements.observeExports().first()["id"])

            measurements.updateCompositions(listOf(reading))
            assertNull(measurements.observeAll().first().single().composition)
            measurements.setExportStatus("id", ExportStatus.WRITTEN)
            assertTrue(measurements.pendingExports().isEmpty())
            assertFails { measurements.saveWithPendingExport(reading) }
            assertEquals(ExportStatus.WRITTEN, measurements.observeExports().first()["id"])
        } finally {
            db.close()
        }
    }
}
