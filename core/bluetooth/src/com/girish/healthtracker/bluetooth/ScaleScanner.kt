package com.girish.healthtracker.bluetooth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class Advertisement(
    val companyId: Int,
    val manufacturerData: ByteArray,
    val receivedAtEpochMs: Long,
)

sealed interface ScanState {
    data object Idle : ScanState
    data object Scanning : ScanState
    data object PermissionRequired : ScanState
    data object BluetoothDisabled : ScanState
    data object LocationDisabled : ScanState
    data object Unsupported : ScanState
    data class Failed(val message: String) : ScanState
}

interface ScaleScanner {
    val state: StateFlow<ScanState>
    val advertisements: Flow<Advertisement>
    fun start()
    fun stop()
}
