package com.equipo.ecoreporte.reportes.repositories

import android.util.Log
import com.equipo.ecoreporte.clima.entities.ClimaResponse
import com.equipo.ecoreporte.clima.services.ClimaApiService
import com.equipo.ecoreporte.reportes.entities.Reporte
import com.equipo.ecoreporte.reportes.entities.ReporteEntity
import com.equipo.ecoreporte.reportes.services.ReporteApiService
import com.equipo.ecoreporte.reportes.services.ReporteDao
import java.util.UUID

data class ResultadoReportes(
    val reportes: List<Reporte>,
    val enModoOffline: Boolean
)

/**
 * Coordina la lectura y escritura de reportes entre la API en la nube y la caché
 * local en Room, soportando creación y sincronización diferida sin conexión.
 */
class ReporteRepository(
    private val apiService: ReporteApiService,
    private val climaService: ClimaApiService,
    private val reporteDao: ReporteDao
) {
    suspend fun obtenerClimaActual(latitud: Double = 25.5428, longitud: Double = -103.4068): ClimaResponse? {
        return try {
            climaService.obtenerClimaActual(latitud, longitud)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Sincroniza primero los reportes pendientes creados offline y luego refresca
     * la caché local con los registros actuales del servidor.
     */
    suspend fun obtenerReportesConOffline(): ResultadoReportes {
        return try {
            // 1. Intentar sincronizar reportes creados sin conexión
            val pendientes = reporteDao.obtenerPendientes()
            for (pendiente in pendientes) {
                try {
                    val payload = pendiente.toDomain().paraEnvioCloud(fallbackId = pendiente.id)
                    val creadoEnNube = apiService.crearReporte(payload)
                    // Reemplaza el registro local temporal por el documento ya persistido en la nube
                    reporteDao.eliminarPorId(pendiente.id)
                    reporteDao.insertar(creadoEnNube.toEntity(sincronizado = true))
                } catch (e: Exception) {
                    Log.e("EcoReporteSync", "Error al sincronizar pendiente id=${pendiente.id}", e)
                    // Si un pendiente falla, continúa con los siguientes para no bloquear el lote
                    continue
                }
            }

            // 2. Obtener lista actualizada de la nube
            val remotos = apiService.obtenerReportes()
            reporteDao.limpiarSincronizados()
            reporteDao.insertarTodos(remotos.map { it.toEntity(sincronizado = true) })

            val todosActualizados = reporteDao.obtenerTodos().map { it.toDomain() }
            ResultadoReportes(reportes = todosActualizados, enModoOffline = false)
        } catch (e: Exception) {
            Log.e("EcoReporteSync", "Error al sincronizar/obtener reportes", e)
            // Ante falta de red o fallo del backend, sirve lo almacenado en Room
            val locales = reporteDao.obtenerTodos().map { it.toDomain() }
            ResultadoReportes(reportes = locales, enModoOffline = true)
        }
    }

    /**
     * Intenta registrar el reporte directamente en la API; si no hay conexión,
     * lo guarda en Room con id temporal "local_..." y sincronizado = false.
     */
    suspend fun crearReporte(reporte: Reporte): Pair<Reporte, Boolean> {
        val clientIdAsegurado = reporte.clientId
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "reporte-${UUID.randomUUID()}"

        val reporteConClientId = reporte.copy(clientId = clientIdAsegurado)

        return try {
            // Se envía id = null para que MongoDB genere su _id y conserve el clientId del cliente
            val creado = apiService.crearReporte(reporteConClientId.copy(id = null))
            val entidadGuardada = creado.copy(
                clientId = creado.clientId ?: clientIdAsegurado
            ).toEntity(sincronizado = true)
            reporteDao.insertar(entidadGuardada)
            creado.copy(clientId = entidadGuardada.clientId) to false
        } catch (e: Exception) {
            val idLocal = reporte.id?.takeIf { it.isNotBlank() } ?: "local_${UUID.randomUUID()}"
            val reporteOffline = reporteConClientId.copy(id = idLocal)
            reporteDao.insertar(reporteOffline.toEntity(sincronizado = false))
            reporteOffline to true
        }
    }

    suspend fun eliminarReporte(id: String): Boolean {
        return try {
            // Los registros "local_" aún no existen en la nube
            if (!id.startsWith("local_")) {
                apiService.eliminarReporte(id)
            }
            reporteDao.eliminarPorId(id)
            true
        } catch (e: Exception) {
            reporteDao.eliminarPorId(id)
            false
        }
    }
}

/**
 * Prepara el reporte para enviarlo a la API garantizando un clientId no vacío
 * y limpiando el id local/previo para evitar conflictos de identificador.
 */
private fun Reporte.paraEnvioCloud(fallbackId: String? = null): Reporte {
    val resolvedClientId = clientId
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: fallbackId?.trim()?.takeIf { it.isNotEmpty() }
        ?: "reporte-${UUID.randomUUID()}"

    return copy(
        id = null,
        clientId = resolvedClientId
    )
}

/**
 * Convierte un Reporte de dominio a entidad de Room asegurando que tanto id
 * como clientId tengan un valor válido incluso en registros antiguos sin clientId.
 */
private fun Reporte.toEntity(sincronizado: Boolean): ReporteEntity {
    val resolvedClientId = clientId
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: id?.trim()?.takeIf { it.isNotEmpty() }
        ?: "reporte-${UUID.randomUUID()}"

    return ReporteEntity(
        id = id ?: "local_${UUID.randomUUID()}",
        clientId = resolvedClientId,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        ubicacion = ubicacion,
        estado = estado,
        fecha = fecha,
        sincronizado = sincronizado
    )
}

private fun ReporteEntity.toDomain() = Reporte(
    id = id,
    clientId = clientId,
    titulo = titulo,
    descripcion = descripcion,
    categoria = categoria,
    ubicacion = ubicacion,
    estado = estado,
    fecha = fecha
)