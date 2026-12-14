package ar.gob.inta.cl50.informe.grafico;

import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.informe.Formato;
import ar.gob.inta.cl50.informe.ResumenClaro;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.ajuste.FilaAnalisis;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.distribuciones.Distribuciones;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.Limites;
import ar.gob.inta.cl50.motor.modelo.Enlace;
import ar.gob.inta.cl50.textos.Textos;

import java.util.ArrayList;
import java.util.List;

/**
 * Gráfico dosis-respuesta (ESPECIFICACION §4.5): puntos observados, curva ajustada y CL50 con su
 * IC 95 %, un color por población. Eje X logarítmico (o lineal sin log10); eje Y en escala
 * probit (o lineal).
 *
 * <p>Se dibuja sobre un {@link Lienzo}: el mismo código produce la pantalla y el PDF.
 */
public final class GraficoDosisRespuesta {

    /**
     * Opciones de presentación.
     *
     * @param escalaProbit eje Y en escala probit (si no, lineal 0–100 %)
     * @param corregido    mostrar mortalidad corregida por la respuesta natural (Abbott)
     */
    public record Opciones(boolean escalaProbit, boolean corregido) {
        public static Opciones porDefecto() {
            return new Opciones(true, false);
        }
    }

    /** Colores de las poblaciones (distinguibles también impresos en gris). */
    public static final int[] COLORES = {0x1F5FA8, 0xC0501F, 0x2E7D4F, 0x8E2C8E, 0x9A7B00, 0x4A4A4A};

    private static final int GRIS_EJES = 0x555555;
    private static final int GRIS_GRILLA = 0xDDDDDD;
    private static final double MARGEN_IZQ = 58;
    private static final double MARGEN_DER = 14;
    private static final double MARGEN_SUP = 14;
    private static final double MARGEN_INF = 46;
    private static final double TAM_TEXTO = 9;
    /** En escala probit, 0 % y 100 % se dibujan en estos límites (con marcador hueco). */
    private static final double P_MIN = 0.005;
    private static final double P_MAX = 0.995;
    private static final double[] MARCAS_PROBIT = {0.01, 0.02, 0.05, 0.10, 0.20, 0.30, 0.50, 0.70, 0.80, 0.90,
            0.95, 0.98, 0.99};
    private static final int SEGMENTOS_CURVA = 120;

    private GraficoDosisRespuesta() {
    }

    /** Dibuja el gráfico del ensayo en un área de {@code ancho} × {@code alto} puntos. */
    public static void dibujar(Lienzo l, AnalizadorEnsayo.Resultado r, double ancho, double alto, Opciones op) {
        List<ResultadoPoblacion> pobs = new ArrayList<>();
        for (var ro : r.poblaciones()) {
            if (ro.ok()) {
                pobs.add(ro.resultado());
            }
        }
        if (pobs.isEmpty()) {
            l.color(GRIS_EJES);
            l.texto(ancho / 2, alto / 2, Textos.texto("grafico.sinDatos"), TAM_TEXTO + 1, Lienzo.Alineacion.CENTRO,
                    false);
            return;
        }
        boolean log = pobs.getFirst().opciones().log10();
        String unidad = ResumenClaro.unidad(r.ensayo().datosGenerales());
        Escalas e = escalas(pobs, log, op, ancho, alto);
        ejes(l, e, unidad, r.ensayo().datosGenerales() != null
                && r.ensayo().datosGenerales().tipoMagnitud() != null
                && r.ensayo().datosGenerales().tipoMagnitud().sigla().equals("DL"));
        for (int i = 0; i < pobs.size(); i++) {
            poblacion(l, e, pobs.get(i), COLORES[i % COLORES.length]);
        }
        if (pobs.size() > 1) {
            leyenda(l, e, pobs);
        }
    }

    // ------------------------------------------------------------------ escalas

    private record Escalas(boolean log, boolean probit, boolean corregido, double xMin, double xMax, double yMin,
                           double yMax, double izq, double der, double sup, double inf) {

        double px(double dosis) {
            double v = log ? Math.log10(dosis) : dosis;
            return izq + (v - xMin) / (xMax - xMin) * (der - izq);
        }

        double py(double p) {
            double v = probit ? Distribuciones.normalInversa(Math.min(Math.max(p, P_MIN), P_MAX)) : p;
            return inf - (v - yMin) / (yMax - yMin) * (inf - sup);
        }

        boolean dentroX(double dosis) {
            double x = px(dosis);
            return x >= izq - 0.5 && x <= der + 0.5 && (!log || dosis > 0);
        }
    }

