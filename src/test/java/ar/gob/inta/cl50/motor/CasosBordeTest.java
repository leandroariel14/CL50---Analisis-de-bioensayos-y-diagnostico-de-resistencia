package ar.gob.inta.cl50.motor;

import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.Modelo;
import ar.gob.inta.cl50.datos.ModoReplicas;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.RespuestaNatural;
import ar.gob.inta.cl50.motor.ajuste.TratamientoC;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Casos límite del motor (ESPECIFICACION §6.3, §6.4, §8 y §12.10).
 */
class CasosBordeTest {

    private final AnalizadorPoblacion analizador = new AnalizadorPoblacion();
    private final OpcionesAnalisis op = OpcionesAnalisis.porDefecto();

    /** LIT 023 de §12.6, como base de varias pruebas. */
    private static List<Grupo> lit023() {
        return List.of(new Grupo(0, 60, 4), new Grupo(4, 361, 16), new Grupo(5.8, 382, 37),
                new Grupo(8.2, 352, 89), new Grupo(11, 397, 142), new Grupo(16.8, 363, 189),
                new Grupo(34.3, 180, 161), new Grupo(51.4, 191, 191));
    }

    private ErrorAnalisis error(List<Grupo> grupos) {
        return assertThrows(ErrorAnalisis.class, () -> analizador.analizar(new Poblacion("P", grupos), op));
    }

    @Test
    void controlConTodosMuertosEsError() {
        List<Grupo> g = new ArrayList<>(lit023());
        g.set(0, new Grupo(0, 60, 60));
        assertEquals(CodigoError.CONTROL_TOTAL, error(g).codigo());
    }

    @Test
    void unaSolaConcentracionEsError() {
        assertEquals(CodigoError.POCAS_DOSIS,
                error(List.of(new Grupo(0, 50, 1), new Grupo(5, 50, 20), new Grupo(5, 40, 18))).codigo());
    }

    @Test
    void muertosMayoresQueNEsError() {
        ErrorAnalisis e = error(List.of(new Grupo(1, 50, 10), new Grupo(2, 50, 51), new Grupo(4, 50, 40)));
        assertEquals(CodigoError.R_INVALIDO, e.codigo());
        assertEquals(2, e.parametros().getFirst(), "debe indicar el número de fila");
    }

    @Test
    void nCeroEsError() {
        assertEquals(CodigoError.N_INVALIDO,
                error(List.of(new Grupo(1, 0, 0), new Grupo(2, 50, 20), new Grupo(4, 50, 40))).codigo());
    }

    @Test
    void sinMortalidadEsError() {
        assertEquals(CodigoError.SIN_RESPUESTA,
                error(List.of(new Grupo(1, 50, 0), new Grupo(2, 50, 0), new Grupo(4, 50, 0))).codigo());
    }

    @Test
    void separacionCompletaEsError() {
        assertEquals(CodigoError.SEPARACION,
                error(List.of(new Grupo(1, 50, 0), new Grupo(2, 50, 0), new Grupo(4, 50, 50), new Grupo(8, 50, 50))).codigo());
    }

    @Test
    void separacionCuasiCompletaEsError() {
        // Una sola mortalidad intermedia entre 0 % y 100 %.
        assertEquals(CodigoError.SEPARACION,
                error(List.of(new Grupo(1, 50, 0), new Grupo(2, 50, 25), new Grupo(4, 50, 50))).codigo());
    }

    @Test
    void controlSinMuertosNoEstimaC() {
        List<Grupo> g = new ArrayList<>(lit023());
        g.set(0, new Grupo(0, 60, 0));
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", g), op);
        assertEquals(TratamientoC.CERO, r.ajuste().tratamientoC());
        assertEquals(2, r.ajuste().numParametros());
        assertTrue(r.bondad().filas().stream().noneMatch(f -> f.control()), "el control no entra en el χ²");
        assertTrue(r.tieneAdvertencia(CodigoAdvertencia.C_NO_ESTIMADA_CONTROL_CERO));
    }

    @Test
    void sinControlConPocasDosisNoEstimaC() {
        List<Grupo> g = List.of(new Grupo(1, 50, 5), new Grupo(2, 50, 20), new Grupo(4, 50, 40));
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", g), op);
        assertEquals(TratamientoC.CERO, r.ajuste().tratamientoC());
        assertTrue(r.tieneAdvertencia(CodigoAdvertencia.C_NO_ESTIMABLE));
        assertTrue(r.tieneAdvertencia(CodigoAdvertencia.SIN_CONTROL));
    }

