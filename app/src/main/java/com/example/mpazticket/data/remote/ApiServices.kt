package com.example.mpazticket.data.remote

import com.example.mpazticket.model.Ticket
import com.example.mpazticket.model.User
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// RETROFIT: cada interfaz describe los endpoints de un servicio.
// "suspend" = la llamada corre en segundo plano sin congelar la pantalla.

// microservicio de usuarios (registro, login y perfil)
interface UsuariosApi {
    @POST("api/usuarios/register")
    suspend fun register(@Body body: RegisterRequest): Response<User>

    @POST("api/usuarios/login")
    suspend fun login(@Body body: LoginRequest): Response<User>

    @PUT("api/usuarios/perfil")
    suspend fun updateProfile(@Body body: ProfileRequest): Response<User>
}

// microservicio de tickets (CRUD completo)
interface TicketsApi {
    @GET("api/tickets")
    suspend fun list(@Query("owner") owner: String? = null): Response<List<Ticket>>

    @POST("api/tickets")
    suspend fun create(@Body body: NewTicketRequest): Response<Ticket>

    @PUT("api/tickets/{id}")
    suspend fun update(@Path("id") id: Long, @Body body: TicketUpdateRequest): Response<Ticket>

    @DELETE("api/tickets/{id}")
    suspend fun delete(@Path("id") id: Long): Response<Unit>
}

// API EXTERNA (Open-Meteo, gratuita y sin clave): clima actual
interface ClimaApi {
    @GET("v1/forecast")
    suspend fun actual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") campos: String = "temperature_2m,precipitation,weather_code",
        @Query("timezone") zona: String = "auto"
    ): Response<ClimaResponse>
}
