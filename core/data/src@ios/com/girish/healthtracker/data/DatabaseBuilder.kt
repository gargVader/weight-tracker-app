package com.girish.healthtracker.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSHomeDirectory

fun createDatabase(): AppDatabase =
    Room.databaseBuilder<AppDatabase>(name = NSHomeDirectory() + "/Documents/health-tracker.db")
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.Default)
        .build()
