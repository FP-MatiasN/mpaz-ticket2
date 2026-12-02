package com.example.mpazticket.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mpazticket.data.LocalStore
import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.data.remote.RetrofitProvider
import com.example.mpazticket.data.repository.AuthRepository
import com.example.mpazticket.data.repository.ClimaRepository
import com.example.mpazticket.data.repository.Resultado
import com.example.mpazticket.data.repository.TicketRepository
import com.example.mpazticket.model.Clima
import com.example.mpazticket.model.Document
import com.example.mpazticket.model.Ticket
import com.example.mpazticket.model.User
import com.example.mpazticket.model.isStaff
import kotlinx.coroutines.launch

// MVVM + GESTION DE ESTADO: aqui vive todo el estado de la app. las pantallas solo lo muestran.
// al ser mutableStateOf, cuando un valor cambia las pantallas se redibujan solas.
// las funciones que llaman a internet avisan el resultado con "onResult":
// null = salio bien, o un texto con el mensaje de error para mostrar en pantalla.
class AppViewModel(
    private val auth: AuthRepository,
    private val ticketRepo: TicketRepository,
    private val climaRepo: ClimaRepository,
    private val store: LocalStore
) : ViewModel() {

    // usuario con sesion iniciada (null si nadie ha entrado); se lee del almacenamiento local
    var currentUser by mutableStateOf(store.session())
        private set

    // tickets traidos del microservicio
    var tickets by mutableStateOf<List<Ticket>>(emptyList())
        private set

    // documentos PDF/Word guardados en el telefono
    var documents by mutableStateOf(store.documents())
        private set

    // clima actual (API externa)
    var clima by mutableStateOf<Clima?>(null)
        private set

    // true mientras se espera una respuesta del servidor (para mostrar la barra de carga)
    var loading by mutableStateOf(false)
        private set

    // ejecuta un bloque en segundo plano mostrando la barra de carga
    private fun launchWithLoading(block: suspend () -> Unit) {
        viewModelScope.launch {
            loading = true
            try {
                block()
            } finally {
                loading = false
            }
        }
    }

    private fun startSession(user: User) {
        currentUser = user
        store.saveSession(user) // la sesion queda guardada en el telefono
    }

    // ---------- sesion ----------

    // REGISTRO: el microservicio de usuarios guarda al usuario en la base de datos (Neon)
    fun register(name: String, email: String, role: String, password: String, onResult: (String?) -> Unit) {
        launchWithLoading {
            when (val r = auth.register(name, email, role, password)) {
                is Resultado.Ok -> {
                    startSession(r.dato)
                    onResult(null)
                }
                is Resultado.Error -> onResult(r.mensaje)
            }
        }
    }

    // LOGIN: el microservicio compara el correo y la clave (hash) con la base de datos
    fun login(email: String, password: String, onResult: (String?) -> Unit) {
        launchWithLoading {
            when (val r = auth.login(email, password)) {
                is Resultado.Ok -> {
                    startSession(r.dato)
                    onResult(null)
                }
                is Resultado.Error -> onResult(r.mensaje)
            }
        }
    }

    // CIERRE DE SESION: borra la sesion guardada; la app vuelve sola a las pantallas de acceso
    fun logout() {
        currentUser = null
        tickets = emptyList()
        store.saveSession(null)
    }

    fun updateProfile(name: String, newPassword: String, onResult: (String?) -> Unit) {
        val me = currentUser
        if (me == null) {
            onResult("No hay sesión activa.")
            return
        }
        launchWithLoading {
            when (val r = auth.updateProfile(me.email, name, newPassword)) {
                is Resultado.Ok -> {
                    startSession(r.dato)
                    onResult(null)
                }
                is Resultado.Error -> onResult(r.mensaje)
            }
        }
    }

    // ---------- tickets (CRUD contra el microservicio) ----------

    // READ: el personal trae todos los tickets; el funcionario solo los suyos
    fun loadTickets(onResult: (String?) -> Unit = {}) {
        val me = currentUser ?: return
        launchWithLoading {
            val owner = if (isStaff(me.role)) null else me.email
            when (val r = ticketRepo.list(owner)) {
                is Resultado.Ok -> {
                    tickets = r.dato
                    onResult(null)
                }
                is Resultado.Error -> onResult(r.mensaje)
            }
        }
    }

    // CREATE: el servidor asigna el numero de ticket y lo deja como "Pendiente"
    fun createTicket(
        category: String,
        location: String,
        description: String,
        priority: String,
        attachmentName: String,
        attachmentUri: String,
        attachmentType: String,
        onResult: (Ticket?, String?) -> Unit
    ) {
        val me = currentUser
        if (me == null) {
            onResult(null, "No hay sesión activa.")
            return
        }
        launchWithLoading {
            val request = NewTicketRequest(
                me.email, me.name, category, location.trim(), description.trim(), priority,
                attachmentName, attachmentUri, attachmentType
            )
            when (val r = ticketRepo.create(request)) {
                is Resultado.Ok -> {
                    tickets = listOf(r.dato) + tickets
                    onResult(r.dato, null)
                }
                is Resultado.Error -> onResult(null, r.mensaje)
            }
        }
    }

    // UPDATE: el personal cambia el estado y deja un comentario de seguimiento
    fun updateTicket(id: Long, status: String, comment: String, onResult: (String?) -> Unit) {
        launchWithLoading {
            when (val r = ticketRepo.update(id, status, comment)) {
                is Resultado.Ok -> {
                    tickets = tickets.map { if (it.id == id) r.dato else it }
                    onResult(null)
                }
                is Resultado.Error -> onResult(r.mensaje)
            }
        }
    }

    // DELETE
    fun deleteTicket(id: Long, onResult: (String?) -> Unit) {
        launchWithLoading {
            when (val r = ticketRepo.delete(id)) {
                is Resultado.Ok -> {
                    tickets = tickets.filterNot { it.id == id }
                    onResult(null)
                }
                is Resultado.Error -> onResult(r.mensaje)
            }
        }
    }

    // ---------- clima (API externa) ----------

    // si falla, el clima simplemente no se muestra (no es critico para la app)
    fun loadClima() {
        viewModelScope.launch {
            when (val r = climaRepo.actual()) {
                is Resultado.Ok -> clima = r.dato
                is Resultado.Error -> clima = null
            }
        }
    }

    // ---------- documentos (almacenamiento local) ----------

    fun addDocument(document: Document) {
        val me = currentUser ?: return
        documents = documents + document.copy(owner = me.email)
        store.saveDocuments(documents)
    }

    fun removeDocument(id: Long) {
        documents = documents.filterNot { it.id == id }
        store.saveDocuments(documents)
    }
}

// FACTORY: le dice a Android como crear el ViewModel con sus repositorios
class AppViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return AppViewModel(
            AuthRepository(RetrofitProvider.usuarios),
            TicketRepository(RetrofitProvider.tickets),
            ClimaRepository(RetrofitProvider.clima),
            LocalStore(application)
        ) as T
    }
}
