package ar.gob.inta.cl50.motor;

import ar.gob.inta.cl50.datos.CriterioDiagnostico;
import ar.gob.inta.cl50.datos.DatosGenerales;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.Modelo;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.ReferenciaResistencia;
import ar.gob.inta.cl50.datos.ValoresPublicados;
import ar.gob.inta.cl50.motor.ajuste.FilaAnalisis;
import ar.gob.inta.cl50.motor.ajuste.ModeloVerosimilitud;
import ar.gob.inta.cl50.motor.ajuste.TratamientoC;
import ar.gob.inta.cl50.motor.comparacion.ComparadorPoblaciones;
import ar.gob.inta.cl50.motor.modelo.Enlace;
import ar.gob.inta.cl50.motor.resistencia.DiagnosticoResistencia;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de regresión de los hallazgos de la revisión del motor (diciembre 2026) y
 * propiedades generales que deben cumplirse con cualquier dato.
 */
class RevisionMotorTest {

    private final AnalizadorPoblacion analizador = new AnalizadorPoblacion();
    private final OpcionesAnalisis op = OpcionesAnalisis.porDefecto();

    private static Poblacion pob(String nombre, double[][] g) {
        List<Grupo> lista = new ArrayList<>();
        for (double[] f : g) {
            lista.add(new Grupo(f[0], (int) f[1], (int) f[2]));
        }
        return new Poblacion(nombre, lista);
    }

    private static final double[][] LIT023 = {{0, 60, 4}, {4, 361, 16}, {5.8, 382, 37}, {8.2, 352, 89},
            {11, 397, 142}, {16.8, 363, 189}, {34.3, 180, 161}, {51.4, 191, 191}};

    // ------------------------------------------------------------------ derivadas

    /** Gradiente e información observada contra diferencias finitas, con C estimada. */
    @ParameterizedTest
    @EnumSource(Modelo.class)
    void derivadasCoincidenConDiferenciasFinitas(Modelo modelo) {
        Enlace enlace = Enlace.de(modelo);
        List<FilaAnalisis> filas = List.of(new FilaAnalisis(4, Math.log10(4), 100, 10, false),
                new FilaAnalisis(8, Math.log10(8), 100, 40, false),
                new FilaAnalisis(16, Math.log10(16), 100, 85, false),
                new FilaAnalisis(0, 0, 60, 5, true));
        ModeloVerosimilitud m = new ModeloVerosimilitud(enlace,
                List.of(new ModeloVerosimilitud.Bloque(filas, 0, 1, 2, 0.0)), 3);
        double[] t = {-3.1, 3.4, 0.07};
        var ev = m.evaluar(t);
        double h = 1e-6;
        for (int j = 0; j < 3; j++) {
            double[] mas = t.clone();
            double[] menos = t.clone();
            mas[j] += h;
            menos[j] -= h;
            var em = m.evaluar(mas);
            var en = m.evaluar(menos);
            double gNum = (em.logVerosimilitud() - en.logVerosimilitud()) / (2 * h);
            assertEquals(gNum, ev.gradiente()[j], 1e-5 * Math.max(1, Math.abs(gNum)), "gradiente " + j);
            for (int k = 0; k < 3; k++) {
                double hNum = -(em.gradiente()[k] - en.gradiente()[k]) / (2 * h);
                assertEquals(hNum, ev.infoObservada()[j][k], 1e-4 * Math.max(1, Math.abs(hNum)),
                        "información observada " + j + "," + k);
            }
        }
    }

    // ------------------------------------------------------------------ hallazgos 1 y 2

    /** Una dosis muy alejada con 100 %: P ajustada = 1 exacto. El χ² debe ser finito. */
    @Test
    void dosisLejanaCon100PorCientoDaChi2Finito() {
        ResultadoPoblacion r = analizador.analizar(pob("P", new double[][]{{1, 50, 15}, {1.05, 50, 35},
                {1000, 50, 50}}), op);
        assertTrue(Double.isFinite(r.bondad().chi2()), "χ² = " + r.bondad().chi2());
    }

    // ------------------------------------------------------------------ hallazgo 3

    /** Con control con muertos, si el ajuste no converge es un error, NUNCA "C = 0". */
    @Test
    void controlConMuertosYSeparacionNoSeConvierteEnCCero() {
        Poblacion p = pob("P", new double[][]{{0, 69, 11}, {25.7, 30, 4}, {68.3, 68, 48}, {181.6, 13, 13},
                {482, 31, 31}, {1282, 17, 17}});
        try {
            ResultadoPoblacion r = analizador.analizar(p, op);
            assertNotEquals(TratamientoC.CERO, r.ajuste().tratamientoC(),
                    "un control con 11/69 muertos no puede terminar con C = 0");
        } catch (ErrorAnalisis e) {
            assertTrue(e.codigo() == CodigoError.SEPARACION || e.codigo() == CodigoError.NO_CONVERGE,
                    e.codigo().toString());
        }
    }

