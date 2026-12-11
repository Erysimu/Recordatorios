package cl.mlopez.recordatorios.model

enum class Tema(val etiqueta: String) {
    SISTEMA("Según el sistema"),
    CLARO("Claro"),
    OSCURO("Oscuro"),
}

enum class OrdenListado(val etiqueta: String) {
    RECIENTES("Más recientes"),
    PRIORIDAD("Prioridad"),
    TITULO("Título (A-Z)"),
}

/**
 * Modelo propio de preferencias (no expone las claves de DataStore).
 * [predeterminadas] indica qué preferencias aún no tienen valor guardado y
 * [invalidas] cuáles tenían un valor desconocido y se reemplazaron por el predeterminado.
 */
data class Preferencias(
    val tema: Tema = Tema.SISTEMA,
    val mostrarCompletados: Boolean = true,
    val orden: OrdenListado = OrdenListado.RECIENTES,
    val predeterminadas: Set<String> = emptySet(),
    val invalidas: Set<String> = emptySet(),
)
