package cl.mlopez.recordatorios

import android.app.Application
import cl.mlopez.recordatorios.data.AppContainer

class RecordatoriosApp : Application() {

    lateinit var contenedor: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = AppContainer(this)
        contenedor.iniciar()
    }
}
