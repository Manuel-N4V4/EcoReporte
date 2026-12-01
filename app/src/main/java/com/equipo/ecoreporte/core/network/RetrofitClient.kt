package com.equipo.ecoreporte.core.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Proveedor centralizado de instancias de Retrofit para el backend en la nube
 * y el servicio externo de clima.
 */
object RetrofitClient {
    // IPv4 local anterior; se conserva como referencia de configuración previa
    // private const val CLOUD_BASE_URL = "http://192.168.1.83:3000/api/"

    // URL base activa del backend en la red local actual y puerto expuesto por Express
    private const val CLOUD_BASE_URL = "http://10.29.4.49:3000/api/"
    private const val CLIMA_BASE_URL = "https://api.open-meteo.com/"

    val cloudRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(CLOUD_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val climaRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(CLIMA_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}