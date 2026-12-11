package cl.mlopez.recordatorios.ui.formulario

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mlopez.recordatorios.data.RecordatorioRepository
import cl.mlopez.recordatorios.model.NuevoRecordatorio
import cl.mlopez.recordatorios.model.ValidadorRecordatorio
import cl.mlopez.recordatorios.ui.navigation.Rutas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Sirve para crear (sin id) y para editar (con id recibido por navegación). */
class FormularioViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositorio: RecordatorioRepository,
) : ViewModel() {

    private val idEdicion: String? = savedStateHandle[Rutas.ARG_ID]

    private val _uiState = MutableStateFlow(validar(FormularioUiState(cargando = idEdicion != null)))
    val uiState: StateFlow<FormularioUiState> = _uiState.asStateFlow()

    init {
        if (idEdicion != null) cargarParaEditar(idEdicion)
    }

    private fun cargarParaEditar(id: String) {
        viewModelScope.launch {
            val existente = repositorio.observarRecordatorio(id).first()
            _uiState.update {
                if (existente == null) {
                    it.copy(cargando = false, noEncontrado = true)
                } else {
                    validar(
                        it.copy(
                            original = existente,
                            cargando = false,
                            titulo = existente.titulo,
                            descripcion = existente.descripcion.orEmpty(),
                            categoria = existente.categoria,
                            prioridad = existente.prioridad,
                            estado = existente.estado,
                        ),
                    )
                }
            }
        }
    }

    fun onEvento(evento: FormularioEvento) {
        when (evento) {
            is FormularioEvento.TituloCambiado ->
                _uiState.update { validar(it.copy(titulo = evento.valor, formularioTocado = true)) }
            is FormularioEvento.DescripcionCambiada ->
                _uiState.update { validar(it.copy(descripcion = evento.valor, formularioTocado = true)) }
            is FormularioEvento.CategoriaSeleccionada ->
                _uiState.update { validar(it.copy(categoria = evento.categoria, formularioTocado = true)) }
            is FormularioEvento.PrioridadSeleccionada ->
                _uiState.update { validar(it.copy(prioridad = evento.prioridad, formularioTocado = true)) }
            is FormularioEvento.EstadoSeleccionado ->
                _uiState.update { it.copy(estado = evento.estado) }
            FormularioEvento.Guardar -> guardar()
        }
    }

    private fun validar(estado: FormularioUiState): FormularioUiState = estado.copy(
        errorTitulo = ValidadorRecordatorio.validarTitulo(estado.titulo),
        errorDescripcion = ValidadorRecordatorio.validarDescripcion(estado.descripcion),
        errorCategoria = ValidadorRecordatorio.validarCategoria(estado.categoria),
        errorPrioridad = ValidadorRecordatorio.validarPrioridad(estado.prioridad),
    )

    private fun guardar() {
        val actual = _uiState.value
        if (!actual.puedeGuardar) return
        val categoria = actual.categoria ?: return
        val prioridad = actual.prioridad ?: return
        val titulo = actual.titulo.trim()
        val descripcion = actual.descripcion.trim().ifBlank { null }

        _uiState.update { it.copy(envio = EstadoEnvio.Enviando) }
        viewModelScope.launch {
            val resultado = try {
                val original = actual.original
                if (original != null) {
                    repositorio.actualizar(
                        original.copy(
                            titulo = titulo,
                            descripcion = descripcion,
                            categoria = categoria,
                            prioridad = prioridad,
                            estado = actual.estado,
                        ),
                    )
                    EstadoEnvio.Exito(original.id)
                } else {
                    val creado = repositorio.crear(
                        NuevoRecordatorio(titulo, descripcion, categoria, prioridad, actual.estado),
                    )
                    EstadoEnvio.Exito(creado.id)
                }
            } catch (e: SQLiteException) {
                // Error de almacenamiento local: se informa sin cerrar la aplicación.
                EstadoEnvio.Error("No se pudo guardar en el dispositivo. ${e.message.orEmpty()}")
            }
            _uiState.update { it.copy(envio = resultado) }
        }
    }
}
