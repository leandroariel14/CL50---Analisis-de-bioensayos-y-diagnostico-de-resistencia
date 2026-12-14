package ar.gob.inta.cl50.textos;

import ar.gob.inta.cl50.datos.CriterioHeterogeneidad;
import ar.gob.inta.cl50.datos.CriterioDiagnostico;
import ar.gob.inta.cl50.datos.ModoReplicas;
import ar.gob.inta.cl50.datos.RespuestaNatural;
import ar.gob.inta.cl50.motor.CodigoAdvertencia;
import ar.gob.inta.cl50.motor.CodigoError;
import ar.gob.inta.cl50.motor.ajuste.TratamientoC;
import ar.gob.inta.cl50.motor.resistencia.Clasificacion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Todo código tiene su texto en textos.properties (ESPECIFICACION §11.4). */
class TextosTest {

    private static void tieneTexto(String prefijo, Enum<?>[] valores) {
        for (Enum<?> v : valores) {
            String t = Textos.de(prefijo, v);
            assertFalse(t.startsWith("??"), "Falta el texto " + prefijo + "." + v.name());
        }
    }

    @Test
    void todosLosCodigosTienenTexto() {
        tieneTexto("error", CodigoError.values());
        tieneTexto("advertencia", CodigoAdvertencia.values());
        tieneTexto("clasificacion", Clasificacion.values());
        tieneTexto("criterio", CriterioDiagnostico.values());
        tieneTexto("tratamientoC", TratamientoC.values());
        tieneTexto("respuestaNatural", RespuestaNatural.values());
        tieneTexto("heterogeneidad", CriterioHeterogeneidad.values());
        tieneTexto("replicas", ModoReplicas.values());
    }

    @Test
    void numerosConComaDecimal() {
        assertEquals("Mortalidad del control alta (12,5 %). Verifique el ensayo.",
                Textos.texto("advertencia.CONTROL_ALTO", 12.5));
    }
}