    @Test
    void dosConcentracionesSinGradosDeLibertad() {
        List<Grupo> g = List.of(new Grupo(1, 50, 10), new Grupo(4, 50, 40));
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", g), op);
        assertEquals(0, r.bondad().gl());
        assertFalse(r.correccionHeterogeneidad(), "sin gl no se corrige");
        assertTrue(r.tieneAdvertencia(CodigoAdvertencia.SIN_GRADOS_DE_LIBERTAD));
    }

    @Test
    void fijaControlUsaAbbott() {
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", lit023()),
                op.conRespuestaNatural(RespuestaNatural.FIJA_CONTROL));
        assertEquals(TratamientoC.FIJA_CONTROL, r.ajuste().tratamientoC());
        assertEquals(4.0 / 60.0, r.ajuste().c(), 1e-15);
    }

    @Test
    void ningunaIgnoraElControl() {
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", lit023()),
                op.conRespuestaNatural(RespuestaNatural.NINGUNA));
        assertEquals(0.0, r.ajuste().c());
        assertTrue(r.tieneAdvertencia(CodigoAdvertencia.CONTROL_IGNORADO));
    }

    @Test
    void controlesReplicadosSeSuman() {
        List<Grupo> g = new ArrayList<>(lit023());
        g.set(0, new Grupo(0, 30, 1));
        g.add(new Grupo(0, 30, 3));
        ResultadoPoblacion sumado = analizador.analizar(new Poblacion("P", g), op);
        ResultadoPoblacion original = analizador.analizar(new Poblacion("P", lit023()), op);
        assertEquals(original.dosisLetal(NivelLetal.CL50).valor(), sumado.dosisLetal(NivelLetal.CL50).valor(), 1e-9);
    }

    /**
     * Réplicas sumadas o separadas: mismos a, b y CL; distinto χ², gl y límites (§4.3).
     */
    @Test
    void replicasSumadasVsSeparadas() {
        List<Grupo> g = List.of(new Grupo(0, 60, 4),
                new Grupo(4, 180, 10), new Grupo(4, 181, 6),
                new Grupo(8.2, 176, 50), new Grupo(8.2, 176, 39),
                new Grupo(16.8, 180, 100), new Grupo(16.8, 183, 89),
                new Grupo(34.3, 90, 82), new Grupo(34.3, 90, 79));
        Poblacion p = new Poblacion("P", g);
        ResultadoPoblacion sep = analizador.analizar(p, op.conReplicas(ModoReplicas.SEPARADAS));
        ResultadoPoblacion sum = analizador.analizar(p, op.conReplicas(ModoReplicas.SUMADAS));
        assertEquals(sep.ajuste().a(), sum.ajuste().a(), 1e-8);
        assertEquals(sep.ajuste().b(), sum.ajuste().b(), 1e-8);
        assertEquals(sep.dosisLetal(NivelLetal.CL50).valor(), sum.dosisLetal(NivelLetal.CL50).valor(), 1e-8);
        assertEquals(sep.bondad().gl(), sum.bondad().gl() + 4);
        assertNotEquals(sep.bondad().chi2(), sum.bondad().chi2(), 1e-6);
    }

    @Test
    void dosisFueraDeEscalaSeAdvierte() {
        // 344 en lugar de 34,4 (error de tipeo).
        List<Grupo> g = List.of(new Grupo(0, 60, 4), new Grupo(4, 100, 5), new Grupo(5.8, 100, 10),
                new Grupo(8.2, 100, 25), new Grupo(11, 100, 40), new Grupo(16.8, 100, 60),
                new Grupo(344, 100, 99));
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", g), op);
        assertTrue(r.advertencias().stream().anyMatch(a -> a.codigo() == CodigoAdvertencia.FUERA_DE_ESCALA
                && a.parametros().getFirst().equals(344.0)), r.advertencias().toString());
    }

    @Test
    void controlAltoSeAdvierte() {
        List<Grupo> g = new ArrayList<>(lit023());
        g.set(0, new Grupo(0, 60, 15)); // 25 %
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", g), op);
        assertTrue(r.tieneAdvertencia(CodigoAdvertencia.CONTROL_MUY_ALTO));
    }

    @Test
    void logitAjustaYAdvierteQueNoEstaValidado() {
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", lit023()), op.conModelo(Modelo.LOGIT));
        assertTrue(r.tieneAdvertencia(CodigoAdvertencia.LOGIT_NO_VALIDADO));
        double cl50 = r.dosisLetal(NivelLetal.CL50).valor();
        assertTrue(cl50 > 10 && cl50 < 20, "CL50 logit razonable: " + cl50);
    }

    @Test
    void sinLog10() {
        ResultadoPoblacion r = analizador.analizar(new Poblacion("P", lit023()), op.conLog10(false));
        assertTrue(r.dosisLetal(NivelLetal.CL50).valor() > 0);
    }
}
