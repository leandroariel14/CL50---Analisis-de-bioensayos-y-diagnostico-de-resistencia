package ar.gob.inta.cl50.motor.distribuciones;

import org.apache.commons.statistics.distribution.ChiSquaredDistribution;
import org.apache.commons.statistics.distribution.NormalDistribution;
import org.apache.commons.statistics.distribution.TDistribution;

/**
 * Funciones de distribución que necesita el motor: normal estándar, t de Student y
 * chi-cuadrado, con sus inversas.
 *
 * <p>Se delega en Apache Commons Statistics (biblioteca probada, precisión ~1e-15) en lugar de
 * programarlas a mano (ESPECIFICACION §11.1). Este es el ÚNICO lugar del motor que usa esa
 * biblioteca: si algún día se cambia, se cambia solo aquí. Las pruebas de
 * {@code DistribucionesTest} comparan contra valores de tabla.
 */
public final class Distribuciones {

    private static final NormalDistribution NORMAL = NormalDistribution.of(0, 1);

    private Distribuciones() {
    }

    /** Φ(x): probabilidad acumulada de la normal estándar. */
    public static double normalAcumulada(double x) {
        return NORMAL.cumulativeProbability(x);
    }

    /**
     * 1 − Φ(x), calculada directamente para no perder precisión en la cola superior
     * (importante en filas con 100 % de mortalidad, ESPECIFICACION §6.4).
     */
    public static double normalCola(double x) {
        return NORMAL.survivalProbability(x);
    }

    /** φ(x): densidad de la normal estándar. */
    public static double normalDensidad(double x) {
        return NORMAL.density(x);
    }

    /** Φ⁻¹(p): cuantil de la normal estándar. */
    public static double normalInversa(double p) {
        return NORMAL.inverseCumulativeProbability(p);
    }

    /** Cuantil p de la t de Student con {@code gl} grados de libertad. */
    public static double tInversa(double p, double gl) {
        return TDistribution.of(gl).inverseCumulativeProbability(p);
    }

    /** P(χ²_gl &gt; x): probabilidad de cola superior de la chi-cuadrado (valor p). */
    public static double chiCuadradoCola(double x, double gl) {
        return ChiSquaredDistribution.of(gl).survivalProbability(x);
    }
}
