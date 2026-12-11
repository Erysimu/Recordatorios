package cl.mlopez.recordatorios.data.preferencias

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.mlopez.recordatorios.model.OrdenListado
import cl.mlopez.recordatorios.model.Preferencias
import cl.mlopez.recordatorios.model.Tema
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Única instancia de DataStore para toda la aplicación (delegado a nivel de archivo). */
val Context.dataStorePreferencias: DataStore<Preferences> by preferencesDataStore(name = "preferencias_usuario")

/**
 * DataStore guarda solo configuraciones simples. Los recordatorios (registros estructurados)
 * se guardan en Room, y no se guardan contraseñas, credenciales ni tokens.
 */
class PreferenciasRepository(private val dataStore: DataStore<Preferences>) {

    private object Claves {
        val TEMA = stringPreferencesKey("tema")
        val MOSTRAR_COMPLETADOS = booleanPreferencesKey("mostrar_completados")
        val ORDEN = stringPreferencesKey("orden_listado")
        // uid (identificador público, no es una credencial) de la última cuenta que cerró sesión,
        // usado solo para la prueba de seguridad entre cuentas.
        val UID_CUENTA_ANTERIOR = stringPreferencesKey("uid_cuenta_anterior")
    }

    val uidCuentaAnterior: Flow<String?> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it[Claves.UID_CUENTA_ANTERIOR] }

    suspend fun recordarCuentaAnterior(uid: String) {
        dataStore.edit { it[Claves.UID_CUENTA_ANTERIOR] = uid }
    }

    val preferencias: Flow<Preferencias> = dataStore.data
        .catch { error ->
            // Error de lectura recuperable: se usan los valores predeterminados.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::aModelo)

    private fun aModelo(datos: Preferences): Preferencias {
        val predeterminadas = mutableSetOf<String>()
        val invalidas = mutableSetOf<String>()

        val tema = when (val guardado = datos[Claves.TEMA]) {
            null -> Tema.SISTEMA.also { predeterminadas += "tema" }
            else -> Tema.entries.firstOrNull { it.name == guardado }
                ?: Tema.SISTEMA.also { invalidas += "tema" }
        }
        val mostrarCompletados = datos[Claves.MOSTRAR_COMPLETADOS]
            ?: true.also { predeterminadas += "mostrar_completados" }
        val orden = when (val guardado = datos[Claves.ORDEN]) {
            null -> OrdenListado.RECIENTES.also { predeterminadas += "orden_listado" }
            else -> OrdenListado.entries.firstOrNull { it.name == guardado }
                ?: OrdenListado.RECIENTES.also { invalidas += "orden_listado" }
        }
        return Preferencias(tema, mostrarCompletados, orden, predeterminadas, invalidas)
    }

    suspend fun cambiarTema(tema: Tema) {
        dataStore.edit { it[Claves.TEMA] = tema.name }
    }

    suspend fun cambiarMostrarCompletados(mostrar: Boolean) {
        dataStore.edit { it[Claves.MOSTRAR_COMPLETADOS] = mostrar }
    }

    suspend fun cambiarOrden(orden: OrdenListado) {
        dataStore.edit { it[Claves.ORDEN] = orden.name }
    }

    /** Solo para pruebas: guarda un valor desconocido para comprobar el valor predeterminado. */
    suspend fun guardarValorInvalidoDePrueba() {
        dataStore.edit { it[Claves.ORDEN] = "ORDEN_DESCONOCIDO" }
    }

    suspend fun restablecer() {
        dataStore.edit {
            it.remove(Claves.TEMA)
            it.remove(Claves.MOSTRAR_COMPLETADOS)
            it.remove(Claves.ORDEN)
        }
    }
}
