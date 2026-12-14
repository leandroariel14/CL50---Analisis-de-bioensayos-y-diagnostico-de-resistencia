package ar.gob.inta.cl50.motor.dosisletal;

import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.distribuciones.Distribuciones;
import ar.gob.inta.cl50.motor.modelo.Enlace;

import java.util.ArrayList;
import java.util.List;

/**
 * CL/DL y límites fiduciales por el método de Fieller (Finney 1971; ESPECIFICACION §6.7).
 *
 * <pre>
 *   m = (z_p − a) / b                    CL = 10^m si se usa log10
 *   t = cuantil (1+nivel)/2 de t_gl si se corrige por heterogeneidad, de la normal si no
 *   g = t² · v_bb / b²
 *   si g ≥ 1: no hay límites
 *   centro = m + g · v_ab / v_bb
 *   radio  = (t / |b|) · √( v_aa + 2m·v_ab + m²·v_bb − g·(v_aa − v_ab²/v_bb) )
 *   límites = (centro ± radio) / (1 − g)
 * </pre>
 * Con corrección por heterogeneidad, v_aa, v_ab y v_bb se multiplican por H (§6.6).
 */
public final class CalculadorDosisLetal {

    private final ResultadoAjuste ajuste;
    private final Enlace enlace;
    private final boolean log10;
    private final double factorH;
    private final int glT;

    /**
     * @param ajuste   resultado del ajuste (V sin H)
     * @param enlace   modelo
     * @param log10    si x = log10(dosis)
     * @param corregir si se aplica la corrección por heterogeneidad
     * @param h        heterogeneidad χ²/gl (se usa solo si {@code corregir})
     * @param gl       grados de libertad del χ² (se usa solo si {@code corregir})
     */
    public CalculadorDosisLetal(ResultadoAjuste ajuste, Enlace enlace, boolean log10, boolean corregir,
                                double h, int gl) {
        this.ajuste = ajuste;
        this.enlace = enlace;
        this.log10 = log10;
        this.factorH = corregir ? h : 1.0;
        this.glT = corregir ? gl : 0;
    }

    /** Valor crítico para un nivel de confianza: t_gl con corrección, z sin ella. */
    public double valorCritico(double nivelConfianza) {
        double q = 0.5 + nivelConfianza / 2.0;
        return glT > 0 ? Distribuciones.tInversa(q, glT) : Distribuciones.normalInversa(q);
    }

    /** Índice g de Finney a un nivel de confianza (no depende del porcentaje de la CL). */
    public double g(double nivelConfianza) {
        double t = valorCritico(nivelConfianza);
        double b = ajuste.b();
        return t * t * ajuste.vbb() * factorH / (b * b);
    }

    /** Calcula una CL con sus límites a cada nivel de confianza pedido. */
    public DosisLetal calcular(NivelLetal nivel, List<Double> nivelesConfianza) {
        double a = ajuste.a();
        double b = ajuste.b();
        double vaa = ajuste.vaa() * factorH;
        double vab = ajuste.vab() * factorH;
        double vbb = ajuste.vbb() * factorH;
        double m = (enlace.z(nivel) - a) / b;

        List<Limites> lims = new ArrayList<>();
        for (double nc : nivelesConfianza) {
            double t = valorCritico(nc);
            double g = t * t * vbb / (b * b);
            double inf = Double.NaN;
            double sup = Double.NaN;
            if (g < 1.0) {
                double centro = m + g * vab / vbb;
                double radicando = vaa + 2 * m * vab + m * m * vbb - g * (vaa - vab * vab / vbb);
                double radio = (t / Math.abs(b)) * Math.sqrt(Math.max(radicando, 0.0));
                inf = volver((centro - radio) / (1.0 - g));
                sup = volver((centro + radio) / (1.0 - g));
            }
            lims.add(new Limites(nc, g, inf, sup));
        }
        return new DosisLetal(nivel, m, volver(m), lims);
    }

    /** Varianza de m por el método delta, (v_aa + 2m·v_ab + m²·v_bb)/b², SIN H. Usada en §6.9 y §9. */
    public static double varianzaDelta(ResultadoAjuste ajuste, double m) {
        double b = ajuste.b();
        return (ajuste.vaa() + 2 * m * ajuste.vab() + m * m * ajuste.vbb()) / (b * b);
    }

    private double volver(double x) {
        return log10 ? Math.pow(10.0, x) : x;
    }
}
