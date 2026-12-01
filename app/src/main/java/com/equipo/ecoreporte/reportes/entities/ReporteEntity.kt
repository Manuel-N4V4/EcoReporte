package com.equipo.ecoreporte.reportes.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad de Room que representa un reporte guardado localmente en `reportes_cache`.
 */
@Entity(tableName = "reportes_cache")
data class ReporteEntity(
    // ID de MongoDB cuando está sincronizado, o identificador temporal "local_..." si se creó offline
    @PrimaryKey val id: String,
    // Identificador único generado en cliente para deduplicar al sincronizar con la nube
    val clientId: String? = null,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val ubicacion: String,
    // Estado del reporte en el flujo de atención (por defecto "Pendiente")
    val estado: String = "Pendiente",
    val fecha: String,
    // Indica si el registro ya existe en el backend (true) o está pendiente de subir (false)
    val sincronizado: Boolean = true
)