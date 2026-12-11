package cl.mlopez.recordatorios.ui.navigation

/** Rutas del grafo de navegación. Solo el identificador viaja entre pantallas. */
object Rutas {
    const val LISTADO = "listado"
    const val CREAR = "crear"
    const val AJUSTES = "ajustes"
    const val ARG_ID = "recordatorioId"
    const val DETALLE = "detalle/{$ARG_ID}"
    const val EDITAR = "editar/{$ARG_ID}"

    fun detalle(id: String): String = "detalle/$id"
    fun editar(id: String): String = "editar/$id"
}
