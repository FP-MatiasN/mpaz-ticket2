package com.example.mpazticket.data

import com.example.mpazticket.data.remote.LoginRequest
import com.example.mpazticket.data.remote.ProfileRequest
import com.example.mpazticket.data.remote.RegisterRequest
import com.example.mpazticket.data.remote.UsuariosApi
import com.example.mpazticket.data.repository.AuthRepository
import com.example.mpazticket.data.repository.Resultado
import com.example.mpazticket.model.User
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

// MOCKK: el servicio UsuariosApi se "simula", asi se prueba el repositorio sin internet ni servidor
class AuthRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val repo = AuthRepository(api)
    private val ana = User("ana@escuela.cl", "Ana", "Funcionario")

    @Test
    fun `login limpia el correo y devuelve el usuario`() = runTest {
        coEvery { api.login(LoginRequest("ana@escuela.cl", "123456")) } returns Response.success(ana)

        val r = repo.login("  ANA@escuela.cl ", "123456")

        assertEquals(Resultado.Ok(ana), r)
        coVerify(exactly = 1) { api.login(LoginRequest("ana@escuela.cl", "123456")) }
    }

    @Test
    fun `login con clave incorrecta devuelve el mensaje del servidor`() = runTest {
        val body = """{"message":"Correo o contraseña incorrectos."}""".toResponseBody("application/json".toMediaType())
        coEvery { api.login(any()) } returns Response.error(401, body)

        val r = repo.login("ana@escuela.cl", "mala")

        assertEquals(Resultado.Error("Correo o contraseña incorrectos."), r)
    }

    @Test
    fun `register envia los datos limpios`() = runTest {
        coEvery { api.register(any()) } returns Response.success(ana)

        val r = repo.register("  Ana  ", " Ana@Escuela.cl", "Funcionario", "123456")

        assertEquals(Resultado.Ok(ana), r)
        coVerify { api.register(RegisterRequest("Ana", "ana@escuela.cl", "Funcionario", "123456")) }
    }

    @Test
    fun `updateProfile sin clave nueva envia password nula`() = runTest {
        coEvery { api.updateProfile(any()) } returns Response.success(ana.copy(name = "Ana P"))

        val r = repo.updateProfile("ana@escuela.cl", " Ana P ", "")

        assertEquals(Resultado.Ok(ana.copy(name = "Ana P")), r)
        coVerify { api.updateProfile(ProfileRequest("ana@escuela.cl", "Ana P", null)) }
    }

    @Test
    fun `updateProfile con clave nueva la envia`() = runTest {
        coEvery { api.updateProfile(any()) } returns Response.success(ana)

        repo.updateProfile("ana@escuela.cl", "Ana", "nueva123")

        coVerify { api.updateProfile(ProfileRequest("ana@escuela.cl", "Ana", "nueva123")) }
    }
}
