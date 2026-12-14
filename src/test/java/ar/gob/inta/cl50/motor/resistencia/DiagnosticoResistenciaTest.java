package ar.gob.inta.cl50.motor.resistencia;

import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.CriterioDiagnostico;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.ValoresPublicados;
import ar.gob.inta.cl50.motor.AnalizadorPoblacion;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.comparacion.ComparadorPoblaciones;
import ar.gob.inta.cl50.motor.comparacion.RazonDosisLetal;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Diagnóstico de resistencia (ESPECIFICACION §9).
 */
class DiagnosticoResistenciaTest {

    private final AnalizadorPoblacion analizador = new AnalizadorPoblacion();
    private final OpcionesAnalisis op = OpcionesAnalisis.porDefecto();

    private ResultadoPoblacion lit023() {
        return analizador.analizar(new Poblacion("LIT 023", List.of(new Grupo(0, 60, 4), new Grupo(4, 361, 16),
                new Grupo(5.8, 382, 37), new Grupo(8.2, 352, 89), new Grupo(11, 397, 142), new Grupo(16.8, 363, 189),
                new Grupo(34.3, 180, 161), new Grupo(51.4, 191, 191))), op);
    }

    private ResultadoPoblacion conflict() {
        return analizador.analizar(new Poblacion("Conflict", List.of(new Grupo(0, 30, 0), new Grupo(0.02, 48, 12),
                new Grupo(0.03, 50, 15), new Grupo(0.05, 50, 31), new Grupo(0.07, 48, 31), new Grupo(0.10, 59, 52))), op);
    }

    private ResultadoPoblacion lambert() {
        return analizador.analizar(new Poblacion("Lambert", List.of(new Grupo(0, 359, 7), new Grupo(0.10, 70, 22),
                new Grupo(0.20, 49, 27), new Grupo(0.30, 50, 38), new Grupo(0.50, 50, 48))), op);
    }

    /**
     * El error encontrado en los cálculos manuales del laboratorio: la RR se calcula con la CL50
     * estimada (15,018 / 6,7 = 2,24, resistente), no con el límite inferior (12,753 / 6,7 = 1,90).
     */
    @Test
    void rrUsaLaCL50EstimadaNoElLimite() {
        ValoresPublicados a26 = new ValoresPublicados(6.7, 6.0, 7.5, null, null, null, "prueba");
        DiagnosticoResistencia.Resultado d = DiagnosticoResistencia.evaluar(lit023(), a26,
                CriterioDiagnostico.NO_SUPERPOSICION);
        assertEquals(15.018 / 6.7, d.rr50().rr(), 1e-3);
        assertEquals(Clasificacion.RESISTENTE, d.clasificacion());
        assertTrue(d.referenciaPublicada());
        assertNull(d.rr50().icSinH(), "con valores publicados no hay IC sin H");
        assertEquals(1, d.razones().size(), "sin CL99 publicada solo hay RR50");
    }

    /**
     * Caso real del laboratorio (D-027): de INTA A26 solo se conoce la CL50 = 6,7, sin intervalo.
     * Se clasifica solo por la RR50, como el laboratorio: 15,018 / 6,7 = 2,24 → resistente.
     */
    @Test
    void referenciaConSoloLaCL50ClasificaPorRr50() {
        ValoresPublicados a26 = new ValoresPublicados(6.7, null, null, null, null, null, "");
        for (CriterioDiagnostico c : CriterioDiagnostico.values()) {
            DiagnosticoResistencia.Resultado d = DiagnosticoResistencia.evaluar(lit023(), a26, c);
            assertEquals(15.018 / 6.7, d.rr50().rr(), 1e-3);
            assertNull(d.rr50().icCorregido());
            assertEquals(Clasificacion.RESISTENTE, d.clasificacion(), "2,24 ≥ 2, como el cálculo del laboratorio");
            assertTrue(d.soloPorRr());
        }
        // RR50 < 2: sin el IC de la referencia no se separa susceptible de incipiente.
        DiagnosticoResistencia.Resultado bajo = DiagnosticoResistencia.evaluar(lit023(),
                new ValoresPublicados(20.0, null, null, null, null, null, ""), CriterioDiagnostico.NO_SUPERPOSICION);
        assertEquals(Clasificacion.RR_MENOR_QUE_DOS, bajo.clasificacion());
        // Con un solo límite cargado es un error (o van los dos o ninguno).
        assertThrows(ar.gob.inta.cl50.motor.ErrorAnalisis.class, () -> DiagnosticoResistencia.evaluar(lit023(),
                new ValoresPublicados(6.7, 5.9, null, null, null, null, ""), CriterioDiagnostico.NO_SUPERPOSICION));
    }

    /** Con datos crudos, la RR sin H es la inversa de la razón del software de referencia (§6.9). */
    @Test
    void rrSinHEsLaInversaDeLaRazon() {
        ResultadoPoblacion ref = conflict();
        ResultadoPoblacion pob = lambert();
        DiagnosticoResistencia.Resultado d = DiagnosticoResistencia.evaluar(pob, ref, CriterioDiagnostico.IC_RR_SIN_H);
        RazonDosisLetal razon = ComparadorPoblaciones.razon(ref, pob, NivelLetal.CL50,
                ComparadorPoblaciones.VALOR_CRITICO_RAZON, false);
        RazonResistencia rr = d.rr50();
        assertEquals(1.0 / razon.razon(), rr.rr(), 1e-12);
        assertEquals(1.0 / razon.superior(), rr.icSinH().inferior(), 1e-12);
        assertEquals(1.0 / razon.inferior(), rr.icSinH().superior(), 1e-12);
        // Lambert: CL50 0,162 vs Conflict 0,041 → RR ≈ 3,9: resistente.
        assertEquals(Clasificacion.RESISTENTE, d.clasificacion());
        assertEquals(2, d.razones().size());
    }

    @Test
    void mismaPoblacionEsSusceptible() {
        ResultadoPoblacion p = lit023();
        DiagnosticoResistencia.Resultado d = DiagnosticoResistencia.evaluar(p, p, CriterioDiagnostico.NO_SUPERPOSICION);
        assertEquals(1.0, d.rr50().rr(), 1e-12);
        assertEquals(Clasificacion.SUSCEPTIBLE, d.clasificacion());
        assertTrue(d.criteriosCoinciden());
    }

    @Test
    void masSusceptibleQueLaReferencia() {
        DiagnosticoResistencia.Resultado d = DiagnosticoResistencia.evaluar(conflict(), lambert(),
                CriterioDiagnostico.NO_SUPERPOSICION);
        assertTrue(d.rr50().rr() < 1);
        assertEquals(Clasificacion.MAS_SUSCEPTIBLE_QUE_REFERENCIA, d.clasificacion());
    }

    /** El IC corregido por H es más ancho que el del software de referencia cuando H &gt; 1. */
    @Test
    void icCorregidoEsMasAnchoConHeterogeneidad() {
        ResultadoPoblacion p = lit023(); // H ≈ 3,97
        DiagnosticoResistencia.Resultado d = DiagnosticoResistencia.evaluar(p, conflict(), CriterioDiagnostico.IC_RR_CORREGIDO);
        RazonResistencia rr = d.rr50();
        assertTrue(rr.icCorregido().superior() / rr.icCorregido().inferior()
                > rr.icSinH().superior() / rr.icSinH().inferior());
    }
}
