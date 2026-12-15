package com.example.mpazticket.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper

// RECURSO NATIVO: ConnectivityManager de Android. necesita el permiso ACCESS_NETWORK_STATE (AndroidManifest.xml).
object Conectividad {

    // true si el telefono tiene una red con internet que funciona (en modo avion devuelve false)
    fun hayInternet(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val red = manager.activeNetwork ?: return false
        val capacidades = manager.getNetworkCapabilities(red) ?: return false
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    // avisa cada vez que el telefono gana o pierde internet.
    // devuelve una funcion para dejar de escuchar (se llama al cerrar la pantalla)
    fun observar(context: Context, alCambiar: (Boolean) -> Unit): () -> Unit {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return {}
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = alCambiar(hayInternet(context))
            override fun onLost(network: Network) = alCambiar(hayInternet(context))
            override fun onCapabilitiesChanged(network: Network, capacidades: NetworkCapabilities) =
                alCambiar(hayInternet(context))
        }
        // los avisos llegan por el hilo principal para poder actualizar la pantalla sin problemas
        manager.registerDefaultNetworkCallback(callback, Handler(Looper.getMainLooper()))
        return { runCatching { manager.unregisterNetworkCallback(callback) } }
    }
}
