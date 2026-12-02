package com.example.mpazticket.data.remote

// DIRECCIONES DE LOS SERVICIOS
// despues de desplegar los microservicios en Render, reemplaza estas dos URL por las tuyas
// (deben terminar con "/"). la API de clima es externa y no necesita cambios.
object ApiConfig {
    const val USUARIOS_URL = "https://mpaz-ms-usuarios.onrender.com/"
    const val TICKETS_URL = "https://mpaz-ms-tickets.onrender.com/"
    const val CLIMA_URL = "https://api.open-meteo.com/"

    // coordenadas de Santiago, para consultar el clima
    const val LATITUD = -33.45
    const val LONGITUD = -70.67
}
