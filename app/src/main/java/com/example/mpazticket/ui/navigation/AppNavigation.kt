package com.example.mpazticket.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.app.Application
import com.example.mpazticket.data.Conectividad
import com.example.mpazticket.ui.AppViewModel
import com.example.mpazticket.ui.components.ConexionBanner
import com.example.mpazticket.ui.AppViewModelFactory
import com.example.mpazticket.ui.screens.DocumentosScreen
import com.example.mpazticket.ui.screens.HomeScreen
import com.example.mpazticket.ui.screens.LoginScreen
import com.example.mpazticket.ui.screens.LogoutScreen
import com.example.mpazticket.ui.screens.NuevoTicketScreen
import com.example.mpazticket.ui.screens.PerfilScreen
import com.example.mpazticket.ui.screens.RegisterScreen
import com.example.mpazticket.ui.screens.TicketsScreen
import com.example.mpazticket.ui.screens.WelcomeScreen
import kotlinx.coroutines.launch

// NAVEGACION: cada pantalla tiene un nombre de ruta; con nav.navigate(ruta) se cambia de pantalla
object Routes {
    const val WELCOME = "bienvenida"
    const val LOGIN = "login"
    const val REGISTER = "registro"

    const val HOME = "inicio"
    const val NUEVO = "nuevo_ticket"
    const val TICKETS = "tickets"
    const val ARCHIVOS = "archivos"
    const val PERFIL = "perfil"
    const val LOGOUT = "cerrar_sesion"
}

private class MenuItem(val route: String, val label: String, val icon: ImageVector)

private val inicio = MenuItem(Routes.HOME, "Inicio", Icons.Default.Home)
private val nuevo = MenuItem(Routes.NUEVO, "Nuevo ticket", Icons.Default.Add)
private val tickets = MenuItem(Routes.TICKETS, "Tickets", Icons.Default.Build)
private val archivos = MenuItem(Routes.ARCHIVOS, "Archivos", Icons.AutoMirrored.Filled.List)
private val perfil = MenuItem(Routes.PERFIL, "Mi perfil", Icons.Default.Person)
private val cerrarSesion = MenuItem(Routes.LOGOUT, "Cerrar sesión", Icons.AutoMirrored.Filled.ExitToApp)

// barra inferior y menu lateral
private val bottomItems = listOf(inicio, nuevo, tickets, archivos)
private val drawerItems = listOf(inicio, nuevo, tickets, archivos, perfil, cerrarSesion)

private fun titleFor(route: String): String = when (route) {
    Routes.HOME -> "MPAZ Ticket"
    Routes.NUEVO -> "Nuevo ticket"
    Routes.TICKETS -> "Tickets"
    Routes.ARCHIVOS -> "Archivos"
    Routes.PERFIL -> "Mi perfil"
    Routes.LOGOUT -> "Cerrar sesión"
    else -> "MPAZ Ticket"
}

// decide si mostrar las pantallas de acceso o la app con sesion iniciada.
// Crossfade = animacion de desvanecimiento al entrar o salir de la sesion
@Composable
fun AppNavigation() {
    // el ViewModel se crea una sola vez y sobrevive a los giros de pantalla
    val application = LocalContext.current.applicationContext as Application
    val vm: AppViewModel = viewModel(factory = AppViewModelFactory(application))

    // MODO SIN CONEXION: la app escucha al telefono; cuando se pierde o vuelve internet (modo avion, wifi,
    // datos) el ViewModel cambia de modo y, al volver la conexion, envia solo los cambios pendientes
    val context = LocalContext.current
    DisposableEffect(Unit) {
        vm.onNetworkChange(Conectividad.hayInternet(context))
        val dejarDeEscuchar = Conectividad.observar(context) { vm.onNetworkChange(it) }
        onDispose { dejarDeEscuchar() }
    }
    Crossfade(targetState = vm.currentUser != null, label = "sesion") { logged ->
        if (logged) MainNav(vm) else AuthNav(vm)
    }
}

// ---------- antes de iniciar sesion ----------

@Composable
fun AuthNav(vm: AppViewModel) {
    val nav = rememberNavController()
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        NavHost(
            navController = nav,
            startDestination = Routes.WELCOME,
            enterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 4 } },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(300)) },
            popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(300)) { it / 4 } }
        ) {
            composable(Routes.WELCOME) {
                WelcomeScreen(
                    onLogin = { nav.navigate(Routes.LOGIN) },
                    onRegister = { nav.navigate(Routes.REGISTER) }
                )
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onGoRegister = { nav.navigate(Routes.REGISTER) }
                )
            }
            composable(Routes.REGISTER) {
                RegisterScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onGoLogin = { nav.navigate(Routes.LOGIN) }
                )
            }
        }
    }
}

// ---------- con sesion iniciada: menu, barra superior e inferior ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNav(vm: AppViewModel) {
    val nav = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val backEntry by nav.currentBackStackEntryAsState()
    val route = backEntry?.destination?.route ?: Routes.HOME

    // cambia de pantalla sin apilar pantallas repetidas
    fun go(target: String) {
        nav.navigate(target) {
            popUpTo(Routes.HOME)
            launchSingleTop = true
        }
    }

    // mensaje corto abajo de la pantalla
    val show: (String) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    // avisos del ViewModel (por ejemplo, un cambio hecho sin conexion que el servidor rechazo)
    LaunchedEffect(vm.aviso) {
        vm.aviso?.let {
            show(it)
            vm.avisoMostrado()
        }
    }

    // MENU LATERAL
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    vm.currentUser?.name ?: "",
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp, end = 16.dp),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "${vm.currentUser?.role ?: ""} · ${vm.currentUser?.email ?: ""}",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                drawerItems.forEach { item ->
                    NavigationDrawerItem(
                        label = { Text(item.label) },
                        icon = { Icon(item.icon, contentDescription = null) },
                        selected = route == item.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            go(item.route)
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            // BARRA SUPERIOR
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(titleFor(route)) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menú")
                        }
                    },
                    actions = {
                        IconButton(onClick = { go(Routes.LOGOUT) }) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            },
            // BARRA INFERIOR
            bottomBar = {
                NavigationBar {
                    bottomItems.forEach { item ->
                        NavigationBarItem(
                            selected = route == item.route,
                            onClick = { go(item.route) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding)) {
                // aviso de "Sin conexion" / cambios pendientes (aparece y desaparece con animacion)
                ConexionBanner(vm.sinConexion, vm.pendientes, onSincronizar = { vm.loadTickets() })
                NavHost(
                    navController = nav,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f),
                    enterTransition = { fadeIn(tween(250)) },
                    exitTransition = { fadeOut(tween(150)) }
                ) {
                    composable(Routes.HOME) { HomeScreen(vm, onNavigate = { go(it) }) }
                    composable(Routes.NUEVO) {
                        NuevoTicketScreen(vm, show, onSent = { go(Routes.TICKETS) })
                    }
                    composable(Routes.TICKETS) { TicketsScreen(vm, show) }
                    composable(Routes.ARCHIVOS) { DocumentosScreen(vm, show) }
                    composable(Routes.PERFIL) { PerfilScreen(vm, show) }
                    composable(Routes.LOGOUT) {
                        LogoutScreen(onCancel = { go(Routes.HOME) }, onConfirm = { vm.logout() })
                    }
                }
            }
        }
    }
}
