package ar.gob.inta.cl50.motor.bondad;

import ar.gob.inta.cl50.motor.ajuste.FilaAnalisis;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.distribuciones.Distribuciones;
import ar.gob.inta.cl50.motor.modelo.Enlace;

import java.util.ArrayList;
import java.util.List;

/**
 * Prueba de bondad de ajuste χ² de Pearson, heterogeneidad y residuos (ESPECIFICACION §6.5).
 *
 * <pre>
 *   esperado = n·P        residuo = r − n·P
 *   residuo estandarizado = (r − n·P) / √(n·P·(1 − P))
 *   χ² = Σ residuo estandarizado²     gl = filas incluidas − parámetros
 *   H = χ²/gl                         p = P(χ²_gl &gt; χ²)
 * </pre>
 * Las filas son las que entraron en el ajuste: las dosis y, solo si C se estimó, el control
 * (que el software de referencia muestra como "NATURAL" al final de la tabla).
 *
 * @param filas  una fila por grupo, en el orden de la tabla del software de referencia
 * @param chi2   χ²
 * @param gl     grados de libertad (puede ser ≤ 0)
 * @param h      heterogeneidad χ²/gl (NaN si gl ≤ 0)
 * @param p      valor p del χ² (NaN si gl ≤ 0)
 */
public record BondadAjuste(List<Fila> filas, double chi2, int gl, double h, double p) {

    /**
     * Una fila de la tabla de bondad de ajuste.
     *
     * @param dosis                  concentración (0 en el control)
     * @param n                      expuestos
     * @param r                      muertos
     * @param esperado               n·P
     * @param residuo                r − n·P
     * @param probabilidad           P esperada por el modelo
     * @param residuoEstandarizado   (r − n·P)/√(n·P·(1 − P))
     * @param control                si es la fila del control ("NATURAL")
     */
    public record Fila(double dosis, int n, int r, double esperado, double residuo, double probabilidad,
                       double residuoEstandarizado, boolean control) {
    }

    public BondadAjuste {
        filas = List.copyOf(filas);
    }

    /** @return {@code true} si hay grados de libertad para evaluar el ajuste. */
    public boolean tieneGradosDeLibertad() {
        return gl > 0;
    }

    /** Calcula la bondad de ajuste de un resultado. */
    public static BondadAjuste calcular(ResultadoAjuste ajuste, Enlace enlace) {
        List<Fila> filas = new ArrayList<>();
        double chi2 = 0.0;
        for (FilaAnalisis f : ajuste.filasIncluidas()) {
            double prob;
            double q;
            if (f.control()) {
                prob = ajuste.c();
                q = 1.0 - ajuste.c();
            } else {
                double u = ajuste.a() + ajuste.b() * f.x();
                prob = ajuste.c() + (1.0 - ajuste.c()) * enlace.acumulada(u);
                q = (1.0 - ajuste.c()) * enlace.complemento(u);
            }
            double esperado = f.n() * prob;
            double residuo = f.r() - esperado;
            double varianza = f.n() * prob * q;
            // Si la P ajustada es exactamente 0 o 1 (dosis muy alejada), la varianza es 0 y el
            // residuo también: la fila no aporta al χ² (evita 0/0 = NaN; revisión, hallazgo 2).
            double est = varianza > 0 ? residuo / Math.sqrt(varianza) : 0.0;
            chi2 += est * est;
            filas.add(new Fila(f.dosis(), f.n(), f.r(), esperado, residuo, prob, est, f.control()));
        }
        // El software de referencia lista el control (NATURAL) al final: las filas de dosis ya vienen ordenadas.
        filas.sort((x, y) -> Boolean.compare(x.control(), y.control()));
        int gl = ajuste.filasIncluidas().size() - ajuste.numParametros();
        double h = gl > 0 ? chi2 / gl : Double.NaN;
        double p = gl > 0 ? Distribuciones.chiCuadradoCola(chi2, gl) : Double.NaN;
        return new BondadAjuste(filas, chi2, gl, h, p);
    }
}
