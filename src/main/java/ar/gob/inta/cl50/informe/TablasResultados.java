package ar.gob.inta.cl50.informe;

import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.bondad.BondadAjuste;
import ar.gob.inta.cl50.motor.comparacion.RazonDosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.Limites;
import ar.gob.inta.cl50.motor.resistencia.DiagnosticoResistencia;
import ar.gob.inta.cl50.motor.resistencia.RazonResistencia;
import ar.gob.inta.cl50.textos.Textos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tablas de resultados ya formateadas (texto con coma decimal). Las usan la pantalla y el
 * informe PDF, así muestran exactamente lo mismo.
 */
public final class TablasResultados {

    /**
     * Una tabla.
     *
     * @param encabezado títulos de columna
     * @param filas      celdas
     * @param numericas  columnas numéricas (se alinean a la derecha)
     * @param anchos     ancho relativo sugerido de cada columna
     */
    public record Tabla(String[] encabezado, List<String[]> filas, boolean[] numericas, float[] anchos) {
    }

    private TablasResultados() {
    }

    private static String t(String clave, Object... p) {
        return Textos.texto(clave, p);
    }

    /** Datos cargados de una población, con totales (principio 2: lo cargado es lo analizado). */
    public static Tabla datos(Poblacion p, String unidad) {
        List<String[]> filas = new ArrayList<>();
        int nTot = 0;
        int rTot = 0;
        for (Grupo g : p.grupos()) {
            // La concentración tal como se tipeó: la revisión y el PDF muestran exactamente lo cargado.
            // Con coma decimal siempre (§4.3), aunque se haya tipeado "34.4".
            String conc = g.textoDosis() != null && !g.textoDosis().isBlank() ? g.textoDosis().strip().replace('.', ',')
                    : Formato.concentracion(g.dosis());
            filas.add(new String[]{g.esControl() ? t("tabla.control") : conc,
                    Integer.toString(g.n()), Integer.toString(g.r()), Formato.porcentaje(g.proporcion()),
                    g.observacion() == null ? "" : g.observacion()});
            nTot += g.n();
            rTot += g.r();
        }
        filas.add(new String[]{t("tabla.total"), Integer.toString(nTot), Integer.toString(rTot), "", ""});
        return new Tabla(new String[]{t("tabla.concentracion", unidad.isEmpty() ? "" : " (" + unidad + ")"),
                t("tabla.n"), t("tabla.muertos"), t("tabla.mortalidad"), t("tabla.observacion")}, filas,
                new boolean[]{true, true, true, true, false}, new float[]{2.2f, 1.2f, 1.2f, 1.4f, 3.5f});
    }

    /** CL con límites a cada nivel de confianza. */
    public static Tabla dosisLetales(ResultadoPoblacion r, String sigla) {
        List<Double> niveles = r.opciones().nivelesConfianza();
        String[] enc = new String[2 + niveles.size()];
        enc[0] = "";
        enc[1] = t("tabla.valor");
        for (int i = 0; i < niveles.size(); i++) {
            enc[2 + i] = t("tabla.ic", Formato.decimales(100 * niveles.get(i), 0));
        }
        List<String[]> filas = new ArrayList<>();
        for (DosisLetal d : r.dosisLetales()) {
            String[] f = new String[enc.length];
            f[0] = Textos.nivel(sigla, d.nivel().etiqueta());
            f[1] = Formato.numero(d.valor());
            for (int i = 0; i < niveles.size(); i++) {
                f[2 + i] = limites(d.limitesA(niveles.get(i)).orElse(null));
            }
            filas.add(f);
        }
        boolean[] num = new boolean[enc.length];
        float[] anchos = new float[enc.length];
        for (int i = 0; i < enc.length; i++) {
            num[i] = i == 1;
            anchos[i] = i == 0 ? 1f : i == 1 ? 1.2f : 2.2f;
        }
        return new Tabla(enc, filas, num, anchos);
    }

    /** Texto de un par de límites, o el motivo por el que no se muestran. */
    public static String limites(Limites l) {
        if (l == null || !l.calculables()) {
            return t("tabla.noCalculable");
        }
        if (!l.confiables()) {
            return t("tabla.noConfiable", Formato.decimales(l.g(), 2));
        }
        return Formato.numero(l.inferior()) + " – " + Formato.numero(l.superior());
    }

