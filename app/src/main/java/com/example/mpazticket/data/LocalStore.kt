package com.example.mpazticket.data

import android.content.Context
import com.example.mpazticket.model.Clima
import com.example.mpazticket.model.Document
import com.example.mpazticket.model.Ticket
import com.example.mpazticket.model.User
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.json.JSONArray
import org.json.JSONObject

// ALMACENAMIENTO LOCAL: lo que se guarda EN EL TELEFONO con SharedPreferences (formato JSON):
//  - la sesion del usuario (para no pedir login cada vez que se abre la app)
//  - los documentos PDF/Word cargados
// los usuarios y los tickets viven en los microservicios (base de datos Neon); aqui ademas queda una
// COPIA para el MODO SIN CONEXION: tickets, cola de cambios pendientes, clima y acceso sin internet.
class LocalStore(context: Context) : TicketCache {

    // "mpaz_ticket_db" es el nombre del archivo interno donde quedan los datos
    private val prefs = context.getSharedPreferences("mpaz_ticket_db", Context.MODE_PRIVATE)
    private val gson = Gson()

    // ---------- sesion ----------

    // devuelve el usuario con sesion iniciada, o null si no hay
    fun session(): User? {
        val raw = prefs.getString("session_user", "") ?: ""
        if (raw.isBlank()) return null
        return try {
            val o = JSONObject(raw)
            User(o.getString("email"), o.getString("name"), o.getString("role"))
        } catch (e: Exception) {
            null
        }
    }

    // AQUI SE GUARDA LA SESION (se llama al iniciar sesion o registrarse); con null se cierra la sesion
    fun saveSession(user: User?) {
        val raw = if (user == null) {
            ""
        } else {
            JSONObject()
                .put("email", user.email)
                .put("name", user.name)
                .put("role", user.role)
                .toString()
        }
        prefs.edit().putString("session_user", raw).apply()
    }

    // ---------- documentos ----------

    fun documents(): List<Document> {
        val array = try {
            JSONArray(prefs.getString("documents", "[]") ?: "[]")
        } catch (e: Exception) {
            JSONArray()
        }
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            Document(o.getLong("id"), o.getString("owner"), o.getString("name"), o.getString("type"), o.getString("uri"))
        }
    }

    fun saveDocuments(documents: List<Document>) {
        val array = JSONArray()
        documents.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("owner", it.owner)
                    .put("name", it.name)
                    .put("type", it.type)
                    .put("uri", it.uri)
            )
        }
        prefs.edit().putString("documents", array.toString()).apply()
    }

    // ---------- MODO SIN CONEXION: copia de los tickets y cola de cambios pendientes ----------

    // ultima lista de tickets que se vio con internet (mas los creados sin conexion)
    override fun cachedTickets(): List<Ticket> = try {
        val type = object : TypeToken<List<Ticket>>() {}.type
        gson.fromJson<List<Ticket>>(prefs.getString("cache_tickets", "[]") ?: "[]", type) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    override fun saveCachedTickets(tickets: List<Ticket>) {
        prefs.edit().putString("cache_tickets", gson.toJson(tickets)).apply()
    }

    // cambios hechos sin internet que aun no se envian al microservicio
    override fun pendingOps(): List<PendingOp> = try {
        val type = object : TypeToken<List<PendingOp>>() {}.type
        gson.fromJson<List<PendingOp>>(prefs.getString("pending_ops", "[]") ?: "[]", type) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    override fun savePendingOps(ops: List<PendingOp>) {
        prefs.edit().putString("pending_ops", gson.toJson(ops)).apply()
    }

    // ---------- clima: ultimo dato recibido de la API externa ----------

    fun cachedClima(): Clima? = try {
        gson.fromJson(prefs.getString("cache_clima", "") ?: "", Clima::class.java)
    } catch (e: Exception) {
        null
    }

    fun saveClima(clima: Clima) {
        prefs.edit().putString("cache_clima", gson.toJson(clima)).apply()
    }

    // ---------- iniciar sesion sin internet ----------
    // solo se guarda un HASH de la clave (ver ClaveLocal), despues de un login correcto en linea

    private fun credentials(): JSONObject = try {
        JSONObject(prefs.getString("offline_creds", "{}") ?: "{}")
    } catch (e: Exception) {
        JSONObject()
    }

    fun saveOfflineCredential(user: User, password: String) {
        val sal = ClaveLocal.nuevaSal()
        val entry = JSONObject()
            .put("name", user.name)
            .put("role", user.role)
            .put("sal", sal)
            .put("hash", ClaveLocal.hash(password, sal))
        val all = credentials().put(user.email.trim().lowercase(), entry)
        prefs.edit().putString("offline_creds", all.toString()).apply()
    }

    // devuelve el usuario si el correo y la clave coinciden con los guardados en este telefono
    fun verifyOfflineCredential(email: String, password: String): User? {
        val key = email.trim().lowercase()
        val entry = credentials().optJSONObject(key) ?: return null
        val ok = ClaveLocal.verificar(password, entry.optString("sal"), entry.optString("hash"))
        return if (ok) User(key, entry.optString("name"), entry.optString("role")) else null
    }

    // si el usuario cambia solo su nombre (sin clave nueva), se actualiza el nombre guardado
    fun renameOfflineCredential(email: String, name: String) {
        val key = email.trim().lowercase()
        val all = credentials()
        val entry = all.optJSONObject(key) ?: return
        all.put(key, entry.put("name", name))
        prefs.edit().putString("offline_creds", all.toString()).apply()
    }
}
