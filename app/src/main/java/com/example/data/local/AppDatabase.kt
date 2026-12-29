package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BootLogEntry
import com.example.data.model.EnvironmentProfile
import com.example.data.model.RootfsImage

@Database(
    entities = [EnvironmentProfile::class, RootfsImage::class, BootLogEntry::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun environmentDao(): EnvironmentDao
    abstract fun rootfsImageDao(): RootfsImageDao
    abstract fun bootLogDao(): BootLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "udroid_local.db"
                ).build().also { INSTANCE = it }
            }
    }
}