    /** Parámetros con EE y t (sin H, como el software de referencia). */
    public static Tabla parametros(ResultadoPoblacion r) {
        ResultadoAjuste aj = r.ajuste();
        List<String[]> filas = new ArrayList<>();
        filas.add(new String[]{t("tabla.intercepto"), Formato.decimales(aj.a(), 4), Formato.decimales(aj.eeA(), 4),
                Formato.decimales(aj.a() / aj.eeA(), 3)});
        filas.add(new String[]{t("tabla.pendiente"), Formato.decimales(aj.b(), 4), Formato.decimales(aj.eeB(), 4),
                Formato.decimales(aj.tB(), 3)});
        if (aj.estimaC()) {
            filas.add(new String[]{t("tabla.respuestaNatural"), Formato.decimales(aj.c(), 4),
                    Formato.decimales(aj.eeC(), 4), Formato.decimales(aj.c() / aj.eeC(), 3)});
        } else {
            filas.add(new String[]{t("tabla.respuestaNatural"), Formato.decimales(aj.c(), 4),
                    Textos.de("tratamientoC", aj.tratamientoC()), ""});
        }
        return new Tabla(new String[]{t("tabla.parametro"), t("tabla.valor"), t("tabla.ee"), "t"}, filas,
                new boolean[]{false, true, true, true}, new float[]{2.4f, 1.3f, 2f, 1.2f});
    }

    /** Matriz de varianzas-covarianzas (sin H). */
    public static Tabla covarianzas(ResultadoPoblacion r) {
        double[][] v = r.ajuste().covarianza();
        String[] nombres = v.length == 3 ? new String[]{"a", "b", "C"} : new String[]{"a", "b"};
        String[] enc = new String[v.length + 1];
        enc[0] = "";
        System.arraycopy(nombres, 0, enc, 1, v.length);
        List<String[]> filas = new ArrayList<>();
        boolean[] num = new boolean[enc.length];
        float[] anchos = new float[enc.length];
        for (int i = 0; i < v.length; i++) {
            String[] f = new String[enc.length];
            f[0] = nombres[i];
            for (int j = 0; j < v.length; j++) {
                f[1 + j] = String.format(Textos.LOCALE, "%.6g", v[i][j]);
            }
            filas.add(f);
        }
        for (int i = 0; i < enc.length; i++) {
            num[i] = i > 0;
            anchos[i] = i == 0 ? 0.6f : 1.5f;
        }
        return new Tabla(enc, filas, num, anchos);
    }

    /** Bondad de ajuste fila por fila. */
    public static Tabla bondad(ResultadoPoblacion r) {
        List<String[]> filas = new ArrayList<>();
        for (BondadAjuste.Fila f : r.bondad().filas()) {
            filas.add(new String[]{f.control() ? t("tabla.control") : Formato.concentracion(f.dosis()),
                    Integer.toString(f.n()), Integer.toString(f.r()), Formato.decimales(f.esperado(), 2),
                    Formato.decimales(f.residuo(), 3), Formato.decimales(f.probabilidad(), 3),
                    Formato.decimales(f.residuoEstandarizado(), 3)});
        }
        return new Tabla(new String[]{t("tabla.concentracionCorta"), t("tabla.n"), t("tabla.muertos"),
                t("tabla.esperado"), t("tabla.residuo"), t("tabla.probabilidad"), t("tabla.residuoEst")}, filas,
                new boolean[]{true, true, true, true, true, true, true}, new float[]{1.6f, 1, 1, 1.2f, 1.2f, 1.2f, 1.4f});
    }

    /** Línea de resumen del χ². */
    public static String lineaChi2(ResultadoPoblacion r) {
        BondadAjuste b = r.bondad();
        return t("tabla.lineaChi2", Formato.decimales(b.chi2(), 4), b.gl(), Formato.decimales(b.h(), 4),
                Formato.decimales(b.p(), 4), t(r.correccionHeterogeneidad() ? "tabla.aplicada" : "tabla.noAplicada"));
    }

