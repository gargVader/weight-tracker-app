package com.girish.healthtracker.domain

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class HealthAvailability { AVAILABLE, UNAVAILABLE, NEEDS_UPDATE }

sealed interface WeightWriteResult {
    data object Written : WeightWriteResult
    data object NeedsPermission : WeightWriteResult
    data class Failed(val message: String) : WeightWriteResult
}

class HealthStoreAccessException(message: String) : Exception(message)

interface WeightHealthStore {
    suspend fun availability(): HealthAvailability
    suspend fun hasWritePermission(): Boolean
    suspend fun writeWeight(measurement: Measurement): WeightWriteResult
}

data class ExportSummary(val results: Map<String, WeightWriteResult>)

/** Call only after the measurement and its pending outbox row have been saved. */
class WeightExportCoordinator(
    private val repository: MeasurementRepository,
    private val store: WeightHealthStore,
) {
    private val mutex = Mutex()

    suspend fun export(measurement: Measurement): WeightWriteResult = mutex.withLock {
        val pending = repository.pendingExports().firstOrNull { it.id == measurement.id }
        if (pending != null) {
            exportPending(pending)
        } else if (repository.observeExports().first()[measurement.id] == ExportStatus.WRITTEN) {
            WeightWriteResult.Written
        } else {
            WeightWriteResult.Failed("Measurement has no export row")
        }
    }

    suspend fun retryPending(): ExportSummary = mutex.withLock {
        val results = linkedMapOf<String, WeightWriteResult>()
        for (measurement in repository.pendingExports()) {
            results[measurement.id] = exportPending(measurement)
        }
        ExportSummary(results)
    }

    private suspend fun exportPending(measurement: Measurement): WeightWriteResult {
        val result = try {
            when (val availability = store.availability()) {
                HealthAvailability.AVAILABLE ->
                    if (store.hasWritePermission()) store.writeWeight(measurement)
                    else WeightWriteResult.NeedsPermission
                else -> WeightWriteResult.Failed("Health store $availability")
            }
        } catch (error: HealthStoreAccessException) {
            WeightWriteResult.Failed(error.message ?: "Health store unavailable")
        }
        val status = when (result) {
            WeightWriteResult.Written -> ExportStatus.WRITTEN
            WeightWriteResult.NeedsPermission -> ExportStatus.NEEDS_PERMISSION
            is WeightWriteResult.Failed -> ExportStatus.RETRYABLE_FAILURE
        }
        repository.setExportStatus(measurement.id, status)
        return result
    }
}

class SaveMeasurement(
    private val repository: MeasurementRepository,
    private val coordinator: WeightExportCoordinator,
) {
    suspend fun save(measurement: Measurement): WeightWriteResult {
        val errors = measurement.validationErrors()
        require(errors.isEmpty()) { "Invalid measurement: $errors" }
        repository.saveWithPendingExport(measurement)
        return coordinator.export(measurement)
    }
}
