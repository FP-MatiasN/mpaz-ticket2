package com.example.mpazticket.ui.screens

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mpazticket.model.roles
import com.example.mpazticket.ui.AppViewModel
import com.example.mpazticket.ui.components.AppTextField
import com.example.mpazticket.ui.components.AuthLayout
import com.example.mpazticket.ui.components.DropdownField
import com.example.mpazticket.ui.components.PasswordField

// pantalla de bienvenida (antes de iniciar sesion), con fondo degradado y animaciones
@Composable
fun WelcomeScreen(onLogin: () -> Unit, onRegister: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    // ANIMACION: el icono late suavemente de forma infinita
    val pulse = rememberInfiniteTransition(label = "latido")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "escala"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 3 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Build,
                        contentDescription = null,
                        modifier = Modifier
                            .size(96.dp)
                            .scale(scale),
                        tint = Color.White
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "MPAZ Ticket",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Reporta y sigue los problemas de mantención de la escuela",
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(36.dp))
                    Button(
                        onClick = onLogin,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("Iniciar sesión")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRegister,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Crear cuenta")
                    }
                }
            }
        }
    }
}

// INICIO DE SESION: valida el formulario y luego pide al ViewModel que compruebe los datos
@Composable
fun LoginScreen(vm: AppViewModel, onBack: () -> Unit, onGoRegister: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf("") }

    AuthLayout(title = "Iniciar sesión", onBack = onBack) {
        AppTextField(
            value = email,
            onChange = { email = it; emailError = null; formError = "" },
            label = "Correo electrónico",
            error = emailError,
            keyboardType = KeyboardType.Email
        )
        PasswordField(
            value = password,
            onChange = { password = it; passwordError = null; formError = "" },
            label = "Contraseña",
            error = passwordError
        )
        if (formError.isNotBlank()) {
            Text(formError, color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = {
                // validaciones del formulario
                emailError = if (Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) null else "Ingresa un correo válido"
                passwordError = if (password.isBlank()) "Ingresa tu contraseña" else null
                if (emailError == null && passwordError == null) {
                    // la comprobacion la hace el microservicio de usuarios (ver AppViewModel.login)
                    vm.login(email, password) { error -> formError = error ?: "" }
                }
            },
            enabled = !vm.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ingresar")
        }
        ServerWaitHint(vm.loading)
        TextButton(onClick = onGoRegister) {
            Text("¿No tienes cuenta? Regístrate")
        }
    }
}

// REGISTRO: valida los campos y luego llama a vm.register(), que lo guarda en la base de datos
@Composable
fun RegisterScreen(vm: AppViewModel, onBack: () -> Unit, onGoLogin: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(roles.first()) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf("") }

    AuthLayout(title = "Crear cuenta", onBack = onBack) {
        AppTextField(name, { name = it; nameError = null }, "Nombre completo", nameError)
        AppTextField(
            email,
            { email = it; emailError = null },
            "Correo electrónico",
            emailError,
            KeyboardType.Email
        )
        DropdownField("Rol", roles, role) { role = it }
        PasswordField(password, { password = it; passwordError = null }, "Contraseña (mínimo 6)", passwordError)
        PasswordField(confirm, { confirm = it; confirmError = null }, "Repetir contraseña", confirmError)
        Button(
            onClick = {
                // validaciones del formulario
                nameError = if (name.isBlank()) "Ingresa tu nombre" else null
                emailError = if (Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) null else "Ingresa un correo válido"
                passwordError = if (password.length < 6) "Debe tener al menos 6 caracteres" else null
                confirmError = if (confirm != password) "Las contraseñas no coinciden" else null
                val hasErrors = listOf(nameError, emailError, passwordError, confirmError).any { it != null }
                if (!hasErrors) {
                    // si todo esta bien, se envia al microservicio que lo guarda en la base de datos
                    // (ver AppViewModel.register)
                    vm.register(name, email, role, password) { error -> formError = error ?: "" }
                }
            },
            enabled = !vm.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrarme")
        }
        if (formError.isNotBlank()) {
            Text(formError, color = MaterialTheme.colorScheme.error)
        }
        ServerWaitHint(vm.loading)
        TextButton(onClick = onGoLogin) {
            Text("Ya tengo cuenta")
        }
    }
}

// barra de carga + aviso mientras se espera al servidor (Render plan gratis puede tardar en despertar)
@Composable
fun ServerWaitHint(loading: Boolean) {
    if (loading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Text(
            "Conectando con el servidor… la primera vez puede tardar hasta 1 minuto.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
