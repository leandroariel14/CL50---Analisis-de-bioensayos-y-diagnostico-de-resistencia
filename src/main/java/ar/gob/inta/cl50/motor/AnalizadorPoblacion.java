package ar.gob.inta.cl50.motor;

import ar.gob.inta.cl50.datos.Modelo;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.motor.ajuste.AjustadorIndividual;
import ar.gob.inta.cl50.motor.ajuste.DatosPreparados;
import ar.gob.inta.cl50.motor.ajuste.FilaAnalisis;
import ar.gob.inta.cl50.motor.ajuste.PreparadorDatos;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.bondad.BondadAjuste;
import ar.gob.inta.cl50.motor.dosisletal.CalculadorDosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.Limites;
import ar.gob.inta.cl50.motor.modelo.Enlace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Punto de entrada del motor para UNA población: prepara los datos, ajusta, evalúa la bondad de
 * ajuste, decide la corrección por heterogeneidad, calcula las CL y arma las advertencias.
 *
 * <p>Uso:
 * <pre>
 *   ResultadoPoblacion r = new AnalizadorPoblacion().analizar(poblacion, OpcionesAnalisis.porDefecto());
 * </pre>
 */
public final class AnalizadorPoblacion {

    /**
     * Umbrales de las advertencias configurables (ESPECIFICACION §8.2).
     *
     * @param controlAlto      mortalidad del control a partir de la cual se avisa (defecto 10 %)
     * @param controlMuyAlto   mortalidad del control para el aviso fuerte (defecto 20 %)
     * @param tPendiente       t mínima de la pendiente (defecto 1,96, el del manual del software de referencia)
     * @param residuoAlto      |residuo estandarizado| a partir del cual se marca una fila (2)
     * @param caidaNoMonotona  caída de mortalidad entre dosis consecutivas para avisar (0,10)
     * @param factorEscala     razón entre dosis consecutivas, en múltiplos de la mediana (3)
     */
    public record Umbrales(double controlAlto, double controlMuyAlto, double tPendiente, double residuoAlto,
                           double caidaNoMonotona, double factorEscala) {
        public static Umbrales porDefecto() {
            return new Umbrales(0.10, 0.20, 1.96, 2.0, 0.10, 3.0);
        }
    }

    private final Umbrales umbrales;

    public AnalizadorPoblacion() {
        this(Umbrales.porDefecto());
    }

    public AnalizadorPoblacion(Umbrales umbrales) {
        this.umbrales = umbrales;
    }

    /**
     * Analiza una población.
     *
     * @throws ErrorAnalisis si los datos no permiten calcular (ESPECIFICACION §8.1)
     */
    public ResultadoPoblacion analizar(Poblacion poblacion, OpcionesAnalisis opciones) {
        Enlace enlace = Enlace.de(opciones.modelo());
        DatosPreparados datos = PreparadorDatos.preparar(poblacion, opciones);
        AjustadorIndividual.Salida salida = AjustadorIndividual.ajustar(datos, enlace, opciones.respuestaNatural());
        ResultadoAjuste ajuste = salida.ajuste();
        BondadAjuste bondad = BondadAjuste.calcular(ajuste, enlace);
        boolean corregir = debeCorregir(opciones, bondad);

        CalculadorDosisLetal calc = new CalculadorDosisLetal(ajuste, enlace, opciones.log10(), corregir,
                bondad.h(), bondad.gl());
        List<DosisLetal> dosis = new ArrayList<>();
        for (NivelLetal nivel : opciones.niveles()) {
            dosis.add(calc.calcular(nivel, opciones.nivelesConfianza()));
        }

        List<Advertencia> adv = new ArrayList<>(salida.advertencias());
        agregarAdvertencias(adv, opciones, datos, ajuste, bondad, corregir, calc, dosis);
        return new ResultadoPoblacion(poblacion.nombre(), opciones, datos, ajuste, bondad, corregir, dosis, adv);
    }

    /**
     * Regla de corrección por heterogeneidad (ESPECIFICACION §6.6). Por defecto, como el software de referencia en
     * la práctica: siempre que H &gt; 1 (DECISIONES D-002).
     */
    static boolean debeCorregir(OpcionesAnalisis opciones, BondadAjuste bondad) {
        if (!bondad.tieneGradosDeLibertad() || !(bondad.h() > 1.0)) {
            return false;
        }
        return switch (opciones.heterogeneidad()) {
            case SI_H_MAYOR_QUE_1 -> true;
            case SI_CHI2_SIGNIFICATIVO -> bondad.p() < 0.05;
            case NUNCA -> false;
        };
    }

