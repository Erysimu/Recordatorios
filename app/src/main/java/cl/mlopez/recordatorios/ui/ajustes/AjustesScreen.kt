package cl.mlopez.recordatorios.ui.ajustes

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.mlopez.recordatorios.model.OrdenListado
import cl.mlopez.recordatorios.model.Preferencias
import cl.mlopez.recordatorios.model.Tema
import cl.mlopez.recordatorios.model.Usuario
import cl.mlopez.recordatorios.ui.components.SelectorOpciones

@Composable
fun AjustesRoute(viewModel: AjustesViewModel, onVolver: () -> Unit) {
    val prefs by viewModel.preferenciasActuales.collectAsStateWithLifecycle()
    val usuario by viewModel.usuario.collectAsStateWithLifecycle()
    val uidAnterior by viewModel.uidCuentaAnterior.collectAsStateWithLifecycle()
    val pendientesAlCerrar by viewModel.pendientesAlCerrar.collectAsStateWithLifecycle()
    val resultadoSeguridad by viewModel.resultadoSeguridad.collectAsStateWithLifecycle()
    val cerrando by viewModel.cerrando.collectAsStateWithLifecycle()
    AjustesScreen(
        preferencias = prefs,
        usuario = usuario,
        version = viewModel.version,
        uidCuentaAnterior = uidAnterior,
        resultadoSeguridad = resultadoSeguridad,
        cerrando = cerrando,
        onVolver = onVolver,
        onTema = { viewModel.cambiarTema(it) },
        onMostrarCompletados = { viewModel.cambiarMostrarCompletados(it) },
        onOrden = { viewModel.cambiarOrden(it) },
        onRestablecer = { viewModel.restablecer() },
        onCerrarSesion = viewModel::solicitarCierreDeSesion,
        onProbarSeguridad = viewModel::probarAccesoAOtraCuenta,
    )
    pendientesAlCerrar?.let { cantidad ->
        AlertDialog(
            onDismissRequest = viewModel::cancelarCierre,
            title = { Text("Cambios sin sincronizar") },
            text = {
                Text(
                    "Tienes $cantidad cambio(s) que aún no llegan a la nube. Se conservarán en este " +
                        "dispositivo, ocultos para otras cuentas, y se enviarán cuando vuelvas a iniciar sesión.",
                )
            },
            confirmButton = { TextButton(onClick = viewModel::cerrarSesion) { Text("Cerrar sesión") } },
            dismissButton = { TextButton(onClick = viewModel::cancelarCierre) { Text("Cancelar") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(
    preferencias: Preferencias,
    usuario: Usuario?,
    version: String,
    uidCuentaAnterior: String?,
    resultadoSeguridad: String?,
    cerrando: Boolean,
    onVolver: () -> Unit,
    onTema: (Tema) -> Unit,
    onMostrarCompletados: (Boolean) -> Unit,
    onOrden: (OrdenListado) -> Unit,
    onRestablecer: () -> Unit,
    onCerrarSesion: () -> Unit,
    onProbarSeguridad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Ajustes") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Cuenta (Firebase Authentication)", style = MaterialTheme.typography.titleMedium)
            Text("Correo: ${usuario?.email ?: "—"}")
            Text("uid: ${usuario?.uid ?: "—"}", style = MaterialTheme.typography.bodySmall)
            Button(onClick = onCerrarSesion, enabled = !cerrando) {
                Text(if (cerrando) "Cerrando sesión…" else "Cerrar sesión")
            }

            HorizontalDivider()
            Text("Preferencias (DataStore)", style = MaterialTheme.typography.titleMedium)
            SelectorOpciones(
                titulo = "Tema",
                opciones = Tema.entries.toList(),
                seleccionada = preferencias.tema,
                textoOpcion = { it.etiqueta },
                onSeleccion = onTema,
            )
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Mostrar completados", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Switch(checked = preferencias.mostrarCompletados, onCheckedChange = onMostrarCompletados)
            }
            SelectorOpciones(
                titulo = "Orden del listado",
                opciones = OrdenListado.entries.toList(),
                seleccionada = preferencias.orden,
                textoOpcion = { it.etiqueta },
                onSeleccion = onOrden,
            )
            OutlinedButton(onClick = onRestablecer) { Text("Restablecer preferencias") }

            HorizontalDivider()
            Text("Prueba de seguridad entre cuentas", style = MaterialTheme.typography.titleMedium)
            Text(
                "Intenta leer en Firestore los recordatorios de la última cuenta que cerró sesión en este " +
                    "dispositivo. Las reglas de seguridad deben rechazarlo.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text("uid ajeno: ${uidCuentaAnterior ?: "(aún no hay otra cuenta)"}", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = onProbarSeguridad,
                enabled = uidCuentaAnterior != null && uidCuentaAnterior != usuario?.uid,
            ) { Text("Intentar leer datos de otra cuenta") }
            resultadoSeguridad?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Text(it, modifier = Modifier.padding(12.dp))
                }
            }

            HorizontalDivider()
            Text("Versión", style = MaterialTheme.typography.titleMedium)
            Text(version, style = MaterialTheme.typography.bodySmall)
        }
    }
}
