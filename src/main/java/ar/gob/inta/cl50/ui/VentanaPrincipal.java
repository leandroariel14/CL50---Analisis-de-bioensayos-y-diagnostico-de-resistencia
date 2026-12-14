package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.Version;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.LectorNumeros;
import ar.gob.inta.cl50.datos.ModoReplicas;
import ar.gob.inta.cl50.datos.ResumenResultados;
import ar.gob.inta.cl50.informe.ExportadorExcel;
import ar.gob.inta.cl50.informe.pdf.InformePdf;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.persistencia.ArchivoEnsayo;
import ar.gob.inta.cl50.persistencia.CarpetaDatos;
import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.ui.modelo.EnsayoEditable;
import ar.gob.inta.cl50.ui.modelo.FilaEditable;
import ar.gob.inta.cl50.ui.modelo.PoblacionEditable;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.HostServices;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Ventana principal (ESPECIFICACION §4): a la izquierda los datos del ensayo (datos generales,
 * una pestaña por población, referencia y opciones); a la derecha los resultados, que se
 * recalculan solos ~300 ms después de dejar de escribir.
 */
public final class VentanaPrincipal {

    /** Retardo del recálculo (§4.3): no mostrar errores mientras se escribe. */
    private static final Duration RETARDO_RECALCULO = Duration.millis(300);
    /** Cada cuánto se hace el autoguardado de respaldo (§5.3). */
    private static final Duration INTERVALO_AUTOGUARDADO = Duration.minutes(2);

    private final Stage ventana;
    private final HostServices servicios;
    private final Preferencias preferencias = new Preferencias();
    private final BorderPane raiz = new BorderPane();
    private final PanelResultados resultados = new PanelResultados(p -> this.ensayo.producto.set(p));
    private final PauseTransition pausa = new PauseTransition(RETARDO_RECALCULO);
    private final Map<PoblacionEditable, TablaDatos> tablas = new HashMap<>();

    private EnsayoEditable ensayo;
    private PanelOpciones opciones;
    private Path archivo;
    private boolean modificado;
    private AnalizadorEnsayo.Resultado ultimo;

    public VentanaPrincipal(Stage ventana, HostServices servicios) {
        this.ventana = ventana;
        this.servicios = servicios;
        pausa.setOnFinished(e -> recalcular());
        // Corregir el nombre de un producto también corrige la copia de la referencia del ensayo
        // abierto (si no, quedaría "producto distinto" sin que el usuario sepa por qué).
        SelectorProducto.alRenombrar((viejo, nuevo) -> {
            var r = ensayo == null ? null : ensayo.referencia.get();
            if (r != null && r.producto() != null && r.producto().strip().equalsIgnoreCase(viejo)) {
                ensayo.referencia.set(new ar.gob.inta.cl50.datos.ReferenciaResistencia(r.nombre(), nuevo,
                        r.unidad(), r.tipo(), r.datos(), r.publicados()));
            }
        });
        raiz.setTop(new VBox(menu(), barraBotones()));
        Scene escena = new Scene(raiz, 1280, 820);
        escena.getStylesheets().add(AplicacionCL50.estilos());
        ventana.setScene(escena);
        ventana.setOnCloseRequest(e -> {
            try {
                if (!puedeDescartar()) {
                    e.consume();
                } else {
                    borrarAutoguardado();
                }
            } catch (RuntimeException ex) {
                // Ante un error inesperado, NO cerrar sin preguntar: el usuario puede guardar.
                e.consume();
                Dialogos.error(ventana, Textos.texto("ui.errorInesperado"), ex);
            }
        });
        Timeline auto = new Timeline(new KeyFrame(INTERVALO_AUTOGUARDADO, e -> autoguardar()));
        auto.setCycleCount(Timeline.INDEFINITE);
        auto.play();
        usar(new EnsayoEditable(), null);
    }

    /** Muestra la ventana; devuelve {@code true} si se recuperó un respaldo. */
    public boolean mostrar() {
        ventana.show();
        return ofrecerRecuperacion();
    }

    /** Abre un ensayo sin preguntar (para abrir desde la línea de comandos o en pruebas). */
    public void abrirArchivo(Path p) {
        cargarDesde(p, p);
    }

    // ------------------------------------------------------------------ armado

