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

// true cuando el fallo es de RED (sin internet, o servidor dormido/caido con error 5xx).
// en ese caso la app sigue funcionando en modo local en vez de mostrar un error.
// los errores 4xx (datos invalidos, clave incorrecta, conflicto) NO son de red: se muestran al usuario.
fun Resultado.Error.esDeRed(): Boolean =
    mensaje == MENSAJE_SIN_CONEXION || mensaje.startsWith("Error del servidor (código 5")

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
