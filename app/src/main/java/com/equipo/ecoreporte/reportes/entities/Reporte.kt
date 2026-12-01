package com.equipo.ecoreporte.reportes.entities

import com.google.gson.annotations.SerializedName

/**
 * Modelo de dominio compartido entre la UI, Room y el contrato JSON de la API REST.
 */
data class Reporte(
    // Identificador asignado por MongoDB en la nube; es null en reportes creados offline
    @SerializedName("_id")
    val id: String? = null,
    // Identificador único generado en cliente para deduplicar y rastrear sincronizaciones
    val clientId: String? = null,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val ubicacion: String,
    val estado: String = "Pendiente",
    @SerializedName("createdAt")
    val fecha: String = "2026-11-30"
)