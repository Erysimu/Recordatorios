package cl.mlopez.recordatorios.ui.detalle

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mlopez.recordatorios.data.RecordatorioRepository
import cl.mlopez.recordatorios.ui.navigation.Rutas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Recibe solo el identificador y observa el registro en Room a través del repositorio. */
class DetalleViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositorio: RecordatorioRepository,
) : ViewModel() {

    private val recordatorioId: String = checkNotNull(savedStateHandle[Rutas.ARG_ID]) {
        "Falta el argumento ${Rutas.ARG_ID}"
    }

    private val eliminado = MutableStateFlow(false)
    private val errorAccion = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DetalleUiState> =
        combine(
            repositorio.observarRecordatorio(recordatorioId).map { it },
            eliminado,
            errorAccion,
        ) { recordatorio, fueEliminado, error ->
            when {
                error != null -> DetalleUiState.Error(error)
                fueEliminado -> DetalleUiState.Eliminado
                recordatorio == null -> DetalleUiState.NoEncontrado
                else -> DetalleUiState.Encontrado(recordatorio)
            }
        }
            .catch { emit(DetalleUiState.Error("No se pudo leer el recordatorio.")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetalleUiState.Cargando)

    fun eliminar() {
        viewModelScope.launch {
            try {
                repositorio.eliminar(recordatorioId)
                eliminado.value = true
            } catch (e: SQLiteException) {
                errorAccion.value = "No se pudo eliminar en el dispositivo."
            }
        }
    }

    fun reintentarSincronizacion() {
        viewModelScope.launch { repositorio.sincronizar(manual = true) }
    }

    fun descartarError() {
        errorAccion.value = null
    }
}