    // ------------------------------------------------------------------ hallazgo 4 e invariancia

    /** Sin log10, cambiar la unidad (×10⁻⁴) reescala la CL50 y no produce "separación". */
    @Test
    void sinLog10LaUnidadNoImporta() {
        OpcionesAnalisis sinLog = op.conLog10(false);
        double[][] base = {{1, 50, 5}, {2, 50, 15}, {3, 50, 25}, {4, 50, 35}, {5, 50, 45}};
        double[][] chica = new double[base.length][];
        for (int i = 0; i < base.length; i++) {
            chica[i] = new double[]{base[i][0] * 1e-4, base[i][1], base[i][2]};
        }
        double cl = analizador.analizar(pob("A", base), sinLog).dosisLetal(NivelLetal.CL50).valor();
        double clChica = analizador.analizar(pob("B", chica), sinLog).dosisLetal(NivelLetal.CL50).valor();
        assertEquals(cl * 1e-4, clChica, 1e-9 * cl);
    }

    /** Con log10, multiplicar las dosis por 1000 deja igual la pendiente y multiplica la CL. */
    @Test
    void conLog10CambiarLaUnidadReescalaLaCL() {
        double[][] mil = new double[LIT023.length][];
        for (int i = 0; i < LIT023.length; i++) {
            mil[i] = new double[]{LIT023[i][0] * 1000, LIT023[i][1], LIT023[i][2]};
        }
        ResultadoPoblacion a = analizador.analizar(pob("A", LIT023), op);
        ResultadoPoblacion b = analizador.analizar(pob("B", mil), op);
        assertEquals(a.ajuste().b(), b.ajuste().b(), 1e-7);
        assertEquals(a.dosisLetal(NivelLetal.CL50).valor() * 1000, b.dosisLetal(NivelLetal.CL50).valor(), 1e-4);
        assertEquals(a.bondad().chi2(), b.bondad().chi2(), 1e-7);
    }

    // ------------------------------------------------------------------ comparación

    @Test
    void poblacionesIdenticasDanLRCero() {
        ResultadoPoblacion a = analizador.analizar(pob("A", LIT023), op);
        ResultadoPoblacion b = analizador.analizar(pob("B", LIT023), op);
        var c = ComparadorPoblaciones.comparar(List.of(a, b));
        assertEquals(0.0, c.igualdad().chi2(), 1e-6);
        assertEquals(0.0, c.paralelismo().chi2(), 1e-6);
        assertEquals(1.0, c.razones().getFirst().razon(), 1e-9);
    }

    @Test
    void paralelismoNoSuperaIgualdad() {
        ResultadoPoblacion a = analizador.analizar(pob("A", LIT023), op);
        ResultadoPoblacion b = analizador.analizar(pob("B", new double[][]{{0, 60, 2}, {2, 100, 8},
                {4, 100, 30}, {8, 100, 70}, {16, 100, 95}}), op);
        var c = ComparadorPoblaciones.comparar(List.of(a, b));
        assertTrue(c.paralelismo().chi2() <= c.igualdad().chi2() + 1e-9);
    }

    // ------------------------------------------------------------------ hallazgos 5 y 6

    @Test
    void valoresPublicadosIncoherentesSonError() {
        ResultadoPoblacion r = analizador.analizar(pob("A", LIT023), op);
        for (ValoresPublicados v : List.of(
                new ValoresPublicados(6.7, 7.6, 5.9, null, null, null, ""),   // invertidos
                new ValoresPublicados(6.7, 0.0, 7.6, null, null, null, ""),     // inferior 0
                new ValoresPublicados(0, 0.0, 0.0, null, null, null, ""),         // CL 0
                new ValoresPublicados(6.7, 5.9, 7.6, 30.0, null, 40.0, ""))) { // CL99 incompleta
            ErrorAnalisis e = assertThrows(ErrorAnalisis.class,
                    () -> DiagnosticoResistencia.evaluar(r, v, CriterioDiagnostico.NO_SUPERPOSICION));
            assertEquals(CodigoError.REFERENCIA_INVALIDA, e.codigo());
        }
    }

