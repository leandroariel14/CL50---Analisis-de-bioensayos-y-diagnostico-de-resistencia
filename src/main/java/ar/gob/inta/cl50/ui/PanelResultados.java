package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.informe.ResumenClaro;
import ar.gob.inta.cl50.informe.TablasResultados;
import ar.gob.inta.cl50.informe.grafico.GraficoDosisRespuesta;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.motor.CodigoAdvertencia;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.textos.Textos;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;

/**
 * Panel derecho de resultados (ESPECIFICACION §4.4), de arriba abajo: resumen en lenguaje claro,
 * avisos de carga y advertencias, CL con límites, gráfico, parámetros, bondad de ajuste,
 * diagnóstico de resistencia y comparación entre poblaciones. Se actualiza solo.
 */
final class PanelResultados extends ScrollPane {

    private final VBox contenido = new VBox(10);
    private final VistaGrafico grafico = new VistaGrafico();

    /** Corrige el producto del ensayo (botón del aviso de producto casi igual). */
    private final java.util.function.Consumer<String> corregirProducto;

    PanelResultados(java.util.function.Consumer<String> corregirProducto) {
        this.corregirProducto = corregirProducto;
        contenido.setPadding(new Insets(12));
        contenido.getStyleClass().add("panel-resultados");
        setContent(contenido);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
    }

    VistaGrafico grafico() {
        return grafico;
    }

    /** Muestra la bienvenida (sin datos todavía). */
    void bienvenida(Node extra) {
        contenido.getChildren().setAll(titulo(Textos.texto("ui.bienvenidaTitulo")),
                parrafo(Textos.texto("ui.bienvenidaTexto"), "texto"), extra);
    }

    /**
     * Muestra los resultados.
     *
     * @param avisosCarga problemas de carga por población (celdas con error, filas incompletas…)
     */
    void mostrar(AnalizadorEnsayo.Resultado r, Map<String, List<String>> avisosCarga,
                 GraficoDosisRespuesta.Opciones opGrafico) {
        String sigla = ResumenClaro.sigla(r.ensayo().datosGenerales());
        List<Node> n = contenido.getChildren();
        n.clear();

        n.add(titulo(Textos.texto("ui.resumen")));
        for (String p : ResumenClaro.de(r)) {
            n.add(parrafo(p, "resumen"));
        }

        // Problemas de carga: un recuadro amarillo por población (la celda con error ya está marcada
        // en rojo en la tabla; aquí solo se recuerda que esa fila no entra en el análisis).
        for (var e : avisosCarga.entrySet()) {
            String lineas = e.getValue().stream().map(x -> "• " + x).collect(java.util.stream.Collectors.joining("\n"));
            n.add(parrafo(e.getKey() + "\n" + lineas, "advertencia"));
        }

        // Advertencias agrupadas por población y gravedad: un recuadro por grupo, una viñeta por
        // advertencia (si no, ocupan toda la pantalla y empujan la tabla de CL hacia abajo).
        for (var ro : r.poblaciones()) {
            if (!ro.ok()) {
                continue;
            }
            for (CodigoAdvertencia.Gravedad gr : List.of(CodigoAdvertencia.Gravedad.GRAVE, CodigoAdvertencia.Gravedad.AVISO,
                    CodigoAdvertencia.Gravedad.INFO)) {
                List<String> lineas = ro.resultado().advertencias().stream()
                        .filter(a -> a.codigo().gravedad() == gr).map(a -> "• " + Textos.de(a, sigla)).toList();
                if (lineas.isEmpty()) {
                    continue;
                }
                String clase = switch (gr) {
                    case GRAVE -> "advertencia-grave";
                    case AVISO -> "advertencia";
                    case INFO -> "advertencia-info";
                };
                String cabecera = r.poblaciones().size() > 1 ? ro.nombre() + "\n" : "";
                n.add(parrafo(cabecera + String.join("\n", lineas), clase));
            }
        }

        n.add(titulo(Textos.texto("ui.dosisLetales", sigla)));
        for (var ro : r.poblaciones()) {
            if (ro.ok()) {
                if (r.poblaciones().size() > 1) {
                    n.add(subtitulo(ro.nombre()));
                }
                n.add(tabla(TablasResultados.dosisLetales(ro.resultado(), sigla)));
            }
        }

        n.add(grafico);
        grafico.mostrar(r, opGrafico);

        if (r.ensayo().referencia() != null) {
            n.add(titulo(Textos.texto("ui.resistencia")));
            n.add(parrafo(Textos.texto("pdf.referencia", r.ensayo().referencia().nombre(), ""), "texto"));
            if (r.errorReferencia() != null) {
                n.add(parrafo(Textos.de(r.errorReferencia()), "advertencia-grave"));
                String pe = r.ensayo().datosGenerales() == null ? null : r.ensayo().datosGenerales().producto();
                String pr = r.ensayo().referencia().producto();
                if (Parecidos.casiIguales(pe, pr)) {
                    // Casi seguro un error de tipeo: se ofrece corregirlo, pero no se compara
                    // por su cuenta (mezclar productos es lo que este control evita).
                    javafx.scene.control.Button corregir = new javafx.scene.control.Button(
                            Textos.texto("ui.productoCorregir", pr.strip()));
                    corregir.setOnAction(ev -> corregirProducto.accept(pr.strip()));
                    javafx.scene.layout.VBox caja = new javafx.scene.layout.VBox(6,
                            parrafo(Textos.texto("ui.productoParecido", pe.strip(), pr.strip()), "advertencia"), corregir);
                    n.add(caja);
                }
            } else if (r.diagnosticoSinLog10()) {
                n.add(parrafo(Textos.texto("ui.resistenciaRequiereLog10"), "advertencia"));
            } else if (!r.diagnosticos().isEmpty()) {
                n.add(tabla(TablasResultados.resistencia(r.diagnosticos(), sigla)));
            }
        }

        if (r.comparacion() != null || r.errorComparacion() != null || !r.razones().isEmpty()) {
            n.add(titulo(Textos.texto("ui.comparacion")));
            if (r.comparacion() != null) {
                n.add(tabla(TablasResultados.pruebas(r)));
            } else if (r.errorComparacion() != null) {
                n.add(parrafo(Textos.de(r.errorComparacion()), "advertencia"));
            }
            if (!r.razones().isEmpty()) {
                n.add(tabla(TablasResultados.razones(r.razones(), r.ensayo().poblaciones().getFirst().nombre(), sigla)));
            }
        }

        for (var ro : r.poblaciones()) {
            if (ro.ok()) {
                n.add(detalle(ro.resultado(), r.poblaciones().size() > 1));
            }
        }
    }

