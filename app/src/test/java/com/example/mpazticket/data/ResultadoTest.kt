package com.example.mpazticket.data

import com.example.mpazticket.data.repository.MENSAJE_SIN_CONEXION
import com.example.mpazticket.data.repository.Resultado
import com.example.mpazticket.data.repository.llamar
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

// prueba la funcion llamar(): convierte cualquier respuesta de Retrofit en Resultado
// (aqui no hay internet: las respuestas se fabrican con Response.success / Response.error)
class ResultadoTest {

    private fun json(texto: String) = texto.toResponseBody("application/json".toMediaType())

    @Test
    fun `respuesta exitosa devuelve Ok con el dato`() = runTest {
        val r = llamar { Response.success("hola") }
        assertEquals(Resultado.Ok("hola"), r)
    }

    @Test
    fun `error del servidor usa el mensaje que viene en el json`() = runTest {
        val r = llamar<String> { Response.error(409, json("""{"message":"Ese correo ya está registrado."}""")) }
        assertEquals(Resultado.Error("Ese correo ya está registrado."), r)
    }

    @Test
    fun `error sin json usa un mensaje con el codigo`() = runTest {
        val r = llamar<String> { Response.error(500, json("fallo")) }
        assertEquals(Resultado.Error("Error del servidor (código 500)."), r)
    }

    @Test
    fun `sin internet devuelve el mensaje de conexion`() = runTest {
        val r = llamar<String> { throw IOException("sin red") }
        assertEquals(Resultado.Error(MENSAJE_SIN_CONEXION), r)
    }

    @Test
    fun `un error inesperado devuelve un mensaje generico`() = runTest {
        val r = llamar<String> { throw IllegalStateException("bug") }
        assertEquals(Resultado.Error("Ocurrió un error inesperado. Inténtalo de nuevo."), r)
    }
}
