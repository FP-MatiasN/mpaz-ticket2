package com.example.mpazticket.data

import com.example.mpazticket.data.remote.ClimaActual
import com.example.mpazticket.data.remote.ClimaApi
import com.example.mpazticket.data.remote.ClimaResponse
import com.example.mpazticket.data.repository.ClimaRepository
import com.example.mpazticket.data.repository.MENSAJE_SIN_CONEXION
import com.example.mpazticket.data.repository.Resultado
import com.example.mpazticket.model.Clima
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

// prueba el consumo de la API externa (Open-Meteo) con la respuesta simulada
class ClimaRepositoryTest {

    private val api = mockk<ClimaApi>()
    private val repo = ClimaRepository(api)

    @Test
    fun `dia sin lluvia devuelve el clima con consejo para revisar el exterior`() = runTest {
        coEvery { api.actual(any(), any(), any(), any()) } returns
            Response.success(ClimaResponse(ClimaActual(18.5, 0.0, 1)))

        val r = repo.actual()

        assertEquals(
            Resultado.Ok(Clima(18.5, 0.0, "Parcialmente nublado", "Buen día para revisar el exterior de la escuela.")),
            r
        )
    }

    @Test
    fun `dia con lluvia avisa de revisar goteras`() = runTest {
        coEvery { api.actual(any(), any(), any(), any()) } returns
            Response.success(ClimaResponse(ClimaActual(12.0, 2.5, 61)))

        val r = repo.actual()

        assertEquals(
            Resultado.Ok(Clima(12.0, 2.5, "Lluvia", "Hay lluvia: revisa goteras y filtraciones.")),
            r
        )
    }

    @Test
    fun `respuesta sin datos actuales devuelve error`() = runTest {
        coEvery { api.actual(any(), any(), any(), any()) } returns Response.success(ClimaResponse(null))

        val r = repo.actual()

        assertEquals(Resultado.Error("No se pudo leer el clima."), r)
    }

    @Test
    fun `sin internet devuelve el mensaje de conexion`() = runTest {
        coEvery { api.actual(any(), any(), any(), any()) } throws IOException("sin red")

        val r = repo.actual()

        assertEquals(Resultado.Error(MENSAJE_SIN_CONEXION), r)
    }
}
