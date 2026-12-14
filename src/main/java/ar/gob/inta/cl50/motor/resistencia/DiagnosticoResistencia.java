package ar.gob.inta.cl50.motor.resistencia;

import ar.gob.inta.cl50.datos.CriterioDiagnostico;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.ValoresPublicados;
import ar.gob.inta.cl50.motor.CodigoError;
import ar.gob.inta.cl50.motor.ErrorAnalisis;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.comparacion.ComparadorPoblaciones;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.Limites;
import ar.gob.inta.cl50.motor.resistencia.RazonResistencia.Intervalo;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Diagnóstico de resistencia de una población frente a una cepa de referencia susceptible,
 * con el criterio de Castro-Janer et al. (2011) (ESPECIFICACION §9).
 *
 * <pre>
 *   RR = CL población / CL referencia            (con las CL estimadas, NUNCA con los límites)
 *   log10 RR = m_pob − m_ref
 *   IC RR = 10^(log10 RR ± 2,0 · √(Var(m_pob) + Var(m_ref)))
 *     sin H: Var sin H
 *     corregido:       cada Var × H si H &gt; 1
 *     valores publicados: Var(m_ref) ≈ (semiancho mayor del IC en log10 / 1,96)²
 * </pre>
 * Clasificación (con la RR50 sin redondear): no distinta → susceptible; distinta y RR50 &lt; 2 →
 * resistencia incipiente; distinta y RR50 ≥ 2 → resistente; distinta y RR50 &lt; 1 → más
 * susceptible que la referencia.
 *
 * <p>Requiere log10 (sin log10 no hay evidencia de cómo calcular la RR, §6.9).
 */
public final class DiagnosticoResistencia {

    /** Umbral de RR50 entre resistencia incipiente y resistente (Castro-Janer et al. 2011). */
    public static final double UMBRAL_RESISTENTE = 2.0;

    /** Cuantil normal usado para convertir un IC 95 % publicado en un error estándar. */
    private static final double Z_95 = 1.959963984540054;

    /**
     * Resultado del diagnóstico.
     *
     * @param razones             RR50 y, si se puede, RR99
     * @param criterio            criterio usado para clasificar
     * @param distinta            si la CL50 difiere según el criterio usado ({@code null} = no se sabe)
     * @param distintaPorCriterio decisión según cada criterio disponible
     * @param clasificacion       clasificación final
     * @param criteriosCoinciden  si todos los criterios disponibles dan la misma decisión
     * @param referenciaPublicada si la referencia se cargó con valores publicados (RR aproximada)
     */
    public record Resultado(List<RazonResistencia> razones, CriterioDiagnostico criterio, Boolean distinta,
                            Map<CriterioDiagnostico, Boolean> distintaPorCriterio, Clasificacion clasificacion,
                            boolean criteriosCoinciden, boolean referenciaPublicada) {
        public Resultado {
            razones = List.copyOf(razones);
            distintaPorCriterio = Map.copyOf(distintaPorCriterio);
        }

        /** La RR50. */
        public RazonResistencia rr50() {
            return razones.getFirst();
        }

        /**
         * Si se clasificó solo por el valor de la RR50, como en el cálculo manual del
         * laboratorio, porque de la referencia solo se conoce la CL50 (D-027).
         */
        public boolean soloPorRr() {
            return referenciaPublicada && rr50().icCorregido() == null;
        }
    }

    private DiagnosticoResistencia() {
    }

    /** Diagnóstico con una referencia de datos crudos ya analizada. */
    public static Resultado evaluar(ResultadoPoblacion poblacion, ResultadoPoblacion referencia,
                                    CriterioDiagnostico criterio) {
        exigirLog10(poblacion);
        exigirLog10(referencia);
        List<RazonResistencia> razones = new ArrayList<>();
        for (NivelLetal nivel : List.of(NivelLetal.CL50, NivelLetal.CL99)) {
            DosisLetal dp = poblacion.dosisLetal(nivel, List.of(0.95));
            DosisLetal dr = referencia.dosisLetal(nivel, List.of(0.95));
            double logRR = dp.m() - dr.m();
            double varPP = ComparadorPoblaciones.varianzaM(poblacion, dp.m(), false)
                    + ComparadorPoblaciones.varianzaM(referencia, dr.m(), false);
            double varH = ComparadorPoblaciones.varianzaM(poblacion, dp.m(), true)
                    + ComparadorPoblaciones.varianzaM(referencia, dr.m(), true);
            razones.add(new RazonResistencia(nivel, dp.valor(), dr.valor(), Math.pow(10, logRR),
                    intervalo(logRR, varPP), intervalo(logRR, varH), limites95(dp), limites95(dr)));
        }
        return clasificar(razones, criterio, false);
    }

    /** Diagnóstico con una referencia de valores publicados (RR aproximada, §9.2). */
    public static Resultado evaluar(ResultadoPoblacion poblacion, ValoresPublicados referencia,
                                    CriterioDiagnostico criterio) {
        exigirLog10(poblacion);
        validar(referencia);
        List<RazonResistencia> razones = new ArrayList<>();
        agregarPublicada(razones, poblacion, NivelLetal.CL50, referencia.cl50(), referencia.cl50Inf(),
                referencia.cl50Sup());
        if (referencia.cl99() != null) {
            agregarPublicada(razones, poblacion, NivelLetal.CL99, referencia.cl99(), referencia.cl99Inf(),
                    referencia.cl99Sup());
        }
        return clasificar(razones, criterio, true);
    }

