package ar.gob.inta.cl50.motor.comparacion;

import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.motor.CodigoError;
import ar.gob.inta.cl50.motor.ErrorAnalisis;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.ajuste.FilaAnalisis;
import ar.gob.inta.cl50.motor.ajuste.Maximizador;
import ar.gob.inta.cl50.motor.ajuste.ModeloVerosimilitud;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.distribuciones.Distribuciones;
import ar.gob.inta.cl50.motor.dosisletal.CalculadorDosisLetal;
import ar.gob.inta.cl50.motor.modelo.Enlace;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Comparación entre dos o más poblaciones analizadas con las mismas opciones:
 * pruebas de igualdad y paralelismo (§6.8) y razones de dosis letales (§6.9).
 *
 * <p><b>Pruebas LR, formulación que reproduce el software de referencia</b> (verificada con chor.dat; de cinco
 * variantes probadas es la única que da 83,29 y 0,60, DECISIONES D-008):
 * <ul>
 *   <li>ℓ_ind = Σ ℓ_i de los ajustes individuales (solo filas de dosis).</li>
 *   <li>En los ajustes restringidos, C_i NO se reestima: queda fija en la Ĉ_i individual.</li>
 *   <li>Igualdad: un solo (a, b); LR = 2(ℓ_ind − ℓ_igual), gl = 2(k − 1).</li>
 *   <li>Paralelismo: b común, a_i propios; LR = 2(ℓ_ind − ℓ_paralelo), gl = k − 1.</li>
 *   <li>Sin H ni t: χ² directo.</li>
 * </ul>
 *
 * <p><b>Razones</b> (DECISIONES D-007): razón = CL_1 / CL_i; Var(m_j) por método delta con V SIN H;
 * IC = 10^(log10 razón ± 2,0·EE). El 2,0 figura en el manual del software de referencia (IV.I, paso 4) y es el
 * único valor que reproduce sus 8 razones.
 */
public final class ComparadorPoblaciones {

    /** Valor crítico del software de referencia para el IC de las razones. */
    public static final double VALOR_CRITICO_RAZON = 2.0;

    /**
     * Resultado de comparar poblaciones.
     *
     * @param igualdad     prueba de igualdad (pendiente e intercepto)
     * @param paralelismo  prueba de paralelismo (pendiente)
     * @param aParalelo    interceptos del ajuste con pendiente común
     * @param bParalelo    pendiente común
     * @param aIgual       intercepto del ajuste común
     * @param bIgual       pendiente del ajuste común
     * @param razones      razones de CL respecto de la primera población (vacía sin log10)
     */
    public record Resultado(PruebaRazonVerosimilitud igualdad, PruebaRazonVerosimilitud paralelismo,
                            double[] aParalelo, double bParalelo, double aIgual, double bIgual,
                            List<RazonDosisLetal> razones) {
        public Resultado {
            razones = List.copyOf(razones);
        }
    }

    /** Pendiente del arranque de reserva de los ajustes restringidos. */
    private static final double PENDIENTE_RESERVA = 0.5;

    private ComparadorPoblaciones() {
    }

