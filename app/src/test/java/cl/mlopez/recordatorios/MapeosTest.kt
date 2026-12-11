package cl.mlopez.recordatorios

import cl.mlopez.recordatorios.data.local.OperacionPendiente
import cl.mlopez.recordatorios.data.local.RecordatorioEntity
import cl.mlopez.recordatorios.data.mapper.aDocumento
import cl.mlopez.recordatorios.data.mapper.aDominio
import cl.mlopez.recordatorios.data.mapper.aEntidadSincronizada
import cl.mlopez.recordatorios.model.Categoria
import cl.mlopez.recordatorios.model.EstadoSincronizacion
import cl.mlopez.recordatorios.model.Prioridad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapeosTest {

    private val entidad = RecordatorioEntity(
        id = "abc-123",
        uid = "usuario-A",
        titulo = "Entregar informe",
        descripcion = null,
        categoria = Categoria.Trabajo.nombre,
        prioridad = Prioridad.ALTA.name,
        estado = "PENDIENTE",
        fechaLimiteEpochDia = null,
        creadoEn = 10L,
        actualizadoEn = 20L,
        operacionPendiente = OperacionPendiente.CREAR.name,
    )

    @Test fun entidadPendienteSeMuestraComoPendiente() =
        assertEquals(EstadoSincronizacion.PENDIENTE, entidad.aDominio()?.sincronizacion)

    @Test fun documentoIncluyeDuenoYContratoRemoto() {
        val doc = entidad.aDocumento()
        assertEquals("usuario-A", doc["ownerUid"])
        assertEquals("work", doc["category"])
        assertEquals("high", doc["priority"])
    }

    @Test fun idaYVueltaConservaElMismoId() {
        val deVuelta = entidad.aDocumento().aEntidadSincronizada("usuario-A")
        assertEquals(entidad.id, deVuelta?.id)
        assertEquals(OperacionPendiente.NINGUNA.name, deVuelta?.operacionPendiente)
    }

    @Test fun documentoDeOtraCuentaSeDescarta() =
        assertNull(entidad.aDocumento().aEntidadSincronizada("usuario-B"))
}
