package ar.gob.inta.cl50.informe.pdf;

import ar.gob.inta.cl50.Version;
import ar.gob.inta.cl50.datos.DatosGenerales;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.informe.ResumenClaro;
import ar.gob.inta.cl50.informe.TablasResultados;
import ar.gob.inta.cl50.informe.grafico.GraficoDosisRespuesta;
import ar.gob.inta.cl50.motor.Advertencia;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.persistencia.ArchivoEnsayo;
import ar.gob.inta.cl50.textos.Textos;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Informe PDF del ensayo (ESPECIFICACION §10.1). A4, español, coma decimal. El orden de las
 * secciones es el de la especificación; la tabla de datos usada se incluye SIEMPRE.
 *
 * <p>El PDF es el registro inmutable de lo informado: lleva la versión de CL50 y la huella de los
 * datos en el pie de cada página.
 */
public final class InformePdf {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final float ALTO_GRAFICO = 300f;

    private InformePdf() {
    }

    private static String t(String clave, Object... p) {
        return Textos.texto(clave, p);
    }

    /** Título de sección con el número siguiente. */
    private static void seccion(EscritorPdf w, int[] n, String titulo) throws IOException {
        w.subtitulo((++n[0]) + ". " + titulo);
    }

    /** Genera el informe en {@code destino}. */
    public static void generar(AnalizadorEnsayo.Resultado r, GraficoDosisRespuesta.Opciones opGrafico, Path destino)
            throws IOException {
        Ensayo e = r.ensayo();
        DatosGenerales dg = e.datosGenerales();
        String sigla = ResumenClaro.sigla(dg);
        String unidad = ResumenClaro.unidad(dg);
        try (EscritorPdf w = new EscritorPdf()) {
            encabezado(w, e, dg);
            // Las secciones se numeran al escribirlas: si una no corresponde (sin referencia, una
            // sola población) las siguientes no saltan de número.
            int[] n = {0};

            seccion(w, n, t("pdf.resumen"));
            for (String p : ResumenClaro.de(r)) {
                w.parrafo(p);
            }
            for (var ro : r.poblaciones()) {
                if (ro.ok() && !ro.resultado().advertencias().isEmpty()) {
                    w.parrafo(t("pdf.advertencias") + " — " + ro.nombre(), w.fuentes.negrita, EscritorPdf.TAM_NORMAL,
                            0x8A4B00);
                    for (Advertencia a : ro.resultado().advertencias()) {
                        w.parrafo("• " + Textos.de(a, sigla));
                    }
                }
            }

            seccion(w, n, t("pdf.datos"));
            for (int i = 0; i < e.poblaciones().size(); i++) {
                w.parrafo(t("pdf.poblacion", e.poblaciones().get(i).nombre()), w.fuentes.negrita,
                        EscritorPdf.TAM_NORMAL, 0x000000);
                tabla(w, TablasResultados.datos(e.poblaciones().get(i), unidad));
            }

            seccion(w, n, t("pdf.dosisLetales", sigla));
            for (var ro : r.poblaciones()) {
                w.parrafo(t("pdf.poblacion", ro.nombre()) + (unidad.isEmpty() ? "" : " (" + unidad + ")"),
                        w.fuentes.negrita, EscritorPdf.TAM_NORMAL, 0x000000);
                if (ro.ok()) {
                    tabla(w, TablasResultados.dosisLetales(ro.resultado(), sigla));
                } else {
                    w.parrafo(t("pdf.noCalculada", Textos.de(ro.error())));
                }
            }

            w.asegurar(ALTO_GRAFICO + 45); // que el título no quede solo al pie de la página
            seccion(w, n, t("pdf.grafico"));
            w.grafico(ALTO_GRAFICO, (lienzo, tam) -> GraficoDosisRespuesta.dibujar(lienzo, r, tam[0], tam[1], opGrafico));

            seccion(w, n, t("pdf.ajuste"));
            for (var ro : r.poblaciones()) {
                if (!ro.ok()) {
                    continue;
                }
                ResultadoPoblacion res = ro.resultado();
                w.parrafo(t("pdf.poblacion", ro.nombre()), w.fuentes.negrita, EscritorPdf.TAM_NORMAL, 0x000000);
                tabla(w, TablasResultados.parametros(res));
                w.parrafo(t("pdf.covarianzas"));
                tabla(w, TablasResultados.covarianzas(res));
                tabla(w, TablasResultados.bondad(res));
                w.parrafo(TablasResultados.lineaChi2(res));
            }

            if (e.referencia() != null) {
                seccion(w, n, t("pdf.resistencia"));
                String cita = e.referencia().publicados() != null && e.referencia().publicados().cita() != null
                        && !e.referencia().publicados().cita().isBlank()
                        ? " — " + e.referencia().publicados().cita() : "";
                w.parrafo(t("pdf.referencia", e.referencia().nombre(), cita));
                if (r.errorReferencia() != null) {
                    w.parrafo(Textos.de(r.errorReferencia()));
                } else if (r.diagnosticoSinLog10()) {
                    w.parrafo(t("ui.resistenciaRequiereLog10"));
                } else if (!r.diagnosticos().isEmpty()) {
                    tabla(w, TablasResultados.resistencia(r.diagnosticos(), sigla));
                }
            }

            if (r.comparacion() != null || r.errorComparacion() != null || !r.razones().isEmpty()) {
                seccion(w, n, t("pdf.comparacion"));
                if (r.comparacion() != null) {
                    tabla(w, TablasResultados.pruebas(r));
                } else if (r.errorComparacion() != null) {
                    w.parrafo(Textos.de(r.errorComparacion()));
                }
                if (!r.razones().isEmpty()) {
                    tabla(w, TablasResultados.razones(r.razones(), e.poblaciones().getFirst().nombre(), sigla));
                }
            }

            seccion(w, n, t("pdf.metodos"));
            OpcionesAnalisis op = e.opciones();
            w.parrafo(t("pdf.metodosTexto", op.modelo().name().toLowerCase(Textos.LOCALE),
                    op.log10() ? t("pdf.log10") : "", Textos.de("respuestaNatural", op.respuestaNatural()),
                    Textos.de("heterogeneidad", op.heterogeneidad()), Textos.de("replicas", op.replicas()))
                    // El diagnóstico solo se menciona si hubo referencia.
                    + (e.referencia() == null ? ""
                    : r.diagnosticos().values().stream().anyMatch(d -> d.soloPorRr())
                    ? " " + t("pdf.metodosDiagnosticoSoloRr")
                    : " " + t("pdf.metodosDiagnostico", Textos.de("criterio", e.criterio())))
                    + " " + t("pdf.metodosVerificacion"));
            w.parrafo(t("pdf.referencias"));

            w.pie(t("pdf.pie", Version.VERSION, ArchivoEnsayo.huella(e, Version.VERSION)));
            w.guardar(destino);
        }
    }

