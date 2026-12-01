package com.equipo.ecoreporte.reportes.services

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.equipo.ecoreporte.reportes.entities.ReporteEntity

/**
 * Base de datos local de Room para la caché de reportes y cola de sincronización offline.
 * Versión 3: incorpora los campos de sincronización (`clientId`, `estado`, `sincronizado`).
 */
@Database(entities = [ReporteEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun reporteDao(): ReporteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ecoreporte_db"
                )
                    // Recrea la tabla si cambia la versión del esquema durante el desarrollo
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}