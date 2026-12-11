package cl.mlopez.recordatorios.ui.listado

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.mlopez.recordatorios.model.EstadoRecordatorio
import cl.mlopez.recordatorios.model.EstadoSync
import cl.mlopez.recordatorios.model.Prioridad
import cl.mlopez.recordatorios.model.Recordatorio
import cl.mlopez.recordatorios.model.filtrarPorEstado
import cl.mlopez.recordatorios.model.filtrarPorPrioridad
import cl.mlopez.recordatorios.ui.components.BarraSincronizacion
import cl.mlopez.recordatorios.ui.components.EstadoPantalla
import cl.mlopez.recordatorios.ui.components.RecordatorioCard
import cl.mlopez.recordatorios.ui.components.TipoEstado

@Composable
fun ListadoRoute(
    viewModel: ListadoViewModel,
    onCrearRecordatorio: () -> Unit,
    onRecordatorioClick: (String) -> Unit,
    onAbrirAjustes: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val estadoSync by viewModel.estadoSincronizacion.collectAsStateWithLifecycle()
    val pendientes by viewModel.pendientes.collectAsStateWithLifecycle()
    ListadoScreen(
        uiState = uiState,
        estadoSync = estadoSync,
        pendientes = pendientes,
        onCrearRecordatorio = onCrearRecordatorio,
        onRecordatorioClick = onRecordatorioClick,
        onReintentar = viewModel::reintentarLectura,
        onSincronizar = viewModel::sincronizarAhora,
        onAbrirAjustes = onAbrirAjustes,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListadoScreen(
    uiState: ListadoUiState,
    estadoSync: EstadoSync,
    pendientes: Int,
    onCrearRecordatorio: () -> Unit,
    onRecordatorioClick: (String) -> Unit,
    onReintentar: () -> Unit,
    onSincronizar: () -> Unit,
    onAbrirAjustes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Mis recordatorios") },
                actions = {
                    IconButton(onClick = onSincronizar) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sincronizar ahora")
                    }
                    IconButton(onClick = onAbrirAjustes) {
                        Icon(Icons.Default.Settings, contentDescription = "Ajustes")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCrearRecordatorio) {
                Icon(Icons.Default.Add, contentDescription = "Crear recordatorio")
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            BarraSincronizacion(estado = estadoSync, pendientes = pendientes)
            when (uiState) {
                ListadoUiState.Cargando -> EstadoPantalla(
                    tipo = TipoEstado.CARGA,
                    mensaje = "Cargando recordatorios…",
                )
                ListadoUiState.Vacio -> EstadoPantalla(
                    tipo = TipoEstado.VACIO,
                    mensaje = "Todavía no tienes recordatorios (o están ocultos por tus ajustes).",
                    textoAccion = "Crear recordatorio",
                    onAccion = onCrearRecordatorio,
                )
                is ListadoUiState.Error -> EstadoPantalla(
                    tipo = TipoEstado.ERROR,
                    mensaje = uiState.mensaje,
                    textoAccion = "Reintentar",
                    onAccion = onReintentar,
                )
                is ListadoUiState.ConDatos -> ListaRecordatorios(
                    recordatorios = uiState.recordatorios,
                    onRecordatorioClick = onRecordatorioClick,
                )
            }
        }
    }
}

@Composable
private fun ListaRecordatorios(
    recordatorios: List<Recordatorio>,
    onRecordatorioClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pendientes = recordatorios.filtrarPorEstado(EstadoRecordatorio.PENDIENTE).size
    val alta = recordatorios.filtrarPorPrioridad(Prioridad.ALTA).size
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "${recordatorios.size} recordatorios · $pendientes pendientes · $alta de prioridad alta",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(recordatorios, key = { it.id }) { recordatorio ->
            RecordatorioCard(recordatorio = recordatorio, onClick = onRecordatorioClick)
        }
    }
}
