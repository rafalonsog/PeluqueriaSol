package com.solgarcia.estilista.ui.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.solgarcia.estilista.ui.agenda.AgendaScreen
import com.solgarcia.estilista.ui.agenda.AgendaViewModel
import com.solgarcia.estilista.ui.agenda.MesScreen
import com.solgarcia.estilista.ui.agenda.SemanaScreen
import com.solgarcia.estilista.ui.actividad.EditorActividadScreen
import com.solgarcia.estilista.ui.actividad.EditorActividadViewModel
import com.solgarcia.estilista.ui.ajustes.AjustesScreen
import com.solgarcia.estilista.ui.ajustes.AjustesViewModel
import com.solgarcia.estilista.ui.cita.EditorCitaScreen
import com.solgarcia.estilista.ui.cita.EditorCitaViewModel
import com.solgarcia.estilista.ui.clientes.ClientesScreen
import com.solgarcia.estilista.ui.clientes.ClientesViewModel
import com.solgarcia.estilista.ui.clientes.EditorClienteScreen
import com.solgarcia.estilista.ui.clientes.EditorClienteViewModel
import com.solgarcia.estilista.ui.informes.InformesScreen
import com.solgarcia.estilista.ui.informes.InformesViewModel
import com.solgarcia.estilista.ui.movimientos.GastosScreen
import com.solgarcia.estilista.ui.movimientos.IngresosScreen
import com.solgarcia.estilista.ui.movimientos.MovimientosViewModel
import com.solgarcia.estilista.ui.recordatorios.HojaRecordatorios
import com.solgarcia.estilista.ui.recordatorios.RecordatoriosViewModel
import com.solgarcia.estilista.ui.servicios.ServiciosScreen
import com.solgarcia.estilista.ui.servicios.ServiciosViewModel

