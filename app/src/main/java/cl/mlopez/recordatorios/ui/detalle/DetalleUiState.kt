package cl.mlopez.recordatorios.ui.detalle

import cl.mlopez.recordatorios.model.Recordatorio

sealed interface DetalleUiState {
    data object Cargando : DetalleUiState
    data class Encontrado(val recordatorio: Recordatorio) : DetalleUiState
    data object NoEncontrado : DetalleUiState
    data object Eliminado : DetalleUiState
    data class Error(val mensaje: String) : DetalleUiState
}
