package cl.mlopez.recordatorios.data.remote

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Fuente remota basada en Cloud Firestore. Estructura: users/{uid}/reminders/{reminderId}.
 * El id del documento es el mismo id (UUID) de Room, por lo que un reintento con set()
 * sobrescribe el mismo documento en lugar de crear una copia.
 */
class FirestoreDataSource(private val firestore: FirebaseFirestore) {

    private fun coleccion(uid: String) =
        firestore.collection("users").document(uid).collection("reminders")

    suspend fun listar(uid: String): ResultadoRemoto<List<Map<String, Any?>>> = llamar {
        coleccion(uid).get().await().documents.mapNotNull { it.data }
    }

    suspend fun guardar(uid: String, id: String, datos: Map<String, Any?>): ResultadoRemoto<Unit> = llamar {
        coleccion(uid).document(id).set(datos).await()
        Unit
    }

    suspend fun eliminar(uid: String, id: String): ResultadoRemoto<Unit> = llamar {
        coleccion(uid).document(id).delete().await()
        Unit
    }

    private suspend fun <T> llamar(operacion: suspend () -> T): ResultadoRemoto<T> = try {
        ResultadoRemoto.Exito(withTimeout(TIEMPO_MAXIMO_MS) { operacion() })
    } catch (e: TimeoutCancellationException) {
        ResultadoRemoto.Timeout
    } catch (e: FirebaseFirestoreException) {
        when (e.code) {
            Code.PERMISSION_DENIED -> ResultadoRemoto.Denegado("Acceso denegado por las reglas de seguridad.")
            Code.UNAUTHENTICATED -> ResultadoRemoto.SinSesion
            Code.UNAVAILABLE -> ResultadoRemoto.SinConexion
            Code.DEADLINE_EXCEEDED -> ResultadoRemoto.Timeout
            Code.INVALID_ARGUMENT, Code.FAILED_PRECONDITION -> ResultadoRemoto.Denegado("Datos rechazados por el servicio.")
            else -> ResultadoRemoto.ErrorServidor(e.code.name)
        }
    } catch (e: FirebaseNetworkException) {
        ResultadoRemoto.SinConexion
    }

    private companion object {
        const val TIEMPO_MAXIMO_MS = 15_000L
    }
}
