package ar.gob.inta.cl50.motor;

import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.ReferenciaResistencia;
import ar.gob.inta.cl50.datos.ResumenResultados;
import ar.gob.inta.cl50.motor.comparacion.ComparadorPoblaciones;
import ar.gob.inta.cl50.motor.comparacion.RazonDosisLetal;
import ar.gob.inta.cl50.motor.resistencia.DiagnosticoResistencia;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Analiza un {@link Ensayo} completo: cada población, la comparación entre poblaciones (si hay
 * 2 o más) y el diagnóstico de resistencia (si hay referencia).
 *
 * <p>Un error en una población no impide mostrar las demás: cada resultado es "resultado o
 * error".
 */
public final class AnalizadorEnsayo {

    /** Resultado o error de una población. */
    public record ResultadoOError(String nombre, ResultadoPoblacion resultado, ErrorAnalisis error) {
        public boolean ok() {
            return resultado != null;
        }
    }

    /**
     * Todo el ensayo analizado.
     *
     * @param ensayo       el ensayo de entrada
     * @param poblaciones  resultado o error de cada población, en orden
     * @param comparacion  pruebas de igualdad y paralelismo ({@code null} si hay menos de 2
     *                     válidas o si fallaron)
     * @param errorComparacion error de las pruebas, si lo hubo
     * @param razones      razones de CL respecto de la primera población (se calculan aunque las
     *                     pruebas fallen; vacío sin log10)
     * @param referencia   resultado de la referencia de datos crudos (si corresponde)
     * @param diagnosticos diagnóstico de resistencia por población (vacío sin referencia)
     * @param errorReferencia error de la referencia (análisis, valores incoherentes, unidad o
     *                     producto distinto), si lo hubo
     * @param diagnosticoSinLog10 hay referencia pero el diagnóstico no se hizo porque requiere log10
     */
    public record Resultado(Ensayo ensayo, List<ResultadoOError> poblaciones,
                            ComparadorPoblaciones.Resultado comparacion, ErrorAnalisis errorComparacion,
                            List<RazonDosisLetal> razones, ResultadoOError referencia,
                            Map<String, DiagnosticoResistencia.Resultado> diagnosticos,
                            ErrorAnalisis errorReferencia, boolean diagnosticoSinLog10) {

        /** Resumen para guardar en el archivo (§5.3). */
        public ResumenResultados resumen(String versionMotor) {
            List<ResumenResultados.Poblacion> lista = new ArrayList<>();
            for (ResultadoOError r : poblaciones) {
                lista.add(r.ok()
                        ? new ResumenResultados.Poblacion(r.nombre(), r.resultado().dosisLetal(NivelLetal.CL50).valor(),
                        r.resultado().bondad().chi2())
                        : new ResumenResultados.Poblacion(r.nombre(), Double.NaN, Double.NaN));
            }
            return new ResumenResultados(versionMotor, lista);
        }
    }

    private final AnalizadorPoblacion analizador;

    public AnalizadorEnsayo() {
        this(new AnalizadorPoblacion());
    }

    public AnalizadorEnsayo(AnalizadorPoblacion analizador) {
        this.analizador = analizador;
    }

    public Resultado analizar(Ensayo ensayo) {
        List<ResultadoOError> lista = new ArrayList<>();
        List<ResultadoPoblacion> validas = new ArrayList<>();
        for (Poblacion p : ensayo.poblaciones()) {
            ResultadoOError r = analizarUna(p, ensayo);
            lista.add(r);
            if (r.ok()) {
                validas.add(r.resultado());
            }
        }

        ComparadorPoblaciones.Resultado comp = null;
        ErrorAnalisis errComp = null;
        List<RazonDosisLetal> razones = List.of();
        if (validas.size() >= 2) {
            razones = ComparadorPoblaciones.razones(validas);
            try {
                comp = ComparadorPoblaciones.comparar(validas);
            } catch (ErrorAnalisis e) {
                errComp = e;
            }
        }

        ResultadoOError ref = null;
        ErrorAnalisis errRef = null;
        Map<String, DiagnosticoResistencia.Resultado> diag = new LinkedHashMap<>();
        ReferenciaResistencia referencia = ensayo.referencia();
        boolean sinLog10 = referencia != null && !ensayo.opciones().log10();
        if (referencia != null && !sinLog10) {
            errRef = verificarCompatible(referencia, ensayo);
        }
        if (referencia != null && !sinLog10 && errRef == null) {
            if (referencia.tipo() == ReferenciaResistencia.Tipo.DATOS_CRUDOS) {
                ref = analizarUna(referencia.datos(), ensayo);
                if (ref.ok()) {
                    for (ResultadoPoblacion p : validas) {
                        diag.put(p.nombre(), DiagnosticoResistencia.evaluar(p, ref.resultado(), ensayo.criterio()));
                    }
                } else {
                    errRef = ref.error();
                }
            } else {
                try {
                    for (ResultadoPoblacion p : validas) {
                        diag.put(p.nombre(), DiagnosticoResistencia.evaluar(p, referencia.publicados(),
                                ensayo.criterio()));
                    }
                } catch (ErrorAnalisis e) {
                    diag.clear();
                    errRef = e;
                }
            }
        }
        return new Resultado(ensayo, lista, comp, errComp, razones, ref, diag, errRef, sinLog10);
    }

    /**
     * La referencia debe tener la misma unidad y el mismo producto que el ensayo (§9.2). Se
     * compara sin distinguir mayúsculas; si alguno de los dos no está cargado, no se compara.
     */
    private static ErrorAnalisis verificarCompatible(ReferenciaResistencia ref, Ensayo ensayo) {
        if (ensayo.datosGenerales() == null) {
            return null;
        }
        if (distintos(ref.unidad(), ensayo.datosGenerales().unidad())) {
            return new ErrorAnalisis(CodigoError.REFERENCIA_INCOMPATIBLE, null, "unidad", ref.unidad(),
                    ensayo.datosGenerales().unidad());
        }
        if (distintos(ref.producto(), ensayo.datosGenerales().producto())) {
            return new ErrorAnalisis(CodigoError.REFERENCIA_INCOMPATIBLE, null, "producto", ref.producto(),
                    ensayo.datosGenerales().producto());
        }
        return null;
    }

    private static boolean distintos(String a, String b) {
        return a != null && b != null && !a.isBlank() && !b.isBlank() && !a.strip().equalsIgnoreCase(b.strip());
    }

    private ResultadoOError analizarUna(Poblacion p, Ensayo ensayo) {
        try {
            return new ResultadoOError(p.nombre(), analizador.analizar(p, ensayo.opciones()), null);
        } catch (ErrorAnalisis e) {
            return new ResultadoOError(p.nombre(), null, e);
        }
    }
}
