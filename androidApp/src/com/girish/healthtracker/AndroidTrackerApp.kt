package com.girish.healthtracker

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.healthtracker.domain.HealthAvailability
import com.girish.healthtracker.platform.AndroidScaleScanner
import com.girish.healthtracker.platform.AndroidWeightHealthStore

@Composable
fun AndroidTrackerApp(dependencies: TrackerDependencies) {
    val context = LocalContext.current
    val models = trackerViewModels(dependencies)
    val scale by models.scale.uiState.collectAsStateWithLifecycle()
    LifecycleStartEffect(models.app) {
        models.app.onForeground()
        models.scale.onForeground()
        models.settings.refresh()
        onStopOrDispose {
            models.scale.onBackground()
            models.app.onBackground()
        }
    }
    val bluetoothLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        models.scale.onPermissionResult(AndroidScaleScanner.requiredPermissions().all { result[it] == true })
    }
    LaunchedEffect(scale.requestBluetoothPermission) {
        if (scale.requestBluetoothPermission && models.scale.consumePermissionRequest()) {
            val permissions = AndroidScaleScanner.requiredPermissions()
            if (permissions.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
                models.scale.onPermissionResult(true)
            } else {
                bluetoothLauncher.launch(permissions)
            }
        }
    }
    val healthLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        models.settings.onPermissionResult(granted.containsAll(AndroidWeightHealthStore.weightPermissions))
    }
    TrackerApp(
        models = models,
        onScan = {
            val permissions = AndroidScaleScanner.requiredPermissions()
            if (permissions.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
                models.scale.startScanning()
            } else if (models.scale.permissionDenied) {
                context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
            } else {
                models.scale.startScanning()
            }
        },
        onAuthorize = { healthLauncher.launch(AndroidWeightHealthStore.weightPermissions) },
        onOpenHealthConnect = { availability ->
            val intent = if (availability == HealthAvailability.NEEDS_UPDATE) {
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata"))
            } else {
                Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
            }
            context.startActivity(intent)
        },
    )
}