    private void usar(EnsayoEditable nuevo, Path desde) {
        ensayo = nuevo;
        archivo = desde;
        tablas.clear();
        opciones = new PanelOpciones(ensayo);
        opciones.opcionesGrafico.addListener(o -> recalcular());

        TabPane pestanas = new TabPane();
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        pestanas.setPrefHeight(360);
        pestanas.setMinHeight(360); // que siempre se vean ~9 filas, aunque la pantalla sea chica
        VBox.setVgrow(pestanas, Priority.ALWAYS);
        Runnable rehacerPestanas = () -> {
            int sel = pestanas.getSelectionModel().getSelectedIndex();
            pestanas.getTabs().setAll(ensayo.poblaciones.stream().map(this::pestana).toList());
            if (sel >= 0 && sel < pestanas.getTabs().size()) {
                pestanas.getSelectionModel().select(sel);
            }
        };
        ensayo.poblaciones.addListener((ListChangeListener<PoblacionEditable>) c -> {
            boolean estructura = false;
            while (c.next()) {
                estructura |= c.wasAdded() || c.wasRemoved() || c.wasPermutated();
            }
            if (estructura) {
                rehacerPestanas.run();
                pestanas.getSelectionModel().selectLast();
            }
        });
        rehacerPestanas.run();

        Button agregar = new Button(Textos.texto("ui.agregarPoblacion"));
        agregar.setOnAction(e -> ensayo.poblaciones.add(new PoblacionEditable(ensayo.nombreNuevaPoblacion())));
        Label datos = PanelResultados.titulo(Textos.texto("ui.datos"));
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox cabeceraDatos = new HBox(8, datos, espacio, agregar);
        cabeceraDatos.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox izquierda = new VBox(10,
                PanelResultados.titulo(Textos.texto("ui.datosGenerales")),
                new PanelDatosGenerales(ensayo),
                cabeceraDatos, PanelResultados.parrafo(Textos.texto("ui.ayudaTabla"), "nota"), pestanas,
                new PanelReferencia(ensayo), opciones);
        izquierda.setPadding(new Insets(12));
        ScrollPane spIzq = new ScrollPane(izquierda);
        spIzq.setFitToWidth(true);
        spIzq.setFitToHeight(true);

        SplitPane split = new SplitPane(spIzq, resultados);
        split.setOrientation(Orientation.HORIZONTAL);
        split.setDividerPositions(0.46);
        raiz.setCenter(split);

        ensayo.alCambiar(() -> {
            if (!modificado) {
                modificado = true;
                actualizarTitulo();
            }
            pausa.playFromStart();
        });
        modificado = false;
        actualizarTitulo();
        recalcular();
    }

    private Tab pestana(PoblacionEditable p) {
        TablaDatos tabla = tablas.computeIfAbsent(p, TablaDatos::new);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        TextField nombre = new TextField();
        nombre.textProperty().bindBidirectional(p.nombreProperty());
        nombre.setPrefColumnCount(18);
        Button duplicar = new Button(Textos.texto("ui.duplicarPoblacion"));
        duplicar.setOnAction(e -> {
            PoblacionEditable copia = p.soloConcentraciones();
            copia.nombreProperty().set(ensayo.nombreNuevaPoblacion());
            ensayo.poblaciones.add(copia);
        });
        Button eliminar = new Button(Textos.texto("ui.eliminarPoblacion"));
        eliminar.setDisable(ensayo.poblaciones.size() <= 1);
        eliminar.setOnAction(e -> {
            if (Dialogos.confirmar(ventana, Textos.texto("ui.confirmarEliminarPoblacion", p.nombre()))) {
                ensayo.poblaciones.remove(p);
            }
        });
        int indice = ensayo.poblaciones.indexOf(p);
        Label base = new Label(indice == 0 && ensayo.poblaciones.size() > 1 ? Textos.texto("ui.esBase") : "");
        base.getStyleClass().add("nota");
        Label etNombre = new Label(Textos.texto("ui.nombre"));
        for (Region r : new Region[]{etNombre, duplicar, eliminar, base}) {
            r.setMinWidth(Region.USE_PREF_SIZE);
        }
        HBox.setHgrow(nombre, Priority.ALWAYS);
        HBox cab = new HBox(6, etNombre, nombre, duplicar, eliminar, base);
        cab.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox v = new VBox(6, cab, tabla);
        v.setPadding(new Insets(6, 0, 0, 0));
        Tab t = new Tab();
        t.textProperty().bind(p.nombreProperty());
        t.setContent(v);
        return t;
    }

