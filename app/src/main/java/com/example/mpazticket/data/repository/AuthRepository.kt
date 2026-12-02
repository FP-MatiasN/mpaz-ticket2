package com.example.mpazticket.data.repository

import com.example.mpazticket.data.remote.LoginRequest
import com.example.mpazticket.data.remote.ProfileRequest
import com.example.mpazticket.data.remote.RegisterRequest
import com.example.mpazticket.data.remote.UsuariosApi
import com.example.mpazticket.model.User

// REPOSITORY: unico punto de acceso a los datos de usuarios.
// el ViewModel no sabe de Retrofit: solo le pide cosas a este repositorio.
class AuthRepository(private val api: UsuariosApi) {

    suspend fun register(name: String, email: String, role: String, password: String): Resultado<User> =
        llamar { api.register(RegisterRequest(name.trim(), email.trim().lowercase(), role, password)) }

    suspend fun login(email: String, password: String): Resultado<User> =
        llamar { api.login(LoginRequest(email.trim().lowercase(), password)) }

    // si newPassword viene vacia, el servidor no cambia la clave
    suspend fun updateProfile(email: String, name: String, newPassword: String): Resultado<User> =
        llamar { api.updateProfile(ProfileRequest(email, name.trim(), newPassword.ifBlank { null })) }
}
