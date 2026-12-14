package ar.gob.inta.cl50.informe;

import ar.gob.inta.cl50.Version;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.Limites;
import ar.gob.inta.cl50.motor.resistencia.RazonResistencia;
import ar.gob.inta.cl50.textos.Textos;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Exportación a Excel (ESPECIFICACION §10.2): una hoja con los datos y otra con los resultados,
 * en celdas NUMÉRICAS (no texto), para que se puedan seguir usando en cálculos.
 *
 * <p>Los límites no confiables (g ≥ 0,5) quedan vacíos con una nota, igual que en pantalla.
 */
public final class ExportadorExcel {

    private ExportadorExcel() {
    }

    private static String t(String clave, Object... p) {
        return Textos.texto(clave, p);
    }

    public static void exportar(AnalizadorEnsayo.Resultado r, Path destino) throws IOException {
        Ensayo e = r.ensayo();
        String sigla = ResumenClaro.sigla(e.datosGenerales());
        try (OutputStream os = Files.newOutputStream(destino)) {
            Workbook wb = new Workbook(os, "CL50", null);
            datos(wb.newWorksheet(t("excel.hojaDatos")), e);
            resultados(wb.newWorksheet(t("excel.hojaResultados")), r, sigla);
            detalle(wb.newWorksheet(t("excel.hojaDetalle")), r, sigla);
            wb.finish();
        }
    }

    private static void datos(Worksheet ws, Ensayo e) {
        String[] enc = {t("tabla.poblacion"), t("tabla.concentracionCorta"), t("tabla.n"), t("tabla.muertos"),
                t("tabla.mortalidad"), t("tabla.observacion")};
        encabezado(ws, 0, enc);
        int fila = 1;
        for (Poblacion p : e.poblaciones()) {
            for (Grupo g : p.grupos()) {
                ws.value(fila, 0, p.nombre());
                ws.value(fila, 1, g.dosis());
                ws.value(fila, 2, g.n());
                ws.value(fila, 3, g.r());
                ws.value(fila, 4, g.proporcion());
                ws.style(fila, 4).format("0.0%").set();
                if (g.observacion() != null) {
                    ws.value(fila, 5, g.observacion());
                }
                fila++;
            }
        }
        ws.width(0, 18);
        ws.width(5, 30);
    }

    private static void resultados(Worksheet ws, AnalizadorEnsayo.Resultado r, String sigla) {
        int fila = 0;
        ws.value(fila, 0, t("excel.generado", Version.VERSION));
        fila += 2;
        var niveles = r.ensayo().opciones().nivelesConfianza();
        String[] enc = new String[4 + 2 * niveles.size() + 6];
        int k = 0;
        enc[k++] = t("tabla.poblacion");
        enc[k++] = t("tabla.nivel");
        enc[k++] = t("tabla.valor");
        enc[k++] = r.ensayo().opciones().log10() ? t("excel.mLog10") : t("excel.m");
        for (double nc : niveles) {
            String pct = Formato.decimales(100 * nc, 0);
            enc[k++] = t("excel.inferior", pct);
            enc[k++] = t("excel.superior", pct);
        }
        enc[k++] = "a";
        enc[k++] = "b";
        enc[k++] = "C";
        enc[k++] = "χ²";
        enc[k++] = t("tabla.gl");
        enc[k] = "H";
        encabezado(ws, fila++, enc);
        for (var ro : r.poblaciones()) {
            if (!ro.ok()) {
                ws.value(fila, 0, ro.nombre());
                ws.value(fila, 1, Textos.de(ro.error()));
                fila++;
                continue;
            }
            ResultadoPoblacion res = ro.resultado();
            for (DosisLetal d : res.dosisLetales()) {
                int c = 0;
                ws.value(fila, c++, ro.nombre());
                ws.value(fila, c++, Textos.nivel(sigla, d.nivel().etiqueta()));
                numero(ws, fila, c++, d.valor());
                numero(ws, fila, c++, d.m());
                for (double nc : niveles) {
                    Limites l = d.limitesA(nc).orElse(null);
                    if (l != null && l.confiables()) {
                        numero(ws, fila, c++, l.inferior());
                        numero(ws, fila, c++, l.superior());
                    } else {
                        ws.value(fila, c++, TablasResultados.limites(l));
                        c++;
                    }
                }
                numero(ws, fila, c++, res.ajuste().a());
                numero(ws, fila, c++, res.ajuste().b());
                numero(ws, fila, c++, res.ajuste().c());
                numero(ws, fila, c++, res.bondad().chi2());
                ws.value(fila, c++, res.bondad().gl());
                numero(ws, fila, c, res.bondad().h());
                fila++;
            }
        }
        if (!r.diagnosticos().isEmpty()) {
            fila++;
            encabezado(ws, fila++, new String[]{t("tabla.poblacion"), t("tabla.nivel"), t("excel.clPoblacion"),
                    t("excel.clReferencia"), "RR", t("excel.rrInfH"), t("excel.rrSupH"), t("tabla.clasificacion")});
            for (var en : r.diagnosticos().entrySet()) {
                for (RazonResistencia rr : en.getValue().razones()) {
                    ws.value(fila, 0, en.getKey());
                    ws.value(fila, 1, "RR" + (rr.nivel().probit9() ? " " + Textos.texto("ui.nivelProbit9") : rr.nivel().etiqueta()));
                    numero(ws, fila, 2, rr.clPoblacion());
                    numero(ws, fila, 3, rr.clReferencia());
                    numero(ws, fila, 4, rr.rr());
                    if (rr.icCorregido() != null) {
                        numero(ws, fila, 5, rr.icCorregido().inferior());
                        numero(ws, fila, 6, rr.icCorregido().superior());
                    }
                    ws.value(fila, 7, Textos.de("clasificacion", en.getValue().clasificacion()));
                    fila++;
                }
            }
        }
        ws.width(0, 18);
    }

