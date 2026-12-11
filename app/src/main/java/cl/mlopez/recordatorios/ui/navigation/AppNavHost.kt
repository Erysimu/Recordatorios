package cl.mlopez.recordatorios.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import cl.mlopez.recordatorios.ui.ajustes.AjustesRoute
import cl.mlopez.recordatorios.ui.ajustes.AjustesViewModel
import cl.mlopez.recordatorios.ui.detalle.DetalleRoute
import cl.mlopez.recordatorios.ui.detalle.DetalleViewModel
import cl.mlopez.recordatorios.ui.formulario.FormularioRoute
import cl.mlopez.recordatorios.ui.formulario.FormularioViewModel
import cl.mlopez.recordatorios.ui.listado.ListadoRoute
import cl.mlopez.recordatorios.ui.listado.ListadoViewModel

/**
 * Grafo de navegación. Como Room emite los cambios por Flow, el listado se actualiza solo
 * al volver de crear, editar o eliminar: no hace falta pasar resultados entre pantallas.
 */
@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val argumentoId = listOf(navArgument(Rutas.ARG_ID) { type = NavType.StringType })

    NavHost(
        navController = navController,
        startDestination = Rutas.LISTADO,
        modifier = modifier,
    ) {
        composable(Rutas.LISTADO) {
            val viewModel: ListadoViewModel = viewModel(factory = AppViewModelProvider.Factory)
            ListadoRoute(
                viewModel = viewModel,
                onCrearRecordatorio = { navController.navigate(Rutas.CREAR) { launchSingleTop = true } },
                onRecordatorioClick = { id -> navController.navigate(Rutas.detalle(id)) { launchSingleTop = true } },
                onAbrirAjustes = { navController.navigate(Rutas.AJUSTES) { launchSingleTop = true } },
            )
        }

        composable(Rutas.CREAR) {
            val viewModel: FormularioViewModel = viewModel(factory = AppViewModelProvider.Factory)
            FormularioRoute(
                viewModel = viewModel,
                onGuardado = { navController.popBackStack() },
                onCancelar = { navController.popBackStack() },
            )
        }

        composable(Rutas.EDITAR, arguments = argumentoId) {
            val viewModel: FormularioViewModel = viewModel(factory = AppViewModelProvider.Factory)
            FormularioRoute(
                viewModel = viewModel,
                onGuardado = { navController.popBackStack() },
                onCancelar = { navController.popBackStack() },
            )
        }

        composable(Rutas.DETALLE, arguments = argumentoId) {
            val viewModel: DetalleViewModel = viewModel(factory = AppViewModelProvider.Factory)
            DetalleRoute(
                viewModel = viewModel,
                onVolver = { navController.popBackStack() },
                onEditar = { id -> navController.navigate(Rutas.editar(id)) { launchSingleTop = true } },
            )
        }

        composable(Rutas.AJUSTES) {
            val viewModel: AjustesViewModel = viewModel(factory = AppViewModelProvider.Factory)
            AjustesRoute(viewModel = viewModel, onVolver = { navController.popBackStack() })
        }
    }
}
