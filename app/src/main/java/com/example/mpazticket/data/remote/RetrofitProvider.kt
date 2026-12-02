package com.example.mpazticket.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// crea los clientes Retrofit una sola vez.
// los timeouts son largos (60 s) porque Render (plan gratis) duerme el servicio
// y la primera llamada puede tardar hasta 1 minuto en despertarlo.
object RetrofitProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun build(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create()) // convierte JSON <-> objetos Kotlin
        .build()

    val usuarios: UsuariosApi by lazy { build(ApiConfig.USUARIOS_URL).create(UsuariosApi::class.java) }
    val tickets: TicketsApi by lazy { build(ApiConfig.TICKETS_URL).create(TicketsApi::class.java) }
    val clima: ClimaApi by lazy { build(ApiConfig.CLIMA_URL).create(ClimaApi::class.java) }
}