    private static void encabezado(EscritorPdf w, Ensayo e, DatosGenerales dg) throws IOException {
        w.parrafo(t("pdf.encabezado"), w.fuentes.negrita, 10, 0x1F3B5A);
        w.titulo(dg != null && dg.titulo() != null && !dg.titulo().isBlank() ? dg.titulo() : t("ui.sinTitulo"));
        if (dg != null) {
            StringBuilder sb = new StringBuilder();
            agregar(sb, t("campo.producto"), dg.producto());
            agregar(sb, t("campo.fecha"), dg.fecha() == null ? null : dg.fecha().format(FECHA));
            agregar(sb, t("campo.investigador"), dg.investigador());
            agregar(sb, t("campo.poblacionOrigen"), dg.poblacionOrigen());
            dg.camposAdicionales().forEach((k, v) -> agregar(sb, k, v));
            if (!sb.isEmpty()) {
                w.parrafo(sb.toString());
            }
            if (dg.observaciones() != null && !dg.observaciones().isBlank()) {
                w.parrafo(t("campo.observaciones") + ": " + dg.observaciones());
            }
        }
        w.parrafo(t("pdf.generado", LocalDateTime.now().format(FECHA_HORA), Version.VERSION), w.fuentes.normal, 8,
                0x555555);
    }

    private static void agregar(StringBuilder sb, String nombre, String valor) {
        if (valor != null && !valor.isBlank()) {
            if (!sb.isEmpty()) {
                sb.append("   ·   ");
            }
            sb.append(nombre).append(": ").append(valor);
        }
    }

    private static void tabla(EscritorPdf w, TablasResultados.Tabla t) throws IOException {
        w.tabla(t.encabezado(), t.filas(), t.anchos(), t.numericas());
    }
}
