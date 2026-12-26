package com.girish.healthtracker.platform

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.WeightRecord
import com.girish.healthtracker.domain.Composition
import com.girish.healthtracker.domain.Measurement
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightRecordTest {
    @Test
    fun exportsOnlyWeightAndReusesIdentityOnRetry() {
        val measurement = Measurement(
            "reading-1", 1_700_000_000_000, 19_800, 70.25, 500.0, 80,
            Composition(bodyFatPct = 21.5, waterPct = 54.0),
        )
        val first = AndroidWeightHealthStore.weightRecord(measurement)
        val retry = AndroidWeightHealthStore.weightRecord(measurement)
        assertEquals(70.25, first.weight.inKilograms, 0.0)
        assertEquals(Instant.ofEpochMilli(measurement.measuredAtEpochMs), first.time)
        assertEquals(ZoneOffset.ofTotalSeconds(19_800), first.zoneOffset)
        assertEquals("cm3hm-weight-reading-1", first.metadata.clientRecordId)
        assertEquals(first.metadata.clientRecordId, retry.metadata.clientRecordId)
        assertEquals(first.metadata.clientRecordVersion, retry.metadata.clientRecordVersion)
        assertEquals(
            setOf(HealthPermission.getWritePermission(WeightRecord::class)),
            AndroidWeightHealthStore.weightPermissions,
        )
    }
}
