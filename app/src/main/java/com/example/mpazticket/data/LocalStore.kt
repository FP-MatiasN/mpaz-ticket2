package com.example.mpazticket.data

import android.content.Context
import com.example.mpazticket.model.Document
import com.example.mpazticket.model.User
import org.json.JSONArray
import org.json.JSONObject

// ALMACENAMIENTO LOCAL: lo que se guarda EN EL TELEFONO con SharedPreferences (formato JSON):
//  - la sesion del usuario (para no pedir login cada vez que se abre la app)
//  - los documentos PDF/Word cargados
// los usuarios y los tickets viven en los microservicios (base de datos Neon).
class LocalStore(context: Context) {

    // "mpaz_ticket_db" es el nombre del archivo interno donde quedan los datos
    private val prefs = context.getSharedPreferences("mpaz_ticket_db", Context.MODE_PRIVATE)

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
}