    @Test
    void referenciaConOtraUnidadNoSeUsa() {
        DatosGenerales dg = new DatosGenerales("t", "Ivermectina", "ppm", DatosGenerales.TipoMagnitud.CONCENTRACION,
                null, null, null, null, null);
        ReferenciaResistencia ref = new ReferenciaResistencia("R", "Ivermectina", "µg/ml",
                ReferenciaResistencia.Tipo.VALORES_PUBLICADOS, null,
                new ValoresPublicados(6.7, 5.9, 7.6, null, null, null, ""));
        Ensayo e = new Ensayo(1, dg, op, List.of(pob("A", LIT023)), ref, null, null);
        var r = new AnalizadorEnsayo().analizar(e);
        assertNotNull(r.errorReferencia());
        assertEquals(CodigoError.REFERENCIA_INCOMPATIBLE, r.errorReferencia().codigo());
        assertTrue(r.diagnosticos().isEmpty());
    }

    // ------------------------------------------------------------------ ensayo completo

    @Test
    void unaPoblacionConErrorNoBloqueaLasDemas() {
        Poblacion mala = pob("Mala", new double[][]{{1, 50, 0}, {2, 50, 0}, {4, 50, 0}});
        Ensayo e = new Ensayo(1, null, op, List.of(pob("A", LIT023), mala, pob("B", LIT023)), null, null, null);
        var r = new AnalizadorEnsayo().analizar(e);
        assertTrue(r.poblaciones().get(0).ok());
        assertEquals(CodigoError.SIN_RESPUESTA, r.poblaciones().get(1).error().codigo());
        assertTrue(r.poblaciones().get(2).ok());
        assertNotNull(r.comparacion(), "la comparación se hace con las poblaciones válidas");
        assertEquals(op.niveles().size(), r.razones().size(), "B respecto de A, en cada nivel");
        assertNull(r.errorComparacion());
    }

    // ------------------------------------------------------------------ prueba aleatoria

    /**
     * Con datos aleatorios (semilla fija), el motor solo puede devolver un {@link ErrorAnalisis}
     * o resultados con CL50, χ² y límites finitos o marcados como no calculables. Nunca otra
     * excepción ni NaN silenciosos.
     */
    @Test
    void datosAleatoriosNuncaDanExcepcionesNiNaN() {
        Random azar = new Random(20261211L);
        int ajustados = 0;
        for (int caso = 0; caso < 3000; caso++) {
            int k = 3 + azar.nextInt(6);
            List<Grupo> g = new ArrayList<>();
            if (azar.nextBoolean()) {
                int n = 20 + azar.nextInt(80);
                g.add(new Grupo(0, n, azar.nextInt(Math.max(1, n / 5))));
            }
            double d = 0.5 + azar.nextDouble() * 5;
            double cl50 = d * Math.pow(2, 1 + azar.nextInt(k));
            double b = 0.5 + azar.nextDouble() * 6;
            for (int i = 0; i < k; i++) {
                int n = 10 + azar.nextInt(200);
                double prob = 0.5 * (1 + erf(b * (Math.log10(d) - Math.log10(cl50)) / Math.sqrt(2)));
                int r = 0;
                for (int j = 0; j < n; j++) {
                    r += azar.nextDouble() < prob ? 1 : 0;
                }
                g.add(new Grupo(d, n, r));
                d *= 1.2 + azar.nextDouble() * 1.5;
            }
            OpcionesAnalisis o = azar.nextInt(4) == 0 ? op.conModelo(Modelo.LOGIT) : op;
            try {
                ResultadoPoblacion res = analizador.analizar(new Poblacion("P" + caso, g), o);
                ajustados++;
                assertTrue(Double.isFinite(res.ajuste().b()) && res.ajuste().b() > 0, "caso " + caso);
                assertTrue(Double.isFinite(res.dosisLetal(NivelLetal.CL50).valor()), "caso " + caso);
                assertTrue(!res.bondad().tieneGradosDeLibertad() || Double.isFinite(res.bondad().chi2()),
                        "caso " + caso + " χ² = " + res.bondad().chi2());
            } catch (ErrorAnalisis e) {
                // esperado en algunos casos
            }
        }
        assertTrue(ajustados > 2000, "muy pocos ajustes: " + ajustados);
    }

    /** Función de error (aproximación de Abramowitz-Stegun 7.1.26, suficiente para simular). */
    private static double erf(double x) {
        double t = 1 / (1 + 0.3275911 * Math.abs(x));
        double y = 1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t
                + 0.254829592) * t * Math.exp(-x * x);
        return x >= 0 ? y : -y;
    }
}