    /** Parámetros, covarianzas y bondad de ajuste, en un panel plegable. */
    private Node detalle(ResultadoPoblacion res, boolean conNombre) {
        VBox v = new VBox(6, tabla(TablasResultados.parametros(res)),
                parrafo(Textos.texto("pdf.covarianzas"), "texto"), tabla(TablasResultados.covarianzas(res)),
                tabla(TablasResultados.bondad(res)), parrafo(TablasResultados.lineaChi2(res), "texto"));
        String t = Textos.texto("ui.detalleAjuste") + (conNombre ? " — " + res.nombre() : "");
        TitledPane tp = new TitledPane(t, v);
        // Si el ajuste es malo conviene ver los residuos: se muestra abierto.
        tp.setExpanded(res.tieneAdvertencia(CodigoAdvertencia.AJUSTE_DEFICIENTE)
                || res.tieneAdvertencia(CodigoAdvertencia.RESIDUO_ALTO));
        return tp;
    }

    // ------------------------------------------------------------------ ayudantes

    static Label titulo(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("titulo-seccion");
        return l;
    }

    private static Label subtitulo(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("subtitulo");
        return l;
    }

    static Label parrafo(String t, String clase) {
        Label l = new Label(t);
        l.setWrapText(true);
        l.setMaxWidth(Double.MAX_VALUE);
        l.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE); // que el texto largo baje de renglón
        l.getStyleClass().add(clase);
        return l;
    }

    /** Tabla de solo lectura (GridPane: liviana y se puede seleccionar con el mouse). */
    static Node tabla(TablasResultados.Tabla t) {
        GridPane g = new GridPane();
        g.getStyleClass().add("tabla-resultados");
        for (int c = 0; c < t.encabezado().length; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 * t.anchos()[c] / suma(t.anchos()));
            cc.setHalignment(t.numericas()[c] ? HPos.RIGHT : HPos.LEFT);
            cc.setHgrow(Priority.ALWAYS);
            g.getColumnConstraints().add(cc);
            Label l = celda(t.encabezado()[c], "celda-encabezado", t.numericas()[c]);
            l.setWrapText(true); // encabezados largos en dos renglones, no cortados
            l.setMaxHeight(Double.MAX_VALUE);
            g.add(l, c, 0);
        }
        for (int f = 0; f < t.filas().size(); f++) {
            String[] fila = t.filas().get(f);
            for (int c = 0; c < t.encabezado().length; c++) {
                g.add(celda(c < fila.length ? fila[c] : "", f % 2 == 0 ? "celda" : "celda-alterna", t.numericas()[c]),
                        c, f + 1);
            }
        }
        return g;
    }

    private static Label celda(String s, String clase, boolean derecha) {
        Label l = new Label(s == null ? "" : s);
        l.getStyleClass().add(clase);
        l.setMaxWidth(Double.MAX_VALUE);
        l.setAlignment(derecha ? javafx.geometry.Pos.CENTER_RIGHT : javafx.geometry.Pos.CENTER_LEFT);
        return l;
    }

    private static float suma(float[] a) {
        float s = 0;
        for (float x : a) {
            s += x;
        }
        return s;
    }
}
