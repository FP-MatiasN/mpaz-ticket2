package com.example.mpazticket.data.remote

import com.google.gson.annotations.SerializedName

// ---------- lo que se ENVIA a los microservicios ----------

data class RegisterRequest(val name: String, val email: String, val role: String, val password: String)

data class LoginRequest(val email: String, val password: String)

data class ProfileRequest(val email: String, val name: String, val password: String?)

data class NewTicketRequest(
    val owner: String,
    val ownerName: String,
    val category: String,
    val location: String,
    val description: String,
    val priority: String,
    val attachmentName: String,
    val attachmentUri: String,
    val attachmentType: String,
    // ---- datos de la reserva ----
    val space: String = "",
    val room: Int? = null,
    val reservationDate: String = "", // AAAA-MM-DD
    val moduleNumber: Int = 0
)

data class TicketUpdateRequest(val status: String, val comment: String)

// error que devuelven los microservicios: {"message": "..."}
data class ApiError(val message: String? = null)

// ---------- respuesta de la API externa (Open-Meteo) ----------

data class ClimaResponse(val current: ClimaActual? = null)

data class ClimaActual(
    @SerializedName("temperature_2m") val temperatura: Double? = null,
    @SerializedName("precipitation") val precipitacion: Double? = null,
    @SerializedName("weather_code") val codigo: Int? = null
)
