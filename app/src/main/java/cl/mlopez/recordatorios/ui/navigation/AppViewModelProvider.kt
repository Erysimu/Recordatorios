package cl.mlopez.recordatorios.ui.navigation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.mlopez.recordatorios.RecordatoriosApp
import cl.mlopez.recordatorios.data.AppContainer
import cl.mlopez.recordatorios.ui.ajustes.AjustesViewModel
import cl.mlopez.recordatorios.ui.auth.AuthViewModel
import cl.mlopez.recordatorios.ui.detalle.DetalleViewModel
import cl.mlopez.recordatorios.ui.formulario.FormularioViewModel
import cl.mlopez.recordatorios.ui.listado.ListadoViewModel

/** Entrega a cada ViewModel las dependencias del contenedor de la aplicación. */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { ListadoViewModel(contenedor().repositorio) }
        initializer { FormularioViewModel(createSavedStateHandle(), contenedor().repositorio) }
        initializer { DetalleViewModel(createSavedStateHandle(), contenedor().repositorio) }
        initializer { AjustesViewModel(contenedor().preferencias, contenedor().auth, contenedor().repositorio) }
        initializer { AuthViewModel(contenedor().auth) }
    }

    private fun CreationExtras.contenedor(): AppContainer =
        (checkNotNull(this[APPLICATION_KEY]) as RecordatoriosApp).contenedor
}