@Composable
fun Navegacion(recordatorios: RecordatoriosViewModel) {
    val controlador = rememberNavController()
    val mostrarRecordatorios by recordatorios.visible.collectAsStateWithLifecycle()

    // La agenda se comparte entre la vista de día, la de semana y la de mes,
    // para no perder el día que se estaba mirando al cambiar de vista.
    val agenda: AgendaViewModel = viewModel()

    /**
     * Decide qué hacer según a dónde se quiere ir:
     * - Si es una sección de la barra inferior, se cambia de sección y se
     *   guarda el estado, para no apilar copias.
     * - Si es una pantalla de dentro (un editor, por ejemplo), se abre encima,
     *   de forma que al guardar o volver se siga en la misma sección.
     */
    val navegar: (String) -> Unit = { ruta ->
        when {
            // La semana y el mes sustituyen a la vista que hubiera abierta, para
            // que al ir de una a otra no se vayan apilando copias.
            ruta == Rutas.SEMANA || ruta == Rutas.MES -> controlador.navigate(ruta) {
                popUpTo(Rutas.AGENDA) { inclusive = false }
                launchSingleTop = true
            }

            esRutaDeSeccion(ruta) -> controlador.irASeccion(ruta)
            else -> controlador.navigate(ruta)
        }
    }

    /**
     * Vuelve a la agenda del día. Se usa desde la semana y el mes.
     *
     * No vale con navegar a `agenda`: al restaurar su estado, la navegación
     * devolvería también la semana y el mes que se acaban de cerrar, y el
     * botón parecería no hacer nada. Hay que sacarlas de la pila.
     */
    val volverAAgenda: () -> Unit = {
        if (!controlador.popBackStack(Rutas.AGENDA, inclusive = false)) {
            controlador.irASeccion(Rutas.AGENDA)
        }
    }

    NavHost(navController = controlador, startDestination = Rutas.AGENDA) {

        composable(Rutas.AGENDA) {
            AgendaScreen(
                vm = agenda,
                onNavegar = navegar,
                onAbrirRecordatorios = recordatorios::abrir,
            )
        }
        composable(Rutas.SEMANA) {
            SemanaScreen(vm = agenda, onNavegar = navegar, onVolver = volverAAgenda)
        }
        composable(Rutas.MES) {
            MesScreen(vm = agenda, onNavegar = navegar, onVolver = volverAAgenda)
        }

        composable(Rutas.CLIENTES) {
            val vm: ClientesViewModel = viewModel()
            ClientesScreen(vm = vm, onNavegar = navegar)
        }

        composable(
            route = Rutas.EDITOR_CLIENTE,
            arguments = listOf(navArgument("clienteId") {
                type = NavType.LongType
                defaultValue = -1L
            }),
        ) { entrada ->
            val vm: EditorClienteViewModel = viewModel()
            EditorClienteScreen(
                vm = vm,
                clienteId = entrada.arguments?.getLong("clienteId") ?: -1L,
                onVolver = { controlador.popBackStack() },
                onGuardado = { id ->
                    // Si el editor se abrió desde una cita, se le devuelve el cliente
                    // recién creado para que lo seleccione solo.
                    controlador.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(Rutas.CLAVE_CLIENTE_CREADO, id)
                    controlador.popBackStack()
                },
            )
        }

        composable(
            route = Rutas.EDITOR_CITA,
            arguments = listOf(
                navArgument("citaId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument("fecha") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument("hora") {
                    type = NavType.IntType
                    defaultValue = -1
                },
            ),
        ) { entrada ->
            val vm: EditorCitaViewModel = viewModel()
            val clienteCreado by entrada.savedStateHandle
                .getStateFlow(Rutas.CLAVE_CLIENTE_CREADO, Rutas.SIN_CLIENTE)
                .collectAsStateWithLifecycle()
            EditorCitaScreen(
                vm = vm,
                citaId = entrada.arguments?.getLong("citaId") ?: -1L,
                fechaArg = entrada.arguments?.getLong("fecha") ?: -1L,
                horaArg = entrada.arguments?.getInt("hora") ?: -1,
                clienteCreado = clienteCreado,
                onClienteCreadoVisto = {
                    entrada.savedStateHandle[Rutas.CLAVE_CLIENTE_CREADO] = Rutas.SIN_CLIENTE
                },
                onVolver = { controlador.popBackStack() },
                onNuevoCliente = { controlador.navigate(Rutas.editorCliente()) },
            )
        }

        composable(Rutas.SERVICIOS) {
            val vm: ServiciosViewModel = viewModel()
            ServiciosScreen(vm = vm, onVolver = { controlador.popBackStack() })
        }

        composable(
            route = Rutas.EDITOR_ACTIVIDAD,
            arguments = listOf(
                navArgument("actividadId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument("fecha") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
            ),
        ) { entrada ->
            val vm: EditorActividadViewModel = viewModel()
            EditorActividadScreen(
                vm = vm,
                actividadId = entrada.arguments?.getLong("actividadId") ?: -1L,
                fechaArg = entrada.arguments?.getLong("fecha") ?: -1L,
                onVolver = { controlador.popBackStack() },
            )
        }

        composable(Rutas.INGRESOS) {
            val vm: MovimientosViewModel = viewModel()
            IngresosScreen(vm = vm, onNavegar = navegar)
        }

        composable(Rutas.GASTOS) {
            val vm: MovimientosViewModel = viewModel()
            GastosScreen(vm = vm, onNavegar = navegar)
        }

        composable(Rutas.INFORMES) {
            val vm: InformesViewModel = viewModel()
            InformesScreen(vm = vm, onNavegar = navegar)
        }

        composable(Rutas.AJUSTES) {
            val vm: AjustesViewModel = viewModel()
            AjustesScreen(
                vm = vm,
                onVolver = { controlador.popBackStack() },
                onIrAServicios = { controlador.navigate(Rutas.SERVICIOS) },
            )
        }
    }

    // La hoja vive fuera del NavHost: se puede abrir desde la agenda o desde el
    // aviso del móvil sin duplicar rutas ni pantallas.
    if (mostrarRecordatorios) {
        HojaRecordatorios(
            vm = recordatorios,
            onCerrar = recordatorios::cerrar,
            onEditarCliente = { clienteId ->
                recordatorios.cerrar()
                navegar(Rutas.editorCliente(clienteId))
            },
        )
    }
}

/**
 * Cambia de sección desde la barra inferior. Si ya se está en esa sección no
 * se apila otra copia: se vuelve directamente a ella.
 */
private fun NavHostController.irASeccion(ruta: String) {
    val actual = currentBackStackEntry?.destination?.route
    if (actual == ruta) return
    navigate(ruta) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