    // ------------------------------------------------------------------ recálculo

    private void recalcular() {
        tablas.values().forEach(TablaDatos::refrescar);
        ultimo = null;
        try {
            Ensayo e = ensayo.aEnsayo(null);
            boolean hayDatos = e.poblaciones().stream().anyMatch(p -> !p.grupos().isEmpty());
            if (!hayDatos) {
                // Sin filas válidas: bienvenida, pero con los problemas de carga a la vista.
                VBox extra = new VBox(8);
                avisosCarga().forEach((pob, lista) -> extra.getChildren().add(PanelResultados.parrafo(
                        pob + "\n" + String.join("\n", lista.stream().map(x -> "• " + x).toList()), "advertencia")));
                extra.getChildren().add(recientes());
                resultados.bienvenida(extra);
                return;
            }
            ultimo = new AnalizadorEnsayo().analizar(e);
            resultados.mostrar(ultimo, avisosCarga(), opciones.opcionesGrafico.get());
        } catch (RuntimeException ex) {
            // Nunca dejar a la vista resultados viejos sin avisar (revisión de la fase 3).
            ultimo = null;
            resultados.bienvenida(PanelResultados.parrafo(Textos.texto("ui.errorCalculo", String.valueOf(ex)),
                    "advertencia-grave"));
        }
    }

    /**
     * Confirma lo que se esté escribiendo en una celda y recalcula ya, sin esperar el retardo:
     * lo que se guarda o se informa es exactamente lo que se ve (revisión de la fase 3, G2).
     *
     * @return el resultado vigente (puede ser {@code null} si no hay datos)
     */
    private AnalizadorEnsayo.Resultado sincronizar() {
        tablas.values().forEach(TablaDatos::confirmarEdicion);
        pausa.stop();
        recalcular();
        return ultimo;
    }

    /**
     * Lo que impide generar un informe: filas que no entran en el análisis, nombres de población
     * vacíos o repetidos y datos generales obligatorios (§8.1: un error de carga impide calcular;
     * así el informe nunca sale sin una dosis que se tipeó, como pasaba con el software de referencia).
     */
    private List<String> impedimentosInforme() {
        List<String> lista = new ArrayList<>();
        if (ensayo.titulo.get().isBlank()) {
            lista.add(Textos.texto("ui.faltaCampo", Textos.texto("campo.titulo")));
        }
        if (ensayo.producto.get() == null || ensayo.producto.get().isBlank()) {
            lista.add(Textos.texto("ui.faltaCampo", Textos.texto("campo.producto")));
        }
        if (ensayo.unidad.get() == null || ensayo.unidad.get().isBlank()) {
            lista.add(Textos.texto("ui.faltaCampo", Textos.texto("campo.unidad")));
        }
        avisosNombres().forEach(lista::add);
        for (PoblacionEditable p : ensayo.poblaciones) {
            for (var pc : p.problemas()) {
                lista.add(p.nombre() + ", " + Textos.texto("ui.problemaFila", pc.fila(), Textos.texto(pc.clave())));
            }
        }
        return lista;
    }

    /** Nombres de población vacíos o repetidos (los resultados se identifican por nombre). */
    private List<String> avisosNombres() {
        List<String> lista = new ArrayList<>();
        List<String> vistos = new ArrayList<>();
        for (int i = 0; i < ensayo.poblaciones.size(); i++) {
            String n = ensayo.poblaciones.get(i).nombre() == null ? "" : ensayo.poblaciones.get(i).nombre().strip();
            if (n.isEmpty()) {
                lista.add(Textos.texto("ui.nombreVacio", i + 1));
            } else if (vistos.contains(n.toLowerCase(java.util.Locale.ROOT))) {
                lista.add(Textos.texto("ui.nombreRepetido", n));
            }
            vistos.add(n.toLowerCase(java.util.Locale.ROOT));
        }
        return lista;
    }

    /** Sincroniza y verifica que se pueda informar; si no, explica por qué. */
    private AnalizadorEnsayo.Resultado listoParaInforme() {
        AnalizadorEnsayo.Resultado r = sincronizar();
        List<String> imp = impedimentosInforme();
        if (!imp.isEmpty()) {
            Dialogos.info(ventana, Textos.texto("ui.noSePuedeInformar", String.join("\n", imp)));
            return null;
        }
        if (r == null) {
            Dialogos.info(ventana, Textos.texto("ui.sinResultados"));
        }
        return r;
    }

