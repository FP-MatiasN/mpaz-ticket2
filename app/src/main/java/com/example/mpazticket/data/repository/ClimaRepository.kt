package com.example.mpazticket.data.repository

import com.example.mpazticket.data.remote.ApiConfig
import com.example.mpazticket.data.remote.ClimaApi
import com.example.mpazticket.model.Clima
import com.example.mpazticket.model.consejoMantencion
import com.example.mpazticket.model.describirClima

// REPOSITORY de la API externa: convierte la respuesta de Open-Meteo en un objeto Clima simple
class ClimaRepository(private val api: ClimaApi) {

    suspend fun actual(): Resultado<Clima> {
        return when (val r = llamar { api.actual(ApiConfig.LATITUD, ApiConfig.LONGITUD) }) {
            is Resultado.Error -> r
            is Resultado.Ok -> {
                val actual = r.dato.current
                val temperatura = actual?.temperatura
                if (actual == null || temperatura == null) {
                    Resultado.Error("No se pudo leer el clima.")
                } else {
                    val codigo = actual.codigo ?: -1
                    val lluvia = actual.precipitacion ?: 0.0
                    Resultado.Ok(Clima(temperatura, lluvia, describirClima(codigo), consejoMantencion(codigo, lluvia)))
                }
            }
        }
    }
}
