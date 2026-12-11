package cl.mlopez.recordatorios.ui.listado

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mlopez.recordatorios.data.RecordatorioRepository
import cl.mlopez.recordatorios.model.EstadoSync
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ListadoViewModel(
    private val repositorio: RecordatorioRepository,
) : ViewModel() {

    private val intentoLectura = MutableStateFlow(0)

    /** Room es la fuente: cualquier cambio en la base llega aquí automáticamente. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ListadoUiState> = intentoLectura
        .flatMapLatest {
            repositorio.observarRecordatorios()
                .map { lista ->
                    val estado: ListadoUiState =
                        if (lista.isEmpty()) ListadoUiState.Vacio else ListadoUiState.ConDatos(lista)
                    estado
                }
                .onStart { emit(ListadoUiState.Cargando) }
                .catch { emit(ListadoUiState.Error("No se pudieron leer los recordatorios guardados.")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListadoUiState.Cargando)

    val estadoSincronizacion: StateFlow<EstadoSync> = repositorio.estadoSincronizacion

    val pendientes: StateFlow<Int> = repositorio.cantidadPendientes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun reintentarLectura() {
        intentoLectura.update { it + 1 }
    }

    fun sincronizarAhora() {
        viewModelScope.launch { repositorio.sincronizar(manual = true) }
    }
}
