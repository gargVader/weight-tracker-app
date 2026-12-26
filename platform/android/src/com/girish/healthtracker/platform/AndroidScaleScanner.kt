package com.girish.healthtracker.platform

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import com.girish.healthtracker.bluetooth.Advertisement
import com.girish.healthtracker.bluetooth.ScaleScanner
import com.girish.healthtracker.bluetooth.ScanState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

class AndroidScaleScanner(context: Context) : ScaleScanner {
    private val context = context.applicationContext
    private val mutableState = MutableStateFlow<ScanState>(ScanState.Idle)
    override val state = mutableState.asStateFlow()
    private val events = Channel<Advertisement>(Channel.BUFFERED)
    override val advertisements = events.receiveAsFlow()
    private var activeScanner: BluetoothLeScanner? = null

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) = receive(result)
        override fun onBatchScanResults(results: MutableList<ScanResult>) = results.forEach(::receive)
        override fun onScanFailed(errorCode: Int) {
            activeScanner = null
            mutableState.value = ScanState.Failed("Bluetooth scan failed (code $errorCode). Tap Start weighing to retry.")
        }
    }

    private fun receive(result: ScanResult) {
        if (activeScanner == null) return
        val manufacturerData = result.scanRecord?.manufacturerSpecificData ?: return
        for (index in 0 until manufacturerData.size()) {
            val sent = events.trySend(
                Advertisement(
                    manufacturerData.keyAt(index),
                    manufacturerData.valueAt(index).copyOf(),
                    System.currentTimeMillis(),
                ),
            )
            if (sent.isFailure) {
                stop()
                mutableState.value = ScanState.Failed("Measurement processing could not keep up. Tap Start weighing to retry.")
                return
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun start() {
        if (activeScanner != null) return
        if (requiredPermissions().any { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            mutableState.value = ScanState.PermissionRequired
            return
        }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null) {
            mutableState.value = ScanState.Unsupported
            return
        }
        if (!adapter.isEnabled) {
            mutableState.value = ScanState.BluetoothDisabled
            return
        }
        if (Build.VERSION.SDK_INT < 31 &&
            !context.getSystemService(LocationManager::class.java).isLocationEnabled
        ) {
            mutableState.value = ScanState.LocationDisabled
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            mutableState.value = ScanState.Failed("Bluetooth scanner is unavailable. Try enabling Bluetooth again.")
            return
        }
        try {
            activeScanner = scanner
            scanner.startScan(
                null,
                ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                callback,
            )
            mutableState.value = ScanState.Scanning
        } catch (exception: SecurityException) {
            activeScanner = null
            mutableState.value = ScanState.PermissionRequired
        } catch (exception: IllegalStateException) {
            activeScanner = null
            mutableState.value = ScanState.Failed(exception.message ?: "Bluetooth scan could not start.")
        }
    }

    @SuppressLint("MissingPermission")
    override fun stop() {
        val scanner = activeScanner
        activeScanner = null
        try {
            scanner?.stopScan(callback)
            mutableState.value = ScanState.Idle
        } catch (exception: SecurityException) {
            mutableState.value = ScanState.PermissionRequired
        } catch (exception: IllegalStateException) {
            mutableState.value = ScanState.Failed(exception.message ?: "Bluetooth scan could not stop.")
        }
        while (events.tryReceive().isSuccess) {
            // Discard advertisements from the previous foreground session.
        }
    }

    companion object {
        fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= 31) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }
}
