package cl.mlopez.recordatorios.data.auth

import cl.mlopez.recordatorios.model.EstadoSesion
import cl.mlopez.recordatorios.model.ResultadoAuth
import cl.mlopez.recordatorios.model.Usuario
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Implementación con Firebase Authentication. Las contraseñas no se guardan en la app:
 * se envían una sola vez a Firebase, que administra el token de sesión de forma segura.
 */
class FirebaseAuthRepository(private val auth: FirebaseAuth) : AuthRepository {

    private val _estado = MutableStateFlow<EstadoSesion>(
        auth.currentUser?.let { EstadoSesion.Activa(it.aUsuario()) } ?: EstadoSesion.SinSesion,
    )
    override val estado: StateFlow<EstadoSesion> = _estado.asStateFlow()

    override val uidActual: String? get() = auth.currentUser?.uid

    init {
        // Cualquier cambio de sesión (inicio, cierre, expiración) se refleja en el estado.
        auth.addAuthStateListener { firebase ->
            val usuario = firebase.currentUser
            if (usuario != null) {
                _estado.value = EstadoSesion.Activa(usuario.aUsuario())
            } else if (_estado.value !is EstadoSesion.Invalida) {
                _estado.value = EstadoSesion.SinSesion
            }
        }
    }

    override suspend fun registrar(email: String, contrasena: String): ResultadoAuth = ejecutar {
        auth.createUserWithEmailAndPassword(email.trim(), contrasena).await().user
    }

    override suspend fun iniciarSesion(email: String, contrasena: String): ResultadoAuth = ejecutar {
        auth.signInWithEmailAndPassword(email.trim(), contrasena).await().user
    }

    override suspend fun verificarSesion() {
        val usuario = auth.currentUser ?: return
        try {
            usuario.reload().await()          // falla si la cuenta fue eliminada o deshabilitada
            usuario.getIdToken(true).await()  // falla si el token fue revocado
        } catch (e: FirebaseAuthInvalidUserException) {
            _estado.value = EstadoSesion.Invalida("Tu sesión ya no es válida. Vuelve a iniciar sesión.")
            auth.signOut()
        } catch (e: FirebaseException) {
            // Sin red u otro error temporal: se mantiene la sesión local y se verifica en otro momento.
        }
    }

    override fun cerrarSesion() {
        auth.signOut()
        _estado.value = EstadoSesion.SinSesion
    }

    private suspend fun ejecutar(operacion: suspend () -> FirebaseUser?): ResultadoAuth = try {
        val usuario = operacion()
        if (usuario != null) ResultadoAuth.Exito(usuario.aUsuario())
        else ResultadoAuth.Error("No se pudo obtener la cuenta.")
    } catch (e: FirebaseAuthWeakPasswordException) {
        ResultadoAuth.Error("La contraseña es muy débil: usa al menos 6 caracteres.")
    } catch (e: FirebaseAuthUserCollisionException) {
        ResultadoAuth.Error("Ya existe una cuenta con ese correo.")
    } catch (e: FirebaseAuthInvalidUserException) {
        ResultadoAuth.Error("No existe una cuenta con ese correo o fue deshabilitada.")
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        ResultadoAuth.Error("Correo o contraseña incorrectos.")
    } catch (e: FirebaseTooManyRequestsException) {
        ResultadoAuth.Error("Demasiados intentos. Espera un momento e inténtalo de nuevo.")
    } catch (e: FirebaseNetworkException) {
        ResultadoAuth.Error("Sin conexión. Revisa tu internet e inténtalo de nuevo.")
    } catch (e: FirebaseAuthException) {
        ResultadoAuth.Error("No se pudo autenticar (${e.errorCode}).")
    } catch (e: FirebaseException) {
        ResultadoAuth.Error("Error del servicio de autenticación. Inténtalo más tarde.")
    }

    private fun FirebaseUser.aUsuario() = Usuario(uid = uid, email = email.orEmpty())
}
