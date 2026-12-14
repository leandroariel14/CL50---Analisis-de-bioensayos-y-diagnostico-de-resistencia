package ar.gob.inta.cl50.motor.ajuste;

import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.ModoReplicas;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.motor.CodigoError;
import ar.gob.inta.cl50.motor.ErrorAnalisis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Valida la tabla de una población y la convierte en {@link DatosPreparados}
 * (ESPECIFICACION §6.1 y §8.1).
 *
 * <p>Pasos:
 * <ol>
 *   <li>Validar cada fila (números finitos, dosis ≥ 0, n &gt; 0, 0 ≤ r ≤ n).</li>
 *   <li>Sumar todas las filas de control (dosis 0).</li>
 *   <li>Si las réplicas van sumadas, sumar n y r de igual concentración.</li>
 *   <li>Calcular x = log10(dosis) (o x = dosis) y ordenar por dosis.</li>
 *   <li>Comprobar que haya al menos 2 concentraciones distintas y que el control no tenga
 *       100 % de mortalidad.</li>
 * </ol>
 *
 * <p>Las filas de control siempre se suman (también en modo réplicas separadas): El software de referencia solo
 * admite un control por preparación. [A VERIFICAR qué hace el software de referencia con varias líneas de control.]
 */
public final class PreparadorDatos {

    private PreparadorDatos() {
    }

    /**
     * @throws ErrorAnalisis si los datos no permiten calcular
     */
    public static DatosPreparados preparar(Poblacion poblacion, OpcionesAnalisis opciones) {
        String nombre = poblacion.nombre();
        int nControl = 0;
        int rControl = 0;
        boolean hayControl = false;
        List<Grupo> dosis = new ArrayList<>();

        int numeroFila = 0;
        for (Grupo g : poblacion.grupos()) {
            numeroFila++;
            if (!Double.isFinite(g.dosis())) {
                throw new ErrorAnalisis(CodigoError.VALOR_NO_NUMERICO, nombre, numeroFila);
            }
            if (g.dosis() < 0) {
                throw new ErrorAnalisis(CodigoError.DOSIS_NEGATIVA, nombre, numeroFila);
            }
            if (g.n() <= 0) {
                throw new ErrorAnalisis(CodigoError.N_INVALIDO, nombre, numeroFila);
            }
            if (g.r() < 0 || g.r() > g.n()) {
                throw new ErrorAnalisis(CodigoError.R_INVALIDO, nombre, numeroFila);
            }
            if (g.esControl()) {
                hayControl = true;
                nControl += g.n();
                rControl += g.r();
            } else {
                dosis.add(g);
            }
        }

        if (opciones.replicas() == ModoReplicas.SUMADAS) {
            dosis = sumarReplicas(dosis);
        }

        List<FilaAnalisis> filas = new ArrayList<>();
        for (Grupo g : dosis) {
            double x = opciones.log10() ? Math.log10(g.dosis()) : g.dosis();
            filas.add(new FilaAnalisis(g.dosis(), x, g.n(), g.r(), false));
        }
        // Orden estable: las réplicas de una misma dosis conservan el orden de carga.
        filas.sort(Comparator.comparingDouble(FilaAnalisis::dosis));

        FilaAnalisis control = hayControl ? new FilaAnalisis(0.0, Double.NaN, nControl, rControl, true) : null;
        DatosPreparados datos = new DatosPreparados(nombre, filas, control, opciones.log10());

        if (datos.concentracionesDistintas() < 2) {
            throw new ErrorAnalisis(CodigoError.POCAS_DOSIS, nombre);
        }
        if (control != null && control.r() == control.n()) {
            throw new ErrorAnalisis(CodigoError.CONTROL_TOTAL, nombre);
        }
        return datos;
    }

    private static List<Grupo> sumarReplicas(List<Grupo> grupos) {
        // Igualdad por valor numérico (ESPECIFICACION §4.3), conservando el orden de aparición.
        Map<Double, int[]> suma = new LinkedHashMap<>();
        for (Grupo g : grupos) {
            int[] nr = suma.computeIfAbsent(g.dosis(), k -> new int[2]);
            nr[0] += g.n();
            nr[1] += g.r();
        }
        List<Grupo> resultado = new ArrayList<>();
        suma.forEach((d, nr) -> resultado.add(new Grupo(d, nr[0], nr[1])));
        return resultado;
    }
}