    private void agregarAdvertencias(List<Advertencia> adv, OpcionesAnalisis op, DatosPreparados datos,
                                     ResultadoAjuste ajuste, BondadAjuste bondad, boolean corregir,
                                     CalculadorDosisLetal calc, List<DosisLetal> dosis) {
        if (op.modelo() == Modelo.LOGIT) {
            adv.add(Advertencia.de(CodigoAdvertencia.LOGIT_NO_VALIDADO));
        }
        // Control
        if (datos.control() == null) {
            adv.add(Advertencia.de(CodigoAdvertencia.SIN_CONTROL));
        } else {
            double pc = datos.control().proporcion();
            if (pc > umbrales.controlMuyAlto()) {
                adv.add(Advertencia.de(CodigoAdvertencia.CONTROL_MUY_ALTO, 100 * pc));
            } else if (pc > umbrales.controlAlto()) {
                adv.add(Advertencia.de(CodigoAdvertencia.CONTROL_ALTO, 100 * pc));
            }
        }
        // Bondad de ajuste
        if (!bondad.tieneGradosDeLibertad()) {
            adv.add(Advertencia.de(CodigoAdvertencia.SIN_GRADOS_DE_LIBERTAD));
        } else if (bondad.p() < 0.05) {
            adv.add(Advertencia.de(CodigoAdvertencia.AJUSTE_DEFICIENTE, bondad.chi2(), bondad.gl(), bondad.p()));
        }
        if (corregir) {
            adv.add(Advertencia.de(CodigoAdvertencia.HETEROGENEIDAD_APLICADA, bondad.h()));
        }
        for (BondadAjuste.Fila f : bondad.filas()) {
            if (!f.control() && Math.abs(f.residuoEstandarizado()) > umbrales.residuoAlto()) {
                adv.add(Advertencia.de(CodigoAdvertencia.RESIDUO_ALTO, f.dosis(), f.residuoEstandarizado()));
            }
        }
        // Pendiente: t sin H (como el software de referencia) o g ≥ 1 al 95 % (§8.2).
        double t = ajuste.tB();
        if (t < umbrales.tPendiente() || calc.g(0.95) >= 1.0) {
            adv.add(Advertencia.de(CodigoAdvertencia.PENDIENTE_NO_SIGNIFICATIVA, t));
        }
        // Límites (g no depende del porcentaje: una advertencia por nivel de confianza).
        if (!dosis.isEmpty()) {
            for (Limites l : dosis.getFirst().limites()) {
                if (!l.calculables()) {
                    adv.add(Advertencia.de(CodigoAdvertencia.LIMITES_NO_CALCULABLES, l.nivel(), l.g()));
                } else if (!l.confiables()) {
                    adv.add(Advertencia.de(CodigoAdvertencia.LIMITES_NO_CONFIABLES, l.nivel(), l.g()));
                }
            }
        }
        for (DosisLetal d : dosis) {
            if (d.valor() < datos.dosisMinima() || d.valor() > datos.dosisMaxima()) {
                adv.add(Advertencia.de(CodigoAdvertencia.EXTRAPOLACION, d.nivel().etiqueta()));
            }
            if (!op.log10() && d.limites().stream().anyMatch(l -> l.inferior() <= 0)) {
                adv.add(Advertencia.de(CodigoAdvertencia.LIMITE_NEGATIVO, d.nivel().etiqueta()));
            }
        }
        advertenciasDeCarga(adv, datos);
    }

    /** Avisos sobre posibles errores de carga: mortalidad no monótona y dosis fuera de escala. */
    private void advertenciasDeCarga(List<Advertencia> adv, DatosPreparados datos) {
        // Agrupar réplicas por concentración.
        List<double[]> g = new ArrayList<>(); // {dosis, n, r}
        for (FilaAnalisis f : datos.dosis()) {
            if (!g.isEmpty() && g.getLast()[0] == f.dosis()) {
                g.getLast()[1] += f.n();
                g.getLast()[2] += f.r();
            } else {
                g.add(new double[]{f.dosis(), f.n(), f.r()});
            }
        }
        for (int i = 1; i < g.size(); i++) {
            double pAnt = g.get(i - 1)[2] / g.get(i - 1)[1];
            double p = g.get(i)[2] / g.get(i)[1];
            if (pAnt - p > umbrales.caidaNoMonotona()) {
                adv.add(Advertencia.de(CodigoAdvertencia.NO_MONOTONA, g.get(i - 1)[0], g.get(i)[0]));
            }
        }
        // Fuera de escala: razón entre concentraciones consecutivas mayor que k veces la mediana
        // de esas razones (necesita al menos 4 concentraciones para que la mediana tenga sentido).
        if (g.size() >= 4) {
            double[] razones = new double[g.size() - 1];
            for (int i = 1; i < g.size(); i++) {
                razones[i - 1] = g.get(i)[0] / g.get(i - 1)[0];
            }
            double[] ord = razones.clone();
            Arrays.sort(ord);
            double mediana = ord.length % 2 == 1 ? ord[ord.length / 2]
                    : 0.5 * (ord[ord.length / 2 - 1] + ord[ord.length / 2]);
            for (int i = 0; i < razones.length; i++) {
                if (razones[i] > umbrales.factorEscala() * mediana) {
                    // La sospechosa es la concentración extrema del salto: la mayor si el salto está
                    // arriba de todo, la menor si está abajo de todo, y si no la mayor.
                    double sospechosa = (i == 0) ? g.get(0)[0] : g.get(i + 1)[0];
                    adv.add(Advertencia.de(CodigoAdvertencia.FUERA_DE_ESCALA, sospechosa));
                }
            }
        }
    }
}
