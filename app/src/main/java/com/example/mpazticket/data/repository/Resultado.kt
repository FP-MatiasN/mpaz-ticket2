package com.example.mpazticket.data.repository

import com.example.mpazticket.data.remote.ApiError
import com.google.gson.Gson
import java.io.IOException
import retrofit2.Response

// resultado de una llamada a un servicio: o salio bien (Ok) o trae un mensaje de error en español
sealed class Resultado<out T> {
    data class Ok<T>(val dato: T) : Resultado<T>()
    data class Error(val mensaje: String) : Resultado<Nothing>()
}

const val MENSAJE_SIN_CONEXION = "No hay conexión con el servidor. Revisa tu internet e inténtalo de nuevo."

// ejecuta una llamada Retrofit y la convierte en Resultado, manejando los errores en un solo lugar
@Suppress("UNCHECKED_CAST")
suspend fun <T> llamar(block: suspend () -> Response<T>): Resultado<T> {
    return try {
        val respuesta = block()
        if (respuesta.isSuccessful) {
            Resultado.Ok(respuesta.body() as T)
        } else {
            Resultado.Error(leerError(respuesta))
        }
    } catch (e: IOException) {
        Resultado.Error(MENSAJE_SIN_CONEXION) // sin internet o servidor dormido que no alcanzo a responder
    } catch (e: Exception) {
        Resultado.Error("Ocurrió un error inesperado. Inténtalo de nuevo.")
    }
}

// los microservicios responden los errores como {"message": "..."}
private fun leerError(respuesta: Response<*>): String {
    val texto = try {
        respuesta.errorBody()?.string()
    } catch (e: Exception) {
        null
    }
    val mensaje = try {
        Gson().fromJson(texto, ApiError::class.java)?.message
    } catch (e: Exception) {
        null
    }
    return if (!mensaje.isNullOrBlank()) mensaje else "Error del servidor (código ${respuesta.code()})."
}