    /**
     * Exige valores publicados coherentes: con un límite 0 o invertido el IC de la RR saldría
     * [0, ∞] o absurdo, y con CL = 0 la RR sería infinita (revisión, hallazgo 6).
     */
    private static void validar(ValoresPublicados v) {
        boolean ok = coherente(v.cl50(), v.cl50Inf(), v.cl50Sup());
        if (v.cl99() != null) {
            ok &= coherente(v.cl99(), v.cl99Inf(), v.cl99Sup());
        } else {
            ok &= v.cl99Inf() == null && v.cl99Sup() == null;
        }
        if (!ok) {
            throw new ErrorAnalisis(CodigoError.REFERENCIA_INVALIDA, null);
        }
    }

    /** CL positiva; los límites, si se dan, van los dos y la encierran (D-027: pueden faltar los dos). */
    private static boolean coherente(double cl, Double inf, Double sup) {
        if (!(cl > 0 && Double.isFinite(cl))) {
            return false;
        }
        if (inf == null && sup == null) {
            return true;
        }
        return inf != null && sup != null && Double.isFinite(sup) && inf > 0 && inf <= cl && cl <= sup;
    }

    private static void agregarPublicada(List<RazonResistencia> razones, ResultadoPoblacion poblacion,
                                         NivelLetal nivel, double cl, Double inf, Double sup) {
        DosisLetal dp = poblacion.dosisLetal(nivel, List.of(0.95));
        double mRef = Math.log10(cl);
        if (inf == null) {
            // Solo la CL de la referencia (D-027): la RR se calcula, pero sin IC ni comparación
            // de intervalos; la clasificación queda "no se puede determinar".
            razones.add(new RazonResistencia(nivel, dp.valor(), cl, Math.pow(10, dp.m() - mRef), null,
                    null, limites95(dp), null));
            return;
        }
        // Semiancho mayor en log10: conservador, porque los IC de Fieller son asimétricos.
        double semiancho = Math.max(Math.log10(sup) - mRef, mRef - Math.log10(inf));
        double varRef = Math.pow(semiancho / Z_95, 2);
        double logRR = dp.m() - mRef;
        double varH = ComparadorPoblaciones.varianzaM(poblacion, dp.m(), true) + varRef;
        razones.add(new RazonResistencia(nivel, dp.valor(), cl, Math.pow(10, logRR), null,
                intervalo(logRR, varH), limites95(dp), new Intervalo(inf, sup)));
    }

    private static Resultado clasificar(List<RazonResistencia> razones, CriterioDiagnostico criterio,
                                        boolean publicada) {
        RazonResistencia rr50 = razones.getFirst();
        Map<CriterioDiagnostico, Boolean> decisiones = new EnumMap<>(CriterioDiagnostico.class);
        Boolean superpuestos = rr50.superpuestos();
        if (superpuestos != null) {
            decisiones.put(CriterioDiagnostico.NO_SUPERPOSICION, !superpuestos);
        }
        if (rr50.icCorregido() != null && rr50.icCorregido().valido()) {
            decisiones.put(CriterioDiagnostico.IC_RR_CORREGIDO, rr50.icCorregido().excluyeUno());
        }
        if (rr50.icSinH() != null && rr50.icSinH().valido()) {
            decisiones.put(CriterioDiagnostico.IC_RR_SIN_H, rr50.icSinH().excluyeUno());
        }
        Boolean distinta = decisiones.get(criterio);
        boolean coinciden = decisiones.values().stream().distinct().count() <= 1;

        Clasificacion c;
        if (publicada && rr50.icCorregido() == null) {
            // Referencia con solo la CL50 (D-027): se clasifica como lo hace el laboratorio, por
            // el umbral de la RR50. Sin el IC de la referencia, por debajo de 2 no se puede
            // separar "susceptible" de "incipiente": se dice así, sin elegir uno.
            c = rr50.rr() >= UMBRAL_RESISTENTE ? Clasificacion.RESISTENTE : Clasificacion.RR_MENOR_QUE_DOS;
        } else if (distinta == null) {
            c = Clasificacion.INDETERMINADA;
        } else if (!distinta) {
            c = Clasificacion.SUSCEPTIBLE;
        } else if (rr50.rr() < 1.0) {
            c = Clasificacion.MAS_SUSCEPTIBLE_QUE_REFERENCIA;
        } else if (rr50.rr() < UMBRAL_RESISTENTE) {
            c = Clasificacion.RESISTENCIA_INCIPIENTE;
        } else {
            c = Clasificacion.RESISTENTE;
        }
        return new Resultado(razones, criterio, distinta, decisiones, c, coinciden, publicada);
    }

    private static Intervalo intervalo(double logRR, double var) {
        double ee = Math.sqrt(var);
        double k = ComparadorPoblaciones.VALOR_CRITICO_RAZON;
        return new Intervalo(Math.pow(10, logRR - k * ee), Math.pow(10, logRR + k * ee));
    }

    /**
     * Límites 95 % para el criterio de superposición. Solo si son CONFIABLES (g &lt; 0,5): con
     * g ≥ 0,5 el software de referencia no los imprime (§6.7) y decidir con ellos no tiene sentido; el criterio
     * queda sin decisión (revisión, hallazgo 5).
     */
    private static Intervalo limites95(DosisLetal d) {
        Limites l = d.limitesA(0.95).orElseThrow();
        return l.confiables() ? new Intervalo(l.inferior(), l.superior()) : null;
    }

    private static void exigirLog10(ResultadoPoblacion r) {
        if (!Objects.requireNonNull(r).opciones().log10()) {
            throw new IllegalArgumentException("El diagnóstico de resistencia requiere log10 de la dosis");
        }
    }
}