    /** Diagnóstico de resistencia (§9.4): una fila por población y nivel. */
    public static Tabla resistencia(Map<String, DiagnosticoResistencia.Resultado> diag, String sigla) {
        List<String[]> filas = new ArrayList<>();
        for (var e : diag.entrySet()) {
            for (RazonResistencia rr : e.getValue().razones()) {
                String cuenta = Formato.numero(rr.clPoblacion()) + " / " + Formato.numero(rr.clReferencia());
                String ic = rr.icCorregido() == null ? "—"
                        : Formato.decimales(rr.icCorregido().inferior(), 2) + " – "
                        + Formato.decimales(rr.icCorregido().superior(), 2);
                String icPp = rr.icSinH() == null ? "—"
                        : Formato.decimales(rr.icSinH().inferior(), 2) + " – "
                        + Formato.decimales(rr.icSinH().superior(), 2);
                boolean es50 = rr.nivel().proporcion() == 0.5;
                filas.add(new String[]{e.getKey(), "RR" + (rr.nivel().probit9() ? " " + Textos.texto("ui.nivelProbit9") : rr.nivel().etiqueta()), cuenta,
                        Formato.decimales(rr.rr(), 3), ic, icPp,
                        es50 ? Textos.de("clasificacion", e.getValue().clasificacion()) : ""});
            }
        }
        // Con una referencia de la que solo se conoce la CL50 no hay intervalos de la RR: esas dos
        // columnas quedarían llenas de "—", así que no se muestran (D-027).
        boolean hayIc = diag.values().stream().anyMatch(d -> !d.soloPorRr());
        if (!hayIc) {
            List<String[]> cortas = new ArrayList<>();
            for (String[] f : filas) {
                cortas.add(new String[]{f[0], f[1], f[2], f[3], f[6]});
            }
            return new Tabla(new String[]{t("tabla.poblacion"), "", t("tabla.cuenta", sigla), "RR",
                    t("tabla.clasificacion")}, cortas,
                    new boolean[]{false, false, true, true, false},
                    new float[]{1.5f, 0.8f, 3f, 1f, 4f});
        }
        return new Tabla(new String[]{t("tabla.poblacion"), "", t("tabla.cuenta", sigla), "RR",
                t("tabla.icCorregido"), t("tabla.icSinH"), t("tabla.clasificacion")}, filas,
                new boolean[]{false, false, true, true, true, true, false},
                new float[]{1.4f, 0.7f, 2.6f, 0.8f, 1.4f, 1.3f, 2.4f});
    }

    /** Pruebas de igualdad y paralelismo. */
    public static Tabla pruebas(AnalizadorEnsayo.Resultado r) {
        var c = r.comparacion();
        List<String[]> filas = new ArrayList<>();
        filas.add(new String[]{t("tabla.igualdad"), Formato.decimales(c.igualdad().chi2(), 3),
                Integer.toString(c.igualdad().gl()), Formato.decimales(c.igualdad().p(), 4),
                t(c.igualdad().rechazada() ? "tabla.rechazada" : "tabla.noRechazada")});
        filas.add(new String[]{t("tabla.paralelismo"), Formato.decimales(c.paralelismo().chi2(), 3),
                Integer.toString(c.paralelismo().gl()), Formato.decimales(c.paralelismo().p(), 4),
                t(c.paralelismo().rechazada() ? "tabla.rechazada" : "tabla.noRechazada")});
        return new Tabla(new String[]{t("tabla.hipotesis"), "χ²", t("tabla.gl"), "p", t("tabla.resultado")}, filas,
                new boolean[]{false, true, true, true, false}, new float[]{3.5f, 1, 0.7f, 1, 1.5f});
    }

    /** Razones de CL respecto de la primera población. */
    public static Tabla razones(List<RazonDosisLetal> razones, String base, String sigla) {
        List<String[]> filas = new ArrayList<>();
        for (RazonDosisLetal rz : razones) {
            filas.add(new String[]{base + " / " + rz.poblacion(), Textos.nivel(sigla, rz.nivel().etiqueta()),
                    Formato.decimales(rz.razon(), 3),
                    Formato.decimales(rz.inferior(), 3) + " – " + Formato.decimales(rz.superior(), 3),
                    t(rz.significativa() ? "tabla.difieren" : "tabla.noDifieren")});
        }
        return new Tabla(new String[]{t("tabla.razon"), t("tabla.nivel"), t("tabla.valor"), t("tabla.ic", "95"),
                t("tabla.resultado")}, filas, new boolean[]{false, false, true, true, false},
                new float[]{2.4f, 0.8f, 1, 1.6f, 1.6f});
    }
}
