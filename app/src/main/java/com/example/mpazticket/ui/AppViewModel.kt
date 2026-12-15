package com.example.mpazticket.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mpazticket.data.Conectividad
import com.example.mpazticket.data.LocalStore
import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.data.remote.RetrofitProvider
import com.example.mpazticket.data.repository.AuthRepository
import com.example.mpazticket.data.repository.ClimaRepository
import com.example.mpazticket.data.repository.Resultado
import com.example.mpazticket.data.repository.TicketRepository
import com.example.mpazticket.data.repository.esDeRed
import com.example.mpazticket.model.Clima
import com.example.mpazticket.model.Document
import com.example.mpazticket.model.Ticket
import com.example.mpazticket.model.User
import com.example.mpazticket.model.isStaff
import com.example.mpazticket.model.usaSala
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

    // true si el clima mostrado es el ultimo dato guardado (no se pudo actualizar por falta de internet)
    var climaGuardado by mutableStateOf(false)
        private set

    // ---------- MODO SIN CONEXION ----------

    // true cuando el telefono no tiene internet o el servidor no responde: la app trabaja con los datos locales
    var sinConexion by mutableStateOf(false)
        private set

    // cuantos cambios hechos sin conexion faltan por enviar al servidor
    var pendientes by mutableStateOf(0)
        private set

    // mensaje para mostrar (por ejemplo, un cambio que el servidor rechazo al sincronizar)
    var aviso by mutableStateOf<String?>(null)
        private set

    // lo que dice el sistema Android sobre la red (la app avisa con onNetworkChange)
    private var hayRed = true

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

    // actualiza el banner de conexion y el contador de cambios pendientes
    private fun refrescarEstado() {
        sinConexion = !hayRed || ticketRepo.modoLocal
        pendientes = ticketRepo.pendientes()
        val rechazos = ticketRepo.tomarRechazos()
        if (rechazos.isNotEmpty()) aviso = rechazos.joinToString("\n")
    }

    fun avisoMostrado() {
        aviso = null
    }

    // lo llama la app cada vez que el telefono gana o pierde internet (modo avion, wifi, datos...)
    fun onNetworkChange(online: Boolean) {
        val volvio = online && !hayRed
        hayRed = online
        refrescarEstado()
        // al volver internet se envian solos los cambios pendientes y se actualiza la lista
        if (volvio && currentUser != null) {
            loadTickets()
            loadClima()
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
                    store.saveOfflineCredential(r.dato, password) // para poder entrar despues sin internet
                    startSession(r.dato)
                    onResult(null)
                }
                is Resultado.Error -> onResult(
                    if (r.esDeRed()) {
                        "Para crear tu cuenta por primera vez necesitas internet. Después podrás usar la app sin conexión."
                    } else {
                        r.mensaje
                    }
                )
            }
        }
    }

    // LOGIN: el microservicio compara el correo y la clave (hash) con la base de datos
    fun login(email: String, password: String, onResult: (String?) -> Unit) {
        launchWithLoading {
            when (val r = auth.login(email, password)) {
                is Resultado.Ok -> {
                    store.saveOfflineCredential(r.dato, password) // para poder entrar despues sin internet
                    startSession(r.dato)
                    onResult(null)
                }
                is Resultado.Error -> if (r.esDeRed()) loginSinConexion(email, password, onResult) else onResult(r.mensaje)
            }
        }
    }

    // LOGIN SIN INTERNET: solo funciona si ese usuario ya habia entrado antes en este telefono
    private fun loginSinConexion(email: String, password: String, onResult: (String?) -> Unit) {
        val user = store.verifyOfflineCredential(email, password)
        if (user != null) {
            startSession(user)
            onResult(null)
        } else {
            onResult(
                "Sin conexión: solo puedes iniciar sesión sin internet si ya habías entrado antes " +
                    "en este teléfono con la misma cuenta y contraseña."
            )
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
                    // se actualiza tambien el acceso sin internet de este telefono
                    if (newPassword.isNotBlank()) {
                        store.saveOfflineCredential(r.dato, newPassword)
                    } else {
                        store.renameOfflineCredential(r.dato.email, r.dato.name)
                    }
                    startSession(r.dato)
                    onResult(null)
                }
                is Resultado.Error -> onResult(
                    if (r.esDeRed()) "Necesitas internet para cambiar los datos de tu perfil." else r.mensaje
                )
            }
        }
    }

    // ---------- tickets (CRUD contra el microservicio) ----------

    // READ: el personal trae todos los tickets; el funcionario solo los suyos
    fun loadTickets(onResult: (String?) -> Unit = {}) {
        val me = currentUser ?: return
        launchWithLoading {
            val owner = if (isStaff(me.role)) null else me.email
            // el repositorio envia primero lo pendiente y, si no hay internet, entrega la copia del telefono
            when (val r = ticketRepo.list(owner)) {
                is Resultado.Ok -> {
                    tickets = r.dato
                    refrescarEstado()
                    onResult(null)
                }
                is Resultado.Error -> {
                    refrescarEstado()
                    onResult(r.mensaje)
                }
            }
        }
    }

    // CREATE: el servidor asigna el numero de ticket y lo deja como "Pendiente".
    // la reserva lleva espacio, sala (1 a 50, solo en salas y laboratorios), fecha y modulo horario
    fun createTicket(
        category: String,
        location: String,
        description: String,
        priority: String,
        space: String,
        room: Int?,
        reservationDate: String,
        moduleNumber: Int,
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
                attachmentName, attachmentUri, attachmentType,
                space, if (usaSala(space)) room else null, reservationDate, moduleNumber
            )
            // sin internet el ticket queda guardado en el telefono (pending = true) y se envia despues
            when (val r = ticketRepo.create(request)) {
                is Resultado.Ok -> {
                    tickets = listOf(r.dato) + tickets
                    refrescarEstado()
                    onResult(r.dato, null)
                }
                is Resultado.Error -> {
                    refrescarEstado()
                    onResult(null, r.mensaje)
                }
            }
        }
    }

    // UPDATE: el personal cambia el estado y deja un comentario de seguimiento
    fun updateTicket(id: Long, status: String, comment: String, onResult: (String?) -> Unit) {
        launchWithLoading {
            when (val r = ticketRepo.update(id, status, comment)) {
                is Resultado.Ok -> {
                    tickets = tickets.map { if (it.id == id) r.dato else it }
                    refrescarEstado()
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
                    refrescarEstado()
                    onResult(null)
                }
                is Resultado.Error -> onResult(r.mensaje)
            }
        }
    }

    // ---------- clima (API externa) ----------

    // sin internet se muestra el ultimo clima guardado (si no hay ninguno, simplemente no se muestra)
    fun loadClima() {
        viewModelScope.launch {
            when (val r = climaRepo.actual()) {
                is Resultado.Ok -> {
                    clima = r.dato
                    climaGuardado = false
                    store.saveClima(r.dato)
                }
                is Resultado.Error -> {
                    clima = store.cachedClima()
                    climaGuardado = clima != null
                }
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
        val store = LocalStore(application)
        return AppViewModel(
            AuthRepository(RetrofitProvider.usuarios),
            // el repositorio recibe la copia local (store) y una funcion que dice si hay internet
            TicketRepository(RetrofitProvider.tickets, store, { Conectividad.hayInternet(application) }),
            ClimaRepository(RetrofitProvider.clima),
            store
        ) as T
    }
}