    private static Escalas escalas(List<ResultadoPoblacion> pobs, boolean log, Opciones op, double ancho,
                                   double alto) {
        double min = Double.POSITIVE_INFINITY;
        double max = 0;
        for (ResultadoPoblacion p : pobs) {
            for (FilaAnalisis f : p.datos().dosis()) {
                if (f.dosis() > 0) {
                    min = Math.min(min, f.dosis());
                }
                max = Math.max(max, f.dosis());
            }
        }
        double xMin;
        double xMax;
        if (log) {
            double lmin = Math.log10(min);
            double lmax = Math.log10(max);
            double holgura = Math.max(0.1, 0.08 * (lmax - lmin));
            xMin = lmin - holgura;
            xMax = lmax + holgura;
        } else {
            xMin = 0;
            xMax = max * 1.05;
        }
        // Un poco de margen más allá de 0,5 % y 99,5 % para que los puntos de 0 % y 100 % (dibujados
        // en esos valores) queden dentro del recuadro.
        double yMin = op.escalaProbit() ? Distribuciones.normalInversa(P_MIN / 2.5) : -0.03;
        double yMax = op.escalaProbit() ? Distribuciones.normalInversa(1 - (1 - P_MAX) / 2.5) : 1.03;
        return new Escalas(log, op.escalaProbit(), op.corregido(), xMin, xMax, yMin, yMax, MARGEN_IZQ,
                ancho - MARGEN_DER, MARGEN_SUP, alto - MARGEN_INF);
    }

    // ------------------------------------------------------------------ ejes

    private static void ejes(Lienzo l, Escalas e, String unidad, boolean dosis) {
        // Eje Y
        double[] marcasY = e.probit() ? MARCAS_PROBIT : new double[]{0, .1, .2, .3, .4, .5, .6, .7, .8, .9, 1};
        for (double p : marcasY) {
            double y = e.py(p);
            l.color(GRIS_GRILLA);
            l.linea(e.izq(), y, e.der(), y, 0.5, false);
            l.color(GRIS_EJES);
            l.linea(e.izq() - 3, y, e.izq(), y, 0.8, false);
            l.texto(e.izq() - 5, y + 3, Formato.decimales(100 * p, 0), TAM_TEXTO, Lienzo.Alineacion.DERECHA, false);
        }
        // Eje X
        double anteriorDer = Double.NEGATIVE_INFINITY;
        for (double v : marcasX(e)) {
            double x = e.px(v);
            l.color(GRIS_GRILLA);
            l.linea(x, e.sup(), x, e.inf(), 0.5, false);
            l.color(GRIS_EJES);
            l.linea(x, e.inf(), x, e.inf() + 3, 0.8, false);
            String txt = Formato.concentracion(v);
            double w = l.anchoTexto(txt, TAM_TEXTO);
            if (x - w / 2 > anteriorDer + 4) {
                l.texto(x, e.inf() + 13, txt, TAM_TEXTO, Lienzo.Alineacion.CENTRO, false);
                anteriorDer = x + w / 2;
            }
        }
        l.color(GRIS_EJES);
        l.linea(e.izq(), e.inf(), e.der(), e.inf(), 1, false);
        l.linea(e.izq(), e.sup(), e.izq(), e.inf(), 1, false);
        l.color(GRIS_GRILLA);
        l.linea(e.izq(), e.sup(), e.der(), e.sup(), 0.8, false);
        l.linea(e.der(), e.sup(), e.der(), e.inf(), 0.8, false);
        l.color(GRIS_EJES);
        String tituloX = Textos.texto(dosis ? "grafico.ejeDosis" : "grafico.ejeConcentracion")
                + (unidad.isEmpty() ? "" : " (" + unidad + ")")
                + (e.log() ? " — " + Textos.texto("grafico.escalaLog") : "");
        l.texto((e.izq() + e.der()) / 2, e.inf() + 32, tituloX, TAM_TEXTO + 1, Lienzo.Alineacion.CENTRO, false);
        String tituloY = Textos.texto(e.corregido() ? "grafico.ejeMortalidadCorregida" : "grafico.ejeMortalidad")
                + (e.probit() ? " — " + Textos.texto("grafico.escalaProbit") : "");
        l.texto(14, (e.sup() + e.inf()) / 2, tituloY, TAM_TEXTO + 1, Lienzo.Alineacion.CENTRO, true);
    }

