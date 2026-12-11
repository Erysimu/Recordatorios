package cl.mlopez.recordatorios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import cl.mlopez.recordatorios.model.EstadoSesion
import cl.mlopez.recordatorios.model.Preferencias
import cl.mlopez.recordatorios.model.Tema
import cl.mlopez.recordatorios.ui.auth.AuthRoute
import cl.mlopez.recordatorios.ui.auth.AuthViewModel
import cl.mlopez.recordatorios.ui.auth.VerificandoSesionScreen
import cl.mlopez.recordatorios.ui.navigation.AppNavHost
import cl.mlopez.recordatorios.ui.navigation.AppViewModelProvider
import cl.mlopez.recordatorios.ui.theme.RecordatoriosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val contenedor = (application as RecordatoriosApp).contenedor
        setContent {
            val prefs by contenedor.preferencias.preferencias.collectAsStateWithLifecycle(initialValue = Preferencias())
            val sesion by contenedor.auth.estado.collectAsStateWithLifecycle()
            val oscuro = when (prefs.tema) {
                Tema.SISTEMA -> isSystemInDarkTheme()
                Tema.CLARO -> false
                Tema.OSCURO -> true
            }
            RecordatoriosTheme(darkTheme = oscuro) {
                when (val estado = sesion) {
                    EstadoSesion.Verificando -> VerificandoSesionScreen()
                    EstadoSesion.SinSesion, is EstadoSesion.Invalida -> {
                        val authViewModel: AuthViewModel = viewModel(factory = AppViewModelProvider.Factory)
                        AuthRoute(authViewModel)
                    }
                    // key(uid): al cambiar de cuenta se descarta la navegación y los ViewModel anteriores,
                    // de modo que la nueva sesión nunca ve el estado de la sesión previa.
                    is EstadoSesion.Activa -> key(estado.usuario.uid) {
                        val navController = rememberNavController()
                        AppNavHost(navController = navController)
                    }
                }
            }
        }
    }
}
