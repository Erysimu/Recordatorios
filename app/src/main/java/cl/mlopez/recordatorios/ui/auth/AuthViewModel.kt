package cl.mlopez.recordatorios.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mlopez.recordatorios.data.auth.AuthRepository
import cl.mlopez.recordatorios.model.EstadoSesion
import cl.mlopez.recordatorios.model.ResultadoAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val esRegistro: Boolean = false,
    val email: String = "",
    val contrasena: String = "",
    val enCurso: Boolean = false,
    val error: String? = null,
) {
    val emailValido: Boolean get() = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val puedeEnviar: Boolean get() = emailValido && contrasena.length >= 6 && !enCurso
}

/** La contraseña solo vive en memoria mientras se escribe; nunca se guarda en DataStore ni Room. */
class AuthViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(error = (auth.estado.value as? EstadoSesion.Invalida)?.motivo),
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun cambiarEmail(valor: String) = _uiState.update { it.copy(email = valor, error = null) }
    fun cambiarContrasena(valor: String) = _uiState.update { it.copy(contrasena = valor, error = null) }
    fun alternarModo() = _uiState.update { it.copy(esRegistro = !it.esRegistro, error = null) }

    fun enviar() {
        val actual = _uiState.value
        if (!actual.puedeEnviar) return
        _uiState.update { it.copy(enCurso = true, error = null) }
        viewModelScope.launch {
            val resultado = if (actual.esRegistro) {
                auth.registrar(actual.email, actual.contrasena)
            } else {
                auth.iniciarSesion(actual.email, actual.contrasena)
            }
            _uiState.update {
                when (resultado) {
                    // Con éxito, el estado de sesión cambia y la app navega sola al listado.
                    is ResultadoAuth.Exito -> it.copy(enCurso = false, contrasena = "")
                    is ResultadoAuth.Error -> it.copy(enCurso = false, error = resultado.mensaje)
                }
            }
        }
    }
}
