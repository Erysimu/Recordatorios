package cl.mlopez.recordatorios.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.mlopez.recordatorios.model.EstadoSync
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Franja que resume la sincronización y la cantidad de cambios pendientes. */
@Composable
fun BarraSincronizacion(
    estado: EstadoSync,
    pendientes: Int,
    modifier: Modifier = Modifier,
) {
    val sufijo = if (pendientes > 0) " · $pendientes cambio(s) pendiente(s)" else ""
    val (texto, fondo) = when (estado) {
        EstadoSync.Inactivo -> "Datos guardados en el dispositivo$sufijo" to MaterialTheme.colorScheme.surfaceVariant
        EstadoSync.Sincronizando -> "Sincronizando…$sufijo" to MaterialTheme.colorScheme.secondaryContainer
        EstadoSync.SinConexion -> "Sin conexión: trabajando sin internet$sufijo" to MaterialTheme.colorScheme.tertiaryContainer
        is EstadoSync.Completado -> {
            val hora = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(estado.hora))
            "Sincronizado a las $hora (${estado.enviados} enviados, ${estado.recibidos} recibidos)$sufijo" to
                MaterialTheme.colorScheme.primaryContainer
        }
        is EstadoSync.Fallido -> "${estado.mensaje}$sufijo" to MaterialTheme.colorScheme.errorContainer
    }
    Surface(color = fondo, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (estado == EstadoSync.Sincronizando) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Text("  ")
            }
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}