    /**
     * @param poblaciones resultados individuales, la primera es la base de las razones
     * @throws ErrorAnalisis si hay menos de 2 poblaciones o un ajuste restringido no converge
     */
    public static Resultado comparar(List<ResultadoPoblacion> poblaciones) {
        int k = poblaciones.size();
        if (k < 2) {
            throw new ErrorAnalisis(CodigoError.POCAS_POBLACIONES, null);
        }
        Enlace enlace = poblaciones.getFirst().enlace();

        double llInd = 0.0;
        for (ResultadoPoblacion r : poblaciones) {
            llInd += r.ajuste().logVerosimilitudDosis();
        }

        // --- Paralelismo: θ = (a_1 … a_k, b) ---
        List<ModeloVerosimilitud.Bloque> bloquesPar = new ArrayList<>();
        double bMedia = poblaciones.stream().mapToDouble(r -> r.ajuste().b()).average().orElse(1.0);
        double[] inicioPar = new double[k + 1];
        for (int i = 0; i < k; i++) {
            ResultadoAjuste aj = poblaciones.get(i).ajuste();
            List<FilaAnalisis> filas = poblaciones.get(i).datos().dosis();
            bloquesPar.add(new ModeloVerosimilitud.Bloque(filas, i, k, ModeloVerosimilitud.FIJO, aj.c()));
            // Mantener la CL50 individual al cambiar la pendiente: a_i' = a_i + (b_i − b̄)·x̄_i.
            double xMedia = filas.stream().mapToDouble(FilaAnalisis::x).average().orElse(0.0);
            inicioPar[i] = aj.a() + (aj.b() - bMedia) * xMedia;
        }
        inicioPar[k] = bMedia;
        ModeloVerosimilitud modeloPar = new ModeloVerosimilitud(enlace, bloquesPar, k + 1);
        // Arranque de reserva: pendiente suave que conserva la CL50 de cada población. Con
        // pendientes individuales muy distintas el arranque anterior puede dar ℓ = −∞ (revisión,
        // hallazgo 7).
        double[] reservaPar = new double[k + 1];
        for (int i = 0; i < k; i++) {
            ResultadoAjuste aj = poblaciones.get(i).ajuste();
            reservaPar[i] = -PENDIENTE_RESERVA * (-aj.a() / aj.b());
        }
        reservaPar[k] = PENDIENTE_RESERVA;
        Maximizador.Resultado maxPar = maximizarOFallar(modeloPar, inicioPar, reservaPar);
        double llPar = modeloPar.logVerosimilitudDosis(maxPar.theta());

        // --- Igualdad: θ = (a, b) ---
        List<ModeloVerosimilitud.Bloque> bloquesIg = new ArrayList<>();
        double aMedia = 0.0;
        for (int i = 0; i < k; i++) {
            bloquesIg.add(new ModeloVerosimilitud.Bloque(poblaciones.get(i).datos().dosis(), 0, 1,
                    ModeloVerosimilitud.FIJO, poblaciones.get(i).ajuste().c()));
            aMedia += maxPar.theta()[i] / k;
        }
        ModeloVerosimilitud modeloIg = new ModeloVerosimilitud(enlace, bloquesIg, 2);
        double mMedia = 0.0;
        for (ResultadoPoblacion r : poblaciones) {
            mMedia += -r.ajuste().a() / r.ajuste().b() / k;
        }
        Maximizador.Resultado maxIg = maximizarOFallar(modeloIg, new double[]{aMedia, maxPar.theta()[k]},
                new double[]{-PENDIENTE_RESERVA * mMedia, PENDIENTE_RESERVA});
        double llIg = modeloIg.logVerosimilitudDosis(maxIg.theta());

        int glIg = 2 * (k - 1);
        int glPar = k - 1;
        double lrIg = Math.max(0.0, 2.0 * (llInd - llIg));
        double lrPar = Math.max(0.0, 2.0 * (llInd - llPar));
        PruebaRazonVerosimilitud igualdad = new PruebaRazonVerosimilitud(lrIg, glIg,
                Distribuciones.chiCuadradoCola(lrIg, glIg));
        PruebaRazonVerosimilitud paralelismo = new PruebaRazonVerosimilitud(lrPar, glPar,
                Distribuciones.chiCuadradoCola(lrPar, glPar));

        double[] aPar = new double[k];
        System.arraycopy(maxPar.theta(), 0, aPar, 0, k);
        List<RazonDosisLetal> razones = razones(poblaciones);
        return new Resultado(igualdad, paralelismo, aPar, maxPar.theta()[k], maxIg.theta()[0],
                maxIg.theta()[1], razones);
    }

    /**
     * Razones de CL de cada población respecto de la primera, para cada nivel de las opciones.
     * No dependen de las pruebas LR: se pueden calcular aunque éstas fallen. Vacío sin log10.
     */
    public static List<RazonDosisLetal> razones(List<ResultadoPoblacion> poblaciones) {
        ResultadoPoblacion base = poblaciones.getFirst();
        List<RazonDosisLetal> lista = new ArrayList<>();
        if (!base.opciones().log10()) {
            return lista;
        }
        for (int i = 1; i < poblaciones.size(); i++) {
            ResultadoPoblacion otra = poblaciones.get(i);
            for (NivelLetal nivel : base.opciones().niveles()) {
                lista.add(razon(base, otra, nivel, VALOR_CRITICO_RAZON, false));
            }
        }
        return lista;
    }

    /**
     * Razón CL_numerador / CL_denominador con IC por método delta en escala log10.
     *
     * @param conH si {@code true}, cada varianza se multiplica por su H cuando H &gt; 1 (versión
     *             "corregida" del diagnóstico de resistencia, §9.3); el software de referencia usa {@code false}
     */
    public static RazonDosisLetal razon(ResultadoPoblacion numerador, ResultadoPoblacion denominador,
                                        NivelLetal nivel, double valorCritico, boolean conH) {
        double m1 = numerador.dosisLetal(nivel).m();
        double m2 = denominador.dosisLetal(nivel).m();
        double var = varianzaM(numerador, m1, conH) + varianzaM(denominador, m2, conH);
        double d = m1 - m2;
        double ee = Math.sqrt(var);
        return new RazonDosisLetal(denominador.nombre(), nivel, Math.pow(10, d),
                Math.pow(10, d - valorCritico * ee), Math.pow(10, d + valorCritico * ee));
    }

    /** Var(m) por método delta, opcionalmente multiplicada por H &gt; 1. */
    public static double varianzaM(ResultadoPoblacion r, double m, boolean conH) {
        double v = CalculadorDosisLetal.varianzaDelta(r.ajuste(), m);
        double h = r.bondad().h();
        return (conH && r.bondad().tieneGradosDeLibertad() && h > 1.0) ? v * h : v;
    }

    private static Maximizador.Resultado maximizarOFallar(ModeloVerosimilitud modelo, double[] inicio,
                                                          double[] reserva) {
        Maximizador.Resultado max = Maximizador.maximizar(modelo, inicio, Set.of());
        if (!max.convergio()) {
            max = Maximizador.maximizar(modelo, reserva, Set.of());
        }
        if (!max.convergio()) {
            throw new ErrorAnalisis(CodigoError.NO_CONVERGE, null);
        }
        return max;
    }
}
