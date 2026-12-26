package com.girish.healthtracker.platform

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.domain.HealthStoreAccessException
import com.girish.healthtracker.domain.Measurement
import com.girish.healthtracker.domain.WeightHealthStore
import com.girish.healthtracker.domain.WeightWriteResult
import java.io.IOException
import java.time.Instant
import java.time.ZoneOffset

class AndroidWeightHealthStore(context: Context) : WeightHealthStore {
    private val context = context.applicationContext
    private val client: HealthConnectClient
        get() = HealthConnectClient.getOrCreate(context)

    override suspend fun availability(): HealthAvailability = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> HealthAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthAvailability.NEEDS_UPDATE
        else -> HealthAvailability.UNAVAILABLE
    }

    override suspend fun hasWritePermission(): Boolean = try {
        availability() == HealthAvailability.AVAILABLE &&
            client.permissionController.getGrantedPermissions().containsAll(weightPermissions)
    } catch (exception: SecurityException) {
        false
    } catch (exception: IOException) {
        throw HealthStoreAccessException(exception.message ?: "Health Connect permission check failed.")
    } catch (exception: RemoteException) {
        throw HealthStoreAccessException(exception.message ?: "Health Connect connection failed.")
    } catch (exception: IllegalStateException) {
        throw HealthStoreAccessException(exception.message ?: "Health Connect is not ready.")
    }

    override suspend fun writeWeight(measurement: Measurement): WeightWriteResult {
        return try {
            if (availability() != HealthAvailability.AVAILABLE) {
                WeightWriteResult.Failed("Health Connect is unavailable or needs an update.")
            } else if (!hasWritePermission()) {
                WeightWriteResult.NeedsPermission
            } else {
                client.insertRecords(listOf(weightRecord(measurement)))
                WeightWriteResult.Written
            }
        } catch (exception: SecurityException) {
            WeightWriteResult.NeedsPermission
        } catch (exception: IOException) {
            WeightWriteResult.Failed(exception.message ?: "Health Connect storage failed. Retry later.")
        } catch (exception: RemoteException) {
            WeightWriteResult.Failed(exception.message ?: "Health Connect connection failed. Retry later.")
        } catch (exception: IllegalStateException) {
            WeightWriteResult.Failed(exception.message ?: "Health Connect is not ready. Retry later.")
        } catch (exception: HealthStoreAccessException) {
            WeightWriteResult.Failed(exception.message ?: "Health Connect access failed. Retry later.")
        }
    }

    companion object {
        val weightPermissions: Set<String> = setOf(HealthPermission.getWritePermission(WeightRecord::class))

        fun weightRecord(measurement: Measurement): WeightRecord = WeightRecord(
            time = Instant.ofEpochMilli(measurement.measuredAtEpochMs),
            zoneOffset = measurement.zoneOffsetSeconds?.let(ZoneOffset::ofTotalSeconds),
            weight = Mass.kilograms(measurement.weightKg),
            metadata = Metadata.autoRecorded(
                clientRecordId = "cm3hm-weight-${measurement.id}",
                clientRecordVersion = 1,
                device = Device(manufacturer = "CM3-HM", model = "CM3-HM", type = Device.TYPE_SCALE),
            ),
        )
    }
}