    /**
     * Hoja de detalle: advertencias por población (para que las CL de una población con, p. ej.,
     * pendiente no significativa no circulen como números limpios), parámetros con su EE,
     * pruebas de igualdad/paralelismo y razones de CL. Las mismas tablas que la pantalla y el PDF.
     */
    private static void detalle(Worksheet ws, AnalizadorEnsayo.Resultado r, String sigla) {
        int fila = 0;
        ws.value(fila, 0, t("excel.advertencias"));
        ws.style(fila, 0).bold().set();
        fila++;
        boolean alguna = false;
        for (var ro : r.poblaciones()) {
            if (!ro.ok()) {
                ws.value(fila, 0, ro.nombre());
                ws.value(fila++, 1, Textos.de(ro.error()));
                alguna = true;
                continue;
            }
            for (var a : ro.resultado().advertencias()) {
                ws.value(fila, 0, ro.nombre());
                ws.value(fila++, 1, Textos.de(a, sigla));
                alguna = true;
            }
        }
        if (r.errorReferencia() != null) {
            ws.value(fila++, 1, Textos.de(r.errorReferencia()));
            alguna = true;
        }
        if (!alguna) {
            ws.value(fila++, 1, t("excel.sinAdvertencias"));
        }
        for (var ro : r.poblaciones()) {
            if (ro.ok()) {
                fila++;
                ws.value(fila, 0, t("excel.parametros", ro.nombre()));
                ws.style(fila++, 0).bold().set();
                fila = tabla(ws, fila, TablasResultados.parametros(ro.resultado()));
            }
        }
        if (r.comparacion() != null) {
            fila++;
            fila = tabla(ws, fila, TablasResultados.pruebas(r));
        } else if (r.errorComparacion() != null) {
            fila++;
            ws.value(fila++, 0, Textos.de(r.errorComparacion()));
        }
        if (!r.razones().isEmpty()) {
            fila++;
            tabla(ws, fila, TablasResultados.razones(r.razones(), r.ensayo().poblaciones().getFirst().nombre(), sigla));
        }
        ws.width(0, 22);
        ws.width(1, 60);
    }

    /** Escribe una tabla de texto; devuelve la fila siguiente. */
    private static int tabla(Worksheet ws, int fila, TablasResultados.Tabla t) {
        encabezado(ws, fila++, t.encabezado());
        for (String[] f : t.filas()) {
            for (int c = 0; c < f.length; c++) {
                ws.value(fila, c, f[c]);
            }
            fila++;
        }
        return fila;
    }

    private static void numero(Worksheet ws, int fila, int col, double v) {
        if (Double.isFinite(v)) {
            ws.value(fila, col, v);
        }
    }

    private static void encabezado(Worksheet ws, int fila, String[] textos) {
        for (int i = 0; i < textos.length; i++) {
            ws.value(fila, i, textos[i]);
            ws.style(fila, i).bold().fillColor("E8EEF4").set();
        }
    }
}
