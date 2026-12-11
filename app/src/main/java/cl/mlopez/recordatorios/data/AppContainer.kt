package cl.mlopez.recordatorios.data

import android.content.Context
import cl.mlopez.recordatorios.data.auth.AuthRepository
import cl.mlopez.recordatorios.data.auth.FirebaseAuthRepository
import cl.mlopez.recordatorios.data.local.AppDatabase
import cl.mlopez.recordatorios.data.preferencias.PreferenciasRepository
import cl.mlopez.recordatorios.data.preferencias.dataStorePreferencias
import cl.mlopez.recordatorios.data.remote.FirestoreDataSource
import cl.mlopez.recordatorios.model.EstadoSesion
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.memoryCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** Contenedor de dependencias: una sola instancia de cada fuente de datos. */
class AppContainer(context: Context) {

    private val alcanceApp = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val conectividad = MonitorConectividad(context)
    val preferencias = PreferenciasRepository(context.dataStorePreferencias)
    val auth: AuthRepository = FirebaseAuthRepository(FirebaseAuth.getInstance())

    private val firestore = FirebaseFirestore.getInstance().apply {
        // Room es la caché local y fuente de verdad: Firestore no necesita otra caché persistente.
        firestoreSettings = firestoreSettings { setLocalCacheSettings(memoryCacheSettings {}) }
    }

    private val baseDeDatos = AppDatabase.obtener(context)

    val repositorio: RecordatorioRepository = RecordatorioRepositoryLocalFirst(
        dao = baseDeDatos.recordatorioDao(),
        remoto = FirestoreDataSource(firestore),
        auth = auth,
        preferencias = preferencias,
        conectividad = conectividad,
        alcanceApp = alcanceApp,
    )

    /** Sincroniza al recuperar la red o al iniciar sesión; verifica la sesión al abrir la app. */
    @OptIn(FlowPreview::class)
    fun iniciar() {
        alcanceApp.launch { auth.verificarSesion() }
        alcanceApp.launch {
            combine(conectividad.conectado, auth.estado) { red, sesion -> red && sesion is EstadoSesion.Activa }
                .debounce(800)
                .filter { it }
                .collect { repositorio.sincronizar() }
        }
    }
}
