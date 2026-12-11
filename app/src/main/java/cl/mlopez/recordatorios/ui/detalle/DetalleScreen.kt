package cl.mlopez.recordatorios.ui.detalle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.mlopez.recordatorios.model.EstadoSincronizacion
import cl.mlopez.recordatorios.model.Recordatorio
import cl.mlopez.recordatorios.ui.components.EstadoPantalla
import cl.mlopez.recordatorios.ui.components.Etiqueta
import cl.mlopez.recordatorios.ui.components.EtiquetaSincronizacion
import cl.mlopez.recordatorios.ui.components.TipoEstado
import cl.mlopez.recordatorios.ui.theme.coloresCategoria
import cl.mlopez.recordatorios.ui.theme.coloresPrioridad
import java.text.SimpleDateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun DetalleRoute(
    viewModel: DetalleViewModel,
    onVolver: () -> Unit,
    onEditar: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState) {
        if (uiState is DetalleUiState.Eliminado) onVolver()
    }
    DetalleScreen(
        uiState = uiState,
        onVolver = onVolver,
        onEditar = onEditar,
        onEliminar = viewModel::eliminar,
        onReintentarSincronizacion = viewModel::reintentarSincronizacion,
        onDescartarError = viewModel::descartarError,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    uiState: DetalleUiState,
    onVolver: () -> Unit,
    onEditar: (String) -> Unit,
    onEliminar: () -> Unit,
    onReintentarSincronizacion: () -> Unit,
    onDescartarError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmarEliminar by remember { mutableStateOf(false) }
    val encontrado = uiState as? DetalleUiState.Encontrado

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Detalle") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (encontrado != null) {
                        IconButton(onClick = { onEditar(encontrado.recordatorio.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = { confirmarEliminar = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val contenido = Modifier.fillMaxSize().padding(innerPadding)
        when (uiState) {
            DetalleUiState.Cargando, DetalleUiState.Eliminado -> EstadoPantalla(
                tipo = TipoEstado.CARGA,
                mensaje = "Cargando recordatorio…",
                modifier = contenido,
            )
            DetalleUiState.NoEncontrado -> EstadoPantalla(
                tipo = TipoEstado.VACIO,
                mensaje = "El recordatorio no existe.",
                textoAccion = "Volver",
                onAccion = onVolver,
                modifier = contenido,
            )
            is DetalleUiState.Error -> EstadoPantalla(
                tipo = TipoEstado.ERROR,
                mensaje = uiState.mensaje,
                textoAccion = "Aceptar",
                onAccion = onDescartarError,
                modifier = contenido,
            )
            is DetalleUiState.Encontrado -> DetalleContenido(
                recordatorio = uiState.recordatorio,
                onReintentarSincronizacion = onReintentarSincronizacion,
                modifier = contenido,
            )
        }
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar recordatorio") },
            text = { Text("Se eliminará del dispositivo y, al sincronizar, también del servicio remoto.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminar = false
                    onEliminar()
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun DetalleContenido(
    recordatorio: Recordatorio,
    onReintentarSincronizacion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val formatoHora = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(recordatorio.titulo, style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Etiqueta(
                        texto = recordatorio.categoria.nombre,
                        color = coloresCategoria[recordatorio.categoria] ?: Color.Gray,
                    )
                    Etiqueta(
                        texto = "Prioridad ${recordatorio.prioridad.etiqueta}",
                        color = coloresPrioridad[recordatorio.prioridad] ?: Color.Gray,
                    )
                }
                HorizontalDivider()
                FilaDato("Descripción", recordatorio.descripcion ?: "Sin descripción")
                FilaDato("Estado", recordatorio.estado.etiqueta)
                FilaDato("Fecha límite", recordatorio.fechaLimite?.format(formatoFecha) ?: "Sin fecha")
                FilaDato("Última modificación", formatoHora.format(Date(recordatorio.actualizadoEn)))
                FilaDato("Identificador", recordatorio.id)
                HorizontalDivider()
                Text("Sincronización", style = MaterialTheme.typography.labelMedium)
                EtiquetaSincronizacion(recordatorio.sincronizacion, mostrarSincronizado = true)
                recordatorio.mensajeSincronizacion?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (recordatorio.sincronizacion != EstadoSincronizacion.SINCRONIZADO) {
                    OutlinedButton(onClick = onReintentarSincronizacion) { Text("Reintentar sincronización") }
                }
            }
        }
    }
}

@Composable
private fun FilaDato(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}