    /** Marcas del eje X: 1, 2 y 5 por década (log) o 10 divisiones "redondas" (lineal). */
    static List<Double> marcasX(Escalas e) {
        List<Double> lista = new ArrayList<>();
        if (e.log()) {
            int d0 = (int) Math.floor(e.xMin());
            int d1 = (int) Math.ceil(e.xMax());
            double ancho = e.xMax() - e.xMin();
            double[] mult = ancho > 2.5 ? new double[]{1} : ancho > 1.2 ? new double[]{1, 2, 5}
                    : new double[]{1, 1.5, 2, 3, 4, 5, 6, 7, 8, 9};
            for (int d = d0; d <= d1; d++) {
                for (double m : mult) {
                    double v = m * Math.pow(10, d);
                    double lv = Math.log10(v);
                    if (lv >= e.xMin() && lv <= e.xMax()) {
                        lista.add(redondear(v));
                    }
                }
            }
        } else {
            double paso = pasoRedondo(e.xMax() / 8);
            for (double v = 0; v <= e.xMax() + 1e-12; v += paso) {
                lista.add(redondear(v));
            }
        }
        return lista;
    }

    private static double pasoRedondo(double bruto) {
        double base = Math.pow(10, Math.floor(Math.log10(bruto)));
        for (double m : new double[]{1, 2, 5, 10}) {
            if (m * base >= bruto) {
                return m * base;
            }
        }
        return 10 * base;
    }

    private static double redondear(double v) {
        return Double.parseDouble(String.format(java.util.Locale.ROOT, "%.10g", v));
    }

    // ------------------------------------------------------------------ población

    private static void poblacion(Lienzo l, Escalas e, ResultadoPoblacion p, int color) {
        ResultadoAjuste aj = p.ajuste();
        Enlace enlace = p.enlace();
        double c = aj.c();
        l.color(color);
        // Curva ajustada
        double x0 = e.xMin();
        double x1 = e.xMax();
        double prevX = Double.NaN;
        double prevY = Double.NaN;
        for (int i = 0; i <= SEGMENTOS_CURVA; i++) {
            double v = x0 + (x1 - x0) * i / SEGMENTOS_CURVA;
            double dosis = e.log() ? Math.pow(10, v) : v;
            if (!e.log() && dosis <= 0 && p.opciones().log10()) {
                continue;
            }
            double f = enlace.acumulada(aj.a() + aj.b() * (p.opciones().log10() ? Math.log10(dosis) : dosis));
            double prob = e.corregido() ? f : c + (1 - c) * f;
            double px = e.px(dosis);
            double py = e.py(prob);
            if (!Double.isNaN(prevX)) {
                l.linea(prevX, prevY, px, py, 1.6, false);
            }
            prevX = px;
            prevY = py;
        }
        // Puntos observados
        for (FilaAnalisis f : p.datos().dosis()) {
            if (!e.dentroX(f.dosis())) {
                continue;
            }
            double prop = (double) f.r() / f.n();
            if (e.corregido()) {
                prop = Math.max(0, (prop - c) / (1 - c));
            }
            boolean enBorde = e.probit() && (prop <= P_MIN || prop >= P_MAX);
            l.circulo(e.px(f.dosis()), e.py(prop), 3.2, !enBorde);
        }
        // CL50 con IC 95 %
        DosisLetal cl50 = p.dosisLetal(NivelLetal.CL50);
        if (Double.isFinite(cl50.valor()) && e.dentroX(cl50.valor())) {
            double prob50 = e.corregido() ? 0.5 : c + (1 - c) * 0.5;
            double xc = e.px(cl50.valor());
            double yc = e.py(prob50);
            l.linea(xc, yc, xc, e.inf(), 0.9, true);
            Limites l95 = cl50.limitesA(0.95).orElse(null);
            if (l95 != null && l95.confiables() && l95.inferior() > 0) {
                double xi = Math.max(e.izq(), e.px(l95.inferior()));
                double xs = Math.min(e.der(), e.px(l95.superior()));
                l.linea(xi, yc, xs, yc, 1.4, false);
                l.linea(xi, yc - 4, xi, yc + 4, 1.4, false);
                l.linea(xs, yc - 4, xs, yc + 4, 1.4, false);
            }
        }
    }

    private static void leyenda(Lienzo l, Escalas e, List<ResultadoPoblacion> pobs) {
        double x = e.izq() + 10;
        double y = e.sup() + 12;
        for (int i = 0; i < pobs.size(); i++) {
            l.color(COLORES[i % COLORES.length]);
            l.linea(x, y - 3, x + 16, y - 3, 1.6, false);
            l.circulo(x + 8, y - 3, 3, true);
            l.color(0x222222);
            l.texto(x + 22, y, pobs.get(i).nombre(), TAM_TEXTO, Lienzo.Alineacion.IZQUIERDA, false);
            y += 13;
        }
    }
}
