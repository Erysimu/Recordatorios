package cl.mlopez.recordatorios.ui.formulario

import cl.mlopez.recordatorios.model.Categoria
import cl.mlopez.recordatorios.model.EstadoRecordatorio
import cl.mlopez.recordatorios.model.Prioridad
import cl.mlopez.recordatorios.model.Recordatorio

/** Estado del envío: solo puede estar en una de estas situaciones a la vez. */
sealed interface EstadoEnvio {
    data object Inactivo : EstadoEnvio
    data object Enviando : EstadoEnvio
    data class Exito(val id: String) : EstadoEnvio
    data class Error(val mensaje: String) : EstadoEnvio
}

/** Estado inmutable del formulario de creación y edición. */
data class FormularioUiState(
    val original: Recordatorio? = null,
    val cargando: Boolean = false,
    val noEncontrado: Boolean = false,
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: Categoria? = null,
    val prioridad: Prioridad? = null,
    val estado: EstadoRecordatorio = EstadoRecordatorio.PENDIENTE,
    val errorTitulo: String? = null,
    val errorDescripcion: String? = null,
    val errorCategoria: String? = null,
    val errorPrioridad: String? = null,
    val formularioTocado: Boolean = false,
    val envio: EstadoEnvio = EstadoEnvio.Inactivo,
) {
    val esEdicion: Boolean get() = original != null

    val esValido: Boolean
        get() = errorTitulo == null && errorDescripcion == null &&
            errorCategoria == null && errorPrioridad == null

    val enviando: Boolean get() = envio is EstadoEnvio.Enviando

    val puedeGuardar: Boolean get() = esValido && !enviando && !cargando
}

/** Eventos que la interfaz envía al ViewModel. */
sealed interface FormularioEvento {
    data class TituloCambiado(val valor: String) : FormularioEvento
    data class DescripcionCambiada(val valor: String) : FormularioEvento
    data class CategoriaSeleccionada(val categoria: Categoria) : FormularioEvento
    data class PrioridadSeleccionada(val prioridad: Prioridad) : FormularioEvento
    data class EstadoSeleccionado(val estado: EstadoRecordatorio) : FormularioEvento
    data object Guardar : FormularioEvento
}