    /** Problemas de carga por población, en texto (§4.3, §8.2). */
    private Map<String, List<String>> avisosCarga() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        List<String> nombres = avisosNombres();
        if (!nombres.isEmpty()) {
            m.put(Textos.texto("ui.poblaciones"), nombres);
        }
        boolean separadas = ensayo.opciones.get().replicas() == ModoReplicas.SEPARADAS;
        for (PoblacionEditable p : ensayo.poblaciones) {
            List<String> lista = new ArrayList<>();
            for (PoblacionEditable.ProblemaCarga pc : p.problemas()) {
                lista.add(Textos.texto("ui.problemaFila", pc.fila(), Textos.texto(pc.clave())));
            }
            // Concentraciones repetidas: ¿réplica o error de tipeo? (§8.2)
            List<Double> vistas = new ArrayList<>();
            List<String> repetidas = new ArrayList<>();
            for (FilaEditable f : p.filas()) {
                var c = LectorNumeros.decimal(f.concentracionProperty().get());
                if (c.isPresent() && c.getAsDouble() > 0 && f.validacion().grupo().isPresent()) {
                    if (vistas.contains(c.getAsDouble()) && !repetidas.contains(f.concentracionProperty().get())) {
                        repetidas.add(f.concentracionProperty().get().strip());
                    }
                    vistas.add(c.getAsDouble());
                }
            }
            if (!repetidas.isEmpty()) {
                lista.add(Textos.texto(separadas ? "ui.repetidasSeparadas" : "ui.repetidasSumadas",
                        String.join("; ", repetidas)));
            }
            if (!lista.isEmpty()) {
                String clave = p.nombre().isBlank() ? "?" : p.nombre();
                while (m.containsKey(clave)) {
                    clave += " ";
                }
                m.put(clave, lista);
            }
        }
        return m;
    }

    private Node recientes() {
        VBox v = new VBox(4);
        List<Path> lista = preferencias.recientes();
        if (!lista.isEmpty()) {
            v.getChildren().add(PanelResultados.titulo(Textos.texto("ui.recientes")));
            for (Path p : lista) {
                Hyperlink h = new Hyperlink(p.getFileName() + "   —   " + p.getParent());
                h.setOnAction(e -> abrir(p));
                v.getChildren().add(h);
            }
        }
        return v;
    }

    // ------------------------------------------------------------------ menú

    private MenuBar menu() {
        Menu archivoM = new Menu(Textos.texto("ui.menuArchivo"));
        MenuItem nuevo = item("ui.nuevo", "Shortcut+N", this::nuevo);
        MenuItem abrir = item("ui.abrir", "Shortcut+O", this::abrirDialogo);
        Menu recientesM = new Menu(Textos.texto("ui.recientes"));
        archivoM.setOnShowing(e -> {
            recientesM.getItems().clear();
            for (Path p : preferencias.recientes()) {
                MenuItem mi = new MenuItem(p.getFileName().toString());
                mi.setOnAction(ev -> abrir(p));
                recientesM.getItems().add(mi);
            }
            recientesM.setDisable(recientesM.getItems().isEmpty());
        });
        MenuItem guardar = item("ui.guardar", "Shortcut+S", () -> guardar(false));
        MenuItem guardarComo = item("ui.guardarComo", "Shortcut+Shift+S", () -> guardar(true));
        MenuItem duplicar = item("ui.duplicarEnsayo", null, this::duplicarEnsayo);
        MenuItem pdf = item("ui.generarPdf", "Shortcut+P", this::generarPdf);
        MenuItem excel = item("ui.exportarExcel", null, this::exportarExcel);
        MenuItem png = item("ui.exportarPng", null, this::exportarPng);
        MenuItem salir = item("ui.salir", null, () -> {
            if (puedeDescartar()) {
                borrarAutoguardado();
                ventana.close();
            }
        });
        archivoM.getItems().addAll(nuevo, abrir, recientesM, new SeparatorMenuItem(), guardar, guardarComo, duplicar,
                new SeparatorMenuItem(), pdf, excel, png, new SeparatorMenuItem(), salir);

        Menu ayuda = new Menu(Textos.texto("ui.menuAyuda"));
        ayuda.getItems().add(item("ui.acercaDe", null, () -> Dialogos.info(ventana,
                Textos.texto("ui.acercaDeTexto", Version.VERSION))));
        return new MenuBar(archivoM, ayuda);
    }

    /**
     * Botones a la vista para lo que más se usa: el laboratorista no tiene por qué saber que el
     * informe está en el menú Archivo. El menú queda igual (con los atajos de teclado). Si falta
     * algo para el informe, el botón no se desactiva: al tocarlo, dice qué falta (más claro que un
     * botón gris sin explicación).
     */
    private HBox barraBotones() {
        Button pdf = boton("ui.botonPdf", "ui.botonPdfAyuda", this::generarPdf);
        pdf.getStyleClass().add("boton-principal");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox barra = new HBox(8,
                boton("ui.nuevo", "ui.botonNuevoAyuda", this::nuevo),
                boton("ui.abrir", "ui.botonAbrirAyuda", this::abrirDialogo),
                boton("ui.guardar", "ui.botonGuardarAyuda", () -> guardar(false)),
                espacio,
                pdf,
                boton("ui.exportarExcel", "ui.botonExcelAyuda", this::exportarExcel),
                boton("ui.botonPng", "ui.botonPngAyuda", this::exportarPng));
        barra.getStyleClass().add("barra-botones");
        return barra;
    }

    private static Button boton(String clave, String ayuda, Runnable accion) {
        Button b = new Button(Textos.texto(clave).replace("…", ""));
        b.setTooltip(new javafx.scene.control.Tooltip(Textos.texto(ayuda)));
        b.setOnAction(e -> accion.run());
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    private static MenuItem item(String clave, String atajo, Runnable accion) {
        MenuItem mi = new MenuItem(Textos.texto(clave));
        if (atajo != null) {
            mi.setAccelerator(KeyCombination.valueOf(atajo));
        }
        mi.setOnAction(e -> accion.run());
        return mi;
    }

    // ------------------------------------------------------------------ archivo

    private void nuevo() {
        if (puedeDescartar()) {
            usar(new EnsayoEditable(), null);
        }
    }

    private void abrirDialogo() {
        if (!puedeDescartar()) {
            return;
        }
        FileChooser fc = selector(Textos.texto("ui.filtroEnsayo"), "*" + ArchivoEnsayo.EXTENSION);
        File f = fc.showOpenDialog(ventana);
        if (f != null) {
            cargarDesde(f.toPath(), f.toPath());
        }
    }

    private void abrir(Path p) {
        if (puedeDescartar()) {
            cargarDesde(p, p);
        }
    }

    /**
     * Abre un ensayo. Si se guardó con otra versión de CL50 y los resultados cambian, avisa
     * (§5.3): "los resultados difieren de los informados con la vX".
     */
    private boolean cargarDesde(Path origen, Path comoArchivo) {
        try {
            Ensayo e = ArchivoEnsayo.leer(origen);
            EnsayoEditable ed = new EnsayoEditable();
            ed.cargar(e);
            usar(ed, comoArchivo);
            if (comoArchivo != null) {
                preferencias.agregarReciente(comoArchivo);
                preferencias.ultimaCarpeta(comoArchivo.getParent());
            }
            avisarSiCambiaron(e);
            return true;
        } catch (IOException ex) {
            Dialogos.error(ventana, Textos.texto("ui.errorAbrir"), ex);
            return false;
        }
    }

    private void avisarSiCambiaron(Ensayo e) {
        ResumenResultados viejo = e.resumen();
        if (viejo == null || ultimo == null || Version.VERSION.equals(viejo.versionMotor())) {
            return;
        }
        ResumenResultados nuevo = ultimo.resumen(Version.VERSION);
        if (!nuevo.coincideCon(viejo)) {
            Dialogos.info(ventana, Textos.texto("ui.resultadosDifieren", viejo.versionMotor(), Version.VERSION));
        }
    }

    /** Guarda; devuelve {@code false} si el usuario canceló o hubo error. */
    private boolean guardar(boolean pedirNombre) {
        // Las filas incompletas o con error también se guardan (borrador, D-025): nada se pierde.
        AnalizadorEnsayo.Resultado r = sincronizar();
        Path destino = archivo;
        if (destino == null || pedirNombre) {
            FileChooser fc = selector(Textos.texto("ui.filtroEnsayo"), "*" + ArchivoEnsayo.EXTENSION);
            fc.setInitialFileName(nombreSugerido() + ArchivoEnsayo.EXTENSION);
            File f = fc.showSaveDialog(ventana);
            if (f == null) {
                return false;
            }
            destino = f.toPath();
            if (!destino.toString().toLowerCase().endsWith(ArchivoEnsayo.EXTENSION)) {
                destino = Path.of(destino + ArchivoEnsayo.EXTENSION);
            }
        }
        try {
            ResumenResultados resumen = r == null ? null : r.resumen(Version.VERSION);
            ArchivoEnsayo.guardar(ensayo.aEnsayo(resumen), destino);
            archivo = destino;
            modificado = false;
            actualizarTitulo();
            preferencias.agregarReciente(destino);
            preferencias.ultimaCarpeta(destino.getParent());
            borrarAutoguardado();
            return true;
        } catch (IOException ex) {
            Dialogos.error(ventana, Textos.texto("ui.errorGuardar"), ex);
            return false;
        }
    }

    /** "Duplicar ensayo" (§4.3): mismas concentraciones y opciones, n y muertos vacíos. */
    private void duplicarEnsayo() {
        if (!puedeDescartar()) {
            return;
        }
        EnsayoEditable copia = new EnsayoEditable();
        copia.cargar(ensayo.aEnsayo(null));
        copia.titulo.set(ensayo.titulo.get().isBlank() ? "" : ensayo.titulo.get() + " " + Textos.texto("ui.copia"));
        copia.fecha.set(java.time.LocalDate.now());
        List<PoblacionEditable> vacias = ensayo.poblaciones.stream().map(PoblacionEditable::soloConcentraciones).toList();
        copia.poblaciones.setAll(vacias);
        usar(copia, null);
    }

    private void generarPdf() {
        // Copia local: el PDF sale exactamente de lo que se revisó, aunque algo se recalcule
        // mientras el diálogo está abierto (revisión de la fase 3, G2).
        AnalizadorEnsayo.Resultado r = listoParaInforme();
        if (r == null) {
            return;
        }
        if (!new DialogoRevision(ventana, r.ensayo()).showAndWait().orElse(false)) {
            return;
        }
        FileChooser fc = selector(Textos.texto("ui.filtroPdf"), "*.pdf");
        fc.setInitialFileName(nombreSugerido() + ".pdf");
        File f = fc.showSaveDialog(ventana);
        if (f == null) {
            return;
        }
        try {
            InformePdf.generar(r, opciones.opcionesGrafico.get(), f.toPath());
            preferencias.ultimaCarpeta(f.toPath().getParent());
            if (servicios != null) { // null solo en las herramientas de prueba
                servicios.showDocument(f.toURI().toString());
            }
        } catch (IOException | RuntimeException ex) {
            Dialogos.error(ventana, Textos.texto("ui.errorPdf"), ex);
        }
    }

    private void exportarExcel() {
        AnalizadorEnsayo.Resultado r = listoParaInforme();
        if (r == null) {
            return;
        }
        FileChooser fc = selector(Textos.texto("ui.filtroExcel"), "*.xlsx");
        fc.setInitialFileName(nombreSugerido() + ".xlsx");
        File f = fc.showSaveDialog(ventana);
        if (f != null) {
            try {
                ExportadorExcel.exportar(r, f.toPath());
                preferencias.ultimaCarpeta(f.toPath().getParent());
            } catch (IOException | RuntimeException ex) {
                Dialogos.error(ventana, Textos.texto("ui.errorGuardar"), ex);
            }
        }
    }

    private void exportarPng() {
        if (listoParaInforme() == null) {
            return;
        }
        FileChooser fc = selector(Textos.texto("ui.filtroPng"), "*.png");
        fc.setInitialFileName(nombreSugerido() + ".png");
        File f = fc.showSaveDialog(ventana);
        if (f != null) {
            try {
                resultados.grafico().guardarPng(f.toPath());
            } catch (IOException ex) {
                Dialogos.error(ventana, Textos.texto("ui.errorGuardar"), ex);
            }
        }
    }

    private FileChooser selector(String descripcion, String patron) {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(descripcion, patron));
        // Si la carpeta del archivo ya no existe (pendrive o unidad de red desconectados), la
        // última usada: FileChooser falla con una carpeta inexistente.
        Path carpeta = archivo != null && archivo.getParent() != null && Files.isDirectory(archivo.getParent())
                ? archivo.getParent() : preferencias.ultimaCarpeta();
        fc.setInitialDirectory(carpeta.toFile());
        return fc;
    }

    private String nombreSugerido() {
        if (archivo != null) {
            String n = archivo.getFileName().toString();
            return n.endsWith(ArchivoEnsayo.EXTENSION) ? n.substring(0, n.length() - ArchivoEnsayo.EXTENSION.length()) : n;
        }
        String t = ensayo.titulo.get().strip();
        return t.isEmpty() ? Textos.texto("ui.nombreArchivoPorDefecto") : t.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private void actualizarTitulo() {
        String nombre = archivo == null ? Textos.texto("ui.sinGuardar") : archivo.getFileName().toString();
        ventana.setTitle((modificado ? "• " : "") + nombre + " — CL50");
    }

    /** {@code true} si no hay cambios o el usuario decidió qué hacer con ellos. */
    private boolean puedeDescartar() {
        sincronizar(); // lo que se esté escribiendo cuenta como cambio (Nuevo, Abrir, cerrar…)
        if (!modificado) {
            return true;
        }
        Optional<Boolean> r = Dialogos.guardarCambios(ventana);
        if (r.isEmpty()) {
            return false;
        }
        return !r.get() || guardar(false);
    }

    // ------------------------------------------------------------------ autoguardado (§5.3)

    private void autoguardar() {
        if (!modificado) {
            return;
        }
        try {
            Files.createDirectories(CarpetaDatos.carpeta());
            ArchivoEnsayo.guardar(ensayo.aEnsayo(null), CarpetaDatos.autoguardado());
            Path origen = CarpetaDatos.origenDe(CarpetaDatos.autoguardado());
            if (archivo != null) {
                Files.writeString(origen, archivo.toAbsolutePath().toString());
            } else {
                Files.deleteIfExists(origen);
            }
        } catch (IOException | RuntimeException ex) {
            // El respaldo no debe interrumpir el trabajo; se reintenta en el próximo ciclo.
        }
    }

    private void borrarAutoguardado() {
        try {
            Files.deleteIfExists(CarpetaDatos.autoguardado());
            Files.deleteIfExists(CarpetaDatos.origenDe(CarpetaDatos.autoguardado()));
        } catch (IOException ex) {
            // Sin importancia: se sobrescribe en el próximo autoguardado.
        }
    }

    /**
     * Ofrece recuperar el respaldo de una sesión que se cerró de golpe (solo de otras sesiones).
     *
     * @return {@code true} si se recuperó uno
     */
    private boolean ofrecerRecuperacion() {
        for (Path p : CarpetaDatos.autoguardadosHuerfanos()) {
            Path origenTxt = CarpetaDatos.origenDe(p);
            Path original = null;
            try {
                if (Files.exists(origenTxt)) {
                    original = Path.of(Files.readString(origenTxt).strip());
                }
            } catch (IOException | RuntimeException ex) {
                original = null;
            }
            String de = original == null ? Textos.texto("ui.sinGuardar") : original.getFileName().toString();
            if (Dialogos.confirmar(ventana, Textos.texto("ui.recuperar", de))) {
                // Se recupera con el vínculo al archivo original, pero como "modificado": el
                // usuario decide si guarda encima.
                if (!cargarDesde(p, null)) {
                    // No se pudo leer: no se borra (por si alguien puede rescatarlo), pero se le
                    // cambia el nombre a ".ilegible" para que no se ofrezca en cada arranque ni
                    // tape a los demás respaldos; se sigue con el siguiente.
                    apartarIlegible(p);
                    continue;
                }
                archivo = original;
                modificado = true;
                actualizarTitulo();
                autoguardar(); // pasa a ser el respaldo de esta sesión
                borrar(p);
                return true;
            }
            borrar(p);
        }
        return false;
    }

    private static void apartarIlegible(Path respaldo) {
        try {
            Files.move(respaldo, respaldo.resolveSibling(respaldo.getFileName() + ".ilegible"),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Files.deleteIfExists(CarpetaDatos.origenDe(respaldo));
        } catch (IOException ex) {
            // Si no se puede mover, se vuelve a ofrecer la próxima vez: no se pierde nada.
        }
    }

    private static void borrar(Path respaldo) {
        try {
            Files.deleteIfExists(respaldo);
            Files.deleteIfExists(CarpetaDatos.origenDe(respaldo));
        } catch (IOException ex) {
            // Sin importancia.
        }
    }
}
