package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.datos.ValidadorFila;
import ar.gob.inta.cl50.informe.Formato;
import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.ui.modelo.FilaEditable;
import ar.gob.inta.cl50.ui.modelo.PoblacionEditable;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Tabla de datos tipo planilla (ESPECIFICACION §4.3): Tab/Enter para avanzar, escribir para
 * editar, pegar desde Excel (varias filas y columnas), Supr para borrar, Ctrl+Z / Ctrl+Y.
 *
 * <p>Muestra el texto tal como se tipeó. Las celdas con error se marcan en rojo con el motivo al
 * pasar el mouse; la fila de control (concentración 0) se destaca.
 */
public final class TablaDatos extends TableView<FilaEditable> {

    /** Columnas editables del modelo, en el orden en que se ven (el % se intercala, no se edita). */
    private static final int COLUMNAS_EDITABLES = 4;

    private final PoblacionEditable poblacion;
    /**
     * Texto tipeado que inició la edición. La celda entra en edición un instante DESPUÉS de la
     * primera tecla; lo que se escriba mientras tanto se acumula aquí para no perderlo.
     */
    private String textoInicial;
    /** Celda que se está editando (para reenviarle teclas que lleguen a la tabla). */
    private CeldaEditable celdaActiva;
    /** Celda a la que pertenece {@link #textoInicial} (fila, columna del modelo). */
    /** {@code true} mientras se descarta con Escape: ninguna celda guarda lo escrito. */
    private boolean descartando;
    private int filaPendiente = -1;
    private int columnaPendiente = -1;

    public TablaDatos(PoblacionEditable poblacion) {
        super(poblacion.filas());
        this.poblacion = poblacion;
        setEditable(true);
        getSelectionModel().setCellSelectionEnabled(true);
        getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        getStyleClass().add("tabla-datos");
        setPlaceholder(new javafx.scene.control.Label(""));

        getColumns().add(columna(Textos.texto("ui.colConcentracion"), 0, 110));
        getColumns().add(columna(Textos.texto("ui.colN"), 1, 70));
        getColumns().add(columna(Textos.texto("ui.colMuertos"), 2, 70));
        getColumns().add(columnaPorcentaje());
        getColumns().add(columna(Textos.texto("ui.colObservacion"), 3, 140));

        setRowFactory(t -> new TableRow<>() {
            private FilaEditable observada;
            private final InvalidationListener alCambiar = o -> estilo();

            @Override
            protected void updateItem(FilaEditable f, boolean vacio) {
                super.updateItem(f, vacio);
                FilaEditable nueva = vacio ? null : f;
                if (nueva != observada) {
                    if (observada != null) {
                        observada.concentracionProperty().removeListener(alCambiar);
                    }
                    observada = nueva;
                    if (nueva != null) {
                        nueva.concentracionProperty().addListener(alCambiar);
                    }
                }
                estilo();
            }

            /** Fila de control (concentración 0) con otro color; se actualiza sola al tipear. */
            private void estilo() {
                getStyleClass().remove("fila-control");
                if (observada != null && observada.esControl()) {
                    getStyleClass().add("fila-control");
                }
            }
        });

        // Si el cursor pasa a otra celda (clic, flechas) con texto tipeado que todavía no abrió
        // su celda, ese texto se guarda donde se tipeó y no se arrastra a la celda nueva.
        getFocusModel().focusedCellProperty().addListener((o, antes, ahora) -> {
            if (textoInicial != null && ahora != null
                    && (ahora.getRow() != filaPendiente || indiceModelo(ahora.getTableColumn()) != columnaPendiente)) {
                confirmarPendiente();
            }
        });
        addEventFilter(KeyEvent.KEY_PRESSED, this::teclaPresionada);
        addEventHandler(KeyEvent.KEY_TYPED, this::teclaEscrita);
        setContextMenu(menuContextual());
    }

    // ------------------------------------------------------------------ columnas

    private TableColumn<FilaEditable, String> columna(String titulo, int indice, double ancho) {
        TableColumn<FilaEditable, String> c = new TableColumn<>(titulo);
        c.setSortable(false);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(d -> d.getValue().columna(indice));
        c.setCellFactory(col -> new CeldaEditable(indice));
        return c;
    }

    private TableColumn<FilaEditable, String> columnaPorcentaje() {
        TableColumn<FilaEditable, String> c = new TableColumn<>(Textos.texto("ui.colMortalidad"));
        c.setSortable(false);
        c.setEditable(false);
        c.setPrefWidth(80);
        c.setCellValueFactory(d -> Bindings.createStringBinding(() -> d.getValue().validacion().grupo()
                .map(g -> Formato.porcentaje(g.proporcion())).orElse(""), d.getValue().validacionProperty()));
        c.setCellFactory(col -> new TableCell<>() {
            {
                getStyleClass().add("celda-calculada"); // una sola vez, no en cada actualización
            }

            @Override
            protected void updateItem(String s, boolean vacio) {
                super.updateItem(s, vacio);
                setText(vacio ? null : s);
            }
        });
        return c;
    }

    /** Columna del modelo que muestra cada columna de la tabla (-1 = % calculado, no editable). */
    private static final int[] MODELO_DE_COLUMNA = {0, 1, 2, -1, 3};

    /** Índice de columna del modelo de una columna de la tabla, o -1 si no es editable. */
    private int indiceModelo(TableColumn<FilaEditable, ?> c) {
        int i = getColumns().indexOf(c);
        return i < 0 ? -1 : MODELO_DE_COLUMNA[i];
    }

    private TableColumn<FilaEditable, ?> columnaDeModelo(int indice) {
        for (int i = 0; i < MODELO_DE_COLUMNA.length; i++) {
            if (MODELO_DE_COLUMNA[i] == indice) {
                return getColumns().get(i);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ celda

    /** Celda editable con marca de error. */
    private final class CeldaEditable extends TableCell<FilaEditable, String> {
        private final int indice;
        private TextField campo;
        /**
         * Fila cuya validación se observa: la marca de error se actualiza sola. Así no hace falta
         * redibujar toda la tabla al recalcular, lo que reiniciaba la celda que se estaba
         * escribiendo y perdía dígitos (361 quedaba 61; revisión de la fase 3, N1).
         */
        private FilaEditable observada;
        /**
         * La fila que se empezó a editar. Lo escrito se guarda SIEMPRE en ella: JavaFX puede
         * confirmar o cancelar cuando la celda ya muestra otra fila (al desplazar, ordenar,
         * eliminar o insertar), y escribir en la fila "actual" pisaba otro dato (revisión C1).
         */
        private FilaEditable filaEnEdicion;
        /** {@code true} mientras se cancela con Escape (lo escrito se descarta). */
        private boolean escapando;

        /**
         * Escape: descartar lo escrito. El indicador es de la TABLA (no de la celda): JavaFX puede
         * cancelar la edición desde otra celda (las celdas se reciclan) y esa también debe
         * descartar, no guardar (revisión, tercera vuelta).
         */
        private void descartar() {
            descartando = true;
            try {
                textoInicial = null;
                filaPendiente = -1;
                columnaPendiente = -1;
                cancelEdit();
                edit(-1, null);
            } finally {
                descartando = false;
            }
        }
        private final InvalidationListener alValidar = o -> {
            if (!isEditing()) {
                mostrar(getItem(), isEmpty());
            }
        };

        CeldaEditable(int indice) {
            this.indice = indice;
        }

        @Override
        public void startEdit() {
            super.startEdit();
            if (!isEditing()) {
                return;
            }
            filaEnEdicion = fila();
            campo = new TextField(textoInicial != null ? textoInicial : getItem());
            textoInicial = null;
            filaPendiente = -1;
            columnaPendiente = -1;
            celdaActiva = this;
            // Filtro (no "handler"): así Tab y Enter llegan antes de que el TextField los use para
            // pasar el foco a otro control.
            campo.addEventFilter(KeyEvent.KEY_PRESSED, this::tecla);
            // Confirmar también al salir con el mouse (si no, JavaFX descarta lo escrito).
            campo.focusedProperty().addListener((o, antes, ahora) -> {
                if (!ahora && isEditing()) {
                    confirmar();
                }
            });
            setText(null);
            setGraphic(campo);
            // Crear ya el "skin" del campo: sin él, las teclas que llegan antes del próximo
            // redibujado (tecleo rápido con el programa ocupado) se pierden.
            campo.applyCss();
            campo.requestFocus();
            campo.end();
            // El foco puede no tomarse hasta que el campo esté en pantalla: reintentar.
            TextField f = campo;
            Platform.runLater(() -> {
                if (isEditing() && f == campo) {
                    f.requestFocus();
                    f.end();
                }
            });
        }

        /** Enter/Tab/flechas confirman y avanzan; Escape cancela. */
        void tecla(KeyEvent e) {
            if (e.getCode() == KeyCode.ENTER) {
                confirmar();
                bajarConEnter();
                e.consume();
            } else if (e.getCode() == KeyCode.TAB) {
                confirmar();
                mover(0, e.isShiftDown() ? -1 : 1);
                e.consume();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                descartar();
                e.consume();
            } else if (e.getCode() == KeyCode.UP || e.getCode() == KeyCode.DOWN) {
                confirmar();
                mover(e.getCode() == KeyCode.UP ? -1 : 1, 0);
                e.consume();
            }
        }

        void confirmar() {
            if (campo != null && isEditing()) {
                String texto = campo.getText();
                devolverFoco();
                commitEdit(texto);
            }
        }

        /**
         * Devuelve el foco a la tabla ANTES de quitar el campo de edición. Si se quita el campo
         * con el foco adentro, JavaFX manda el foco a otro control (p. ej. "Producto") y lo que
         * se sigue tipeando va a parar ahí.
         */
        private void devolverFoco() {
            TextField f = campo;
            campo = null; // así el aviso de "perdió el foco" no vuelve a confirmar
            if (f != null && f.isFocused()) {
                TablaDatos.this.requestFocus();
            }
        }

        @Override
        public void commitEdit(String nuevo) {
            FilaEditable fila = filaVigente();
            if (fila != null && !nuevo.equals(fila.columna(indice).get())) {
                poblacion.recordar();
                fila.columna(indice).set(nuevo);
                poblacion.asegurarFilaVacia();
            }
            filaEnEdicion = null;
            super.commitEdit(nuevo);
            soltar();
        }

        /** La fila en edición, si sigue en la tabla (si se eliminó, lo escrito se descarta). */
        private FilaEditable filaVigente() {
            FilaEditable f = filaEnEdicion;
            if (f == null || getTableView() == null) {
                return null;
            }
            for (FilaEditable x : getTableView().getItems()) {
                if (x == f) {
                    return f;
                }
            }
            return null;
        }

        private void soltar() {
            if (celdaActiva == this) {
                celdaActiva = null;
            }
        }

        @Override
        public void cancelEdit() {
            // JavaFX cancela la edición cuando el cursor de la tabla pasa a otra celda (p. ej. un
            // clic con el mouse) y descarta lo escrito. Como en Excel, solo Escape descarta; en
            // los demás casos lo escrito se guarda.
            if (!escapando && !descartando && campo != null && isEditing()) {
                FilaEditable f = filaVigente();
                String texto = campo.getText();
                if (f != null && !texto.equals(f.columna(indice).get())) {
                    poblacion.recordar();
                    f.columna(indice).set(texto);
                    Platform.runLater(poblacion::asegurarFilaVacia);
                }
            }
            filaEnEdicion = null;
            devolverFoco();
            super.cancelEdit();
            soltar();
            mostrar(getItem(), false);
        }

        @Override
        protected void updateItem(String s, boolean vacio) {
            super.updateItem(s, vacio);
            FilaEditable nueva = vacio ? null : fila();
            if (nueva != observada) {
                if (observada != null) {
                    observada.validacionProperty().removeListener(alValidar);
                }
                observada = nueva;
                if (nueva != null) {
                    nueva.validacionProperty().addListener(alValidar);
                }
            }
            mostrar(s, vacio);
        }

        private FilaEditable fila() {
            int i = getIndex();
            return getTableView() == null || i < 0 || i >= getTableView().getItems().size() ? null
                    : getTableView().getItems().get(i);
        }

        private void mostrar(String s, boolean vacio) {
            setGraphic(null);
            getStyleClass().remove("celda-error");
            setTooltip(null);
            if (vacio) {
                setText(null);
                return;
            }
            setText(s);
            FilaEditable fila = fila();
            if (fila != null && indice < 3) {
                ValidadorFila.Resultado v = fila.validacion();
                if (v.tieneError() && v.columna().ordinal() == indice) {
                    getStyleClass().add("celda-error");
                    setTooltip(new Tooltip(Textos.texto(v.claveError())));
                }
            }
        }
    }

    /** Refresca las marcas de error (cambian al editar OTRA celda de la fila). */
    /** Confirma lo que se esté escribiendo (antes de guardar o informar; revisión G2). */
    public void confirmarEdicion() {
        if (celdaActiva != null && celdaActiva.isEditing()) {
            celdaActiva.confirmar();
        } else if (textoInicial != null) {
            confirmarPendiente();
        }
    }

    public void refrescar() {
        // Nada que hacer: celdas y filas se actualizan solas. NO llamar a refresh() aquí: el
        // recálculo llega mientras se escribe y refresh() reinicia la celda en edición (N1).
    }

    // ------------------------------------------------------------------ navegación

    /**
     * Columna donde empezó una serie de Tab (-1 = ninguna). Como en Excel, al apretar Enter después
     * de cargar una fila con Tab se vuelve a esa columna en la fila siguiente.
     */
    private int columnaInicioTab = -1;

    private void bajarConEnter() {
        TablePosition<FilaEditable, ?> pos = getFocusModel().getFocusedCell();
        if (pos == null) {
            return;
        }
        int col = columnaInicioTab >= 0 ? columnaInicioTab : Math.max(0, indiceModelo(pos.getTableColumn()));
        columnaInicioTab = -1;
        irA(pos.getRow() + 1, col);
    }

    private void mover(int dFila, int dColumna) {
        TablePosition<FilaEditable, ?> pos = getFocusModel().getFocusedCell();
        if (pos == null) {
            return;
        }
        int fila = pos.getRow();
        int col = indiceModelo(pos.getTableColumn());
        if (dColumna == 0) {
            columnaInicioTab = -1;
        } else if (columnaInicioTab < 0) {
            columnaInicioTab = Math.max(0, col);
        }
        if (dColumna != 0) {
            col += dColumna;
            if (col >= COLUMNAS_EDITABLES) {
                col = 0;
                fila++;
            } else if (col < 0) {
                col = COLUMNAS_EDITABLES - 1;
                fila--;
            }
        }
        irA(fila + dFila, col);
    }

    @SuppressWarnings("unchecked")
    private void irA(int filaPedida, int col) {
        int f = Math.max(0, Math.min(getItems().size() - 1, filaPedida));
        TableColumn<FilaEditable, ?> c = columnaDeModelo(Math.max(0, col));
        // En el acto: si el programa está ocupado (recalculando) y se tipea rápido, las teclas que
        // siguen a Tab/Enter tienen que caer en la celda nueva, no en la anterior.
        Runnable ir = () -> {
            if (!(getFocusModel().getFocusedCell() != null && getFocusModel().getFocusedCell().getRow() == f
                    && getFocusModel().getFocusedCell().getTableColumn() == c)) {
                getSelectionModel().clearAndSelect(f, (TableColumn<FilaEditable, ?>) c);
                getFocusModel().focus(f, (TableColumn<FilaEditable, ?>) c);
            }
            requestFocus();
        };
        ir.run();
        scrollTo(Math.max(0, f - 3));
        // Y de nuevo al terminar la confirmación de la celda, salvo que ya se esté escribiendo en
        // la celda nueva (no robarle el foco al campo de edición).
        Platform.runLater(() -> {
            if (getEditingCell() == null && textoInicial == null) {
                ir.run();
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void teclaPresionada(KeyEvent e) {
        boolean pendiente = textoInicial != null && (celdaActiva == null || !celdaActiva.isEditing());
        if (getEditingCell() != null && !pendiente) {
            // Enter, Tab, Escape y flechas los maneja SIEMPRE la tabla (aquí, antes que el campo
            // de edición): así Tab nunca pasa el foco a "Producto" u otro control.
            if (celdaActiva != null && celdaActiva.isEditing()) {
                celdaActiva.tecla(e);
            } else if (e.getCode() == KeyCode.TAB || e.getCode() == KeyCode.ENTER) {
                edit(-1, null);
                if (e.getCode() == KeyCode.ENTER) {
                    bajarConEnter();
                } else {
                    mover(0, e.isShiftDown() ? -1 : 1);
                }
                e.consume();
            }
            return;
        }
        if (textoInicial != null && e.getCode() == KeyCode.BACK_SPACE) {
            // Corregir lo tipeado antes de que se abra la celda (no borrar la selección).
            textoInicial = textoInicial.isEmpty() ? "" : textoInicial.substring(0, textoInicial.length() - 1);
            e.consume();
            return;
        }
        if (textoInicial != null && e.getCode() == KeyCode.ESCAPE) {
            textoInicial = null;
            filaPendiente = -1;
            columnaPendiente = -1;
            descartando = true;
            try {
                edit(-1, null);
            } finally {
                descartando = false;
            }
            e.consume();
            return;
        }
        if (textoInicial != null && (e.getCode() == KeyCode.UP || e.getCode() == KeyCode.DOWN)) {
            confirmarPendiente();
            mover(e.getCode() == KeyCode.UP ? -1 : 1, 0);
            e.consume();
            return;
        }
        if (textoInicial != null && (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.TAB)) {
            // Se confirmó antes de que la celda llegara a entrar en edición.
            confirmarPendiente();
            if (e.getCode() == KeyCode.ENTER) {
                bajarConEnter();
            } else {
                mover(0, e.isShiftDown() ? -1 : 1);
            }
            e.consume();
            return;
        }
        if (KeyCombination.valueOf("Shortcut+V").match(e)) {
            pegar();
            e.consume();
        } else if (KeyCombination.valueOf("Shortcut+C").match(e)) {
            copiar();
            e.consume();
        } else if (KeyCombination.valueOf("Shortcut+Z").match(e)) {
            poblacion.deshacer();
            e.consume();
        } else if (KeyCombination.valueOf("Shortcut+Y").match(e)) {
            poblacion.rehacer();
            e.consume();
        } else if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
            borrarSeleccion();
            e.consume();
        } else if (e.getCode() == KeyCode.ENTER) {
            bajarConEnter(); // como en Excel: Enter baja; F2 o tipear edita
            e.consume();
        } else if (e.getCode() == KeyCode.F2) {
            TablePosition<FilaEditable, ?> pos = getFocusModel().getFocusedCell();
            if (pos != null && indiceModelo(pos.getTableColumn()) >= 0) {
                edit(pos.getRow(), (TableColumn<FilaEditable, ?>) pos.getTableColumn());
            }
            e.consume();
        } else if (e.getCode() == KeyCode.TAB) {
            mover(0, e.isShiftDown() ? -1 : 1);
            e.consume();
        }
    }

    /**
     * Guarda directamente el texto acumulado de una edición que todavía no empezó, en la celda
     * donde se empezó a tipear (aunque el cursor ya se haya movido).
     */
    private void confirmarPendiente() {
        String texto = textoInicial;
        textoInicial = null;
        if (texto != null && columnaPendiente >= 0 && filaPendiente >= 0 && filaPendiente < getItems().size()) {
            poblacion.recordar();
            getItems().get(filaPendiente).columna(columnaPendiente).set(texto);
            poblacion.asegurarFilaVacia();
        }
        filaPendiente = -1;
        columnaPendiente = -1;
        edit(-1, null);
    }

    @SuppressWarnings("unchecked")
    private void teclaEscrita(KeyEvent e) {
        String ch = e.getCharacter();
        if (ch.isEmpty() || Character.isISOControl(ch.charAt(0)) || e.isShortcutDown()) {
            return;
        }
        if (textoInicial != null) {
            // La edición se pidió pero la celda todavía no la abrió: acumular (si no, con tecleo
            // rápido "60" quedaba "6").
            textoInicial += ch;
            e.consume();
            return;
        }
        if (getEditingCell() != null) {
            if (celdaActiva != null && celdaActiva.campo != null && e.getTarget() != celdaActiva.campo) {
                celdaActiva.campo.appendText(ch);
                e.consume();
            }
            return;
        }
        TablePosition<FilaEditable, ?> pos = getFocusModel().getFocusedCell();
        if (pos != null && indiceModelo(pos.getTableColumn()) >= 0) {
            textoInicial = ch;
            filaPendiente = pos.getRow();
            columnaPendiente = indiceModelo(pos.getTableColumn());
            edit(pos.getRow(), (TableColumn<FilaEditable, ?>) pos.getTableColumn());
            e.consume();
        }
    }

    // ------------------------------------------------------------------ portapapeles

    /** Pega texto de Excel (columnas separadas por tabulación) desde la celda enfocada. */
    public void pegar() {
        confirmarEdicion();
        String texto = Clipboard.getSystemClipboard().getString();
        TablePosition<FilaEditable, ?> pos = getFocusModel().getFocusedCell();
        if (texto == null || texto.isEmpty() || pos == null) {
            return;
        }
        int fila0 = Math.max(0, pos.getRow());
        // Desde "% mort." (no editable) se pega en la columna siguiente (Observación), nunca en
        // Concentración: pegar en otra columna que la elegida corre todos los datos.
        int col0 = indiceModelo(pos.getTableColumn());
        if (col0 < 0) {
            col0 = COLUMNAS_EDITABLES - 1;
        }
        int descartadas = 0;
        String[] renglones = texto.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        poblacion.recordar();
        for (int i = 0; i < renglones.length; i++) {
            if (renglones[i].isEmpty() && i == renglones.length - 1) {
                break;
            }
            while (fila0 + i >= getItems().size()) {
                getItems().add(new FilaEditable());
            }
            // Columnas separadas por tabulación (copiado de Excel) o, si no hay tabulaciones, por
            // espacios (texto como el de los archivos del software de referencia: "4.0   305 14"). Como mucho 4
            // partes: la observación puede tener espacios.
            String[] celdas = renglones[i].indexOf('\t') >= 0 ? renglones[i].split("\t", -1)
                    : renglones[i].isBlank() ? new String[0] : renglones[i].strip().split("\\s+", COLUMNAS_EDITABLES);
            for (int j = 0; j < celdas.length; j++) {
                if (col0 + j < COLUMNAS_EDITABLES) {
                    getItems().get(fila0 + i).columna(col0 + j).set(celdas[j].strip());
                } else if (!celdas[j].isBlank()) {
                    descartadas++;
                }
            }
        }
        poblacion.asegurarFilaVacia();
        refresh();
        if (descartadas > 0 && getScene() != null) {
            // Nada se descarta en silencio (principio 2).
            Dialogos.info(getScene().getWindow(), Textos.texto("ui.pegarSobrantes", descartadas));
        }
    }

    /** Copia las celdas seleccionadas como texto para Excel. */
    public void copiar() {
        List<TablePosition> sel = new ArrayList<>(getSelectionModel().getSelectedCells());
        if (sel.isEmpty()) {
            return;
        }
        int f0 = sel.stream().mapToInt(TablePosition::getRow).min().orElse(0);
        int f1 = sel.stream().mapToInt(TablePosition::getRow).max().orElse(0);
        StringBuilder sb = new StringBuilder();
        for (int f = f0; f <= f1; f++) {
            List<String> celdas = new ArrayList<>();
            for (TableColumn<FilaEditable, ?> c : getColumns()) {
                int fila = f;
                boolean seleccionada = sel.stream().anyMatch(p -> p.getRow() == fila && p.getTableColumn() == c);
                if (seleccionada) {
                    Object v = c.getCellData(f);
                    celdas.add(v == null ? "" : v.toString());
                }
            }
            sb.append(String.join("\t", celdas)).append('\n');
        }
        ClipboardContent cc = new ClipboardContent();
        cc.putString(sb.toString());
        Clipboard.getSystemClipboard().setContent(cc);
    }

    private void borrarSeleccion() {
        List<TablePosition> sel = new ArrayList<>(getSelectionModel().getSelectedCells());
        if (sel.isEmpty()) {
            return;
        }
        poblacion.recordar();
        for (TablePosition p : sel) {
            int i = indiceModelo(p.getTableColumn());
            if (i >= 0 && p.getRow() < getItems().size()) {
                getItems().get(p.getRow()).columna(i).set("");
            }
        }
        refresh();
    }

    // ------------------------------------------------------------------ menú

    private ContextMenu menuContextual() {
        MenuItem pegar = new MenuItem(Textos.texto("ui.pegar"));
        pegar.setOnAction(e -> pegar());
        MenuItem copiar = new MenuItem(Textos.texto("ui.copiar"));
        copiar.setOnAction(e -> copiar());
        MenuItem insertar = new MenuItem(Textos.texto("ui.insertarFila"));
        insertar.setOnAction(e -> {
            confirmarEdicion();
            int i = Math.max(0, getFocusModel().getFocusedIndex());
            poblacion.recordar();
            getItems().add(i, new FilaEditable());
        });
        MenuItem eliminar = new MenuItem(Textos.texto("ui.eliminarFilas"));
        eliminar.setOnAction(e -> eliminarFilasSeleccionadas());
        MenuItem deshacer = new MenuItem(Textos.texto("ui.deshacer"));
        deshacer.setOnAction(e -> {
            confirmarEdicion();
            poblacion.deshacer();
        });
        MenuItem rehacer = new MenuItem(Textos.texto("ui.rehacer"));
        rehacer.setOnAction(e -> {
            confirmarEdicion();
            poblacion.rehacer();
        });
        MenuItem vaciar = new MenuItem(Textos.texto("ui.vaciarTabla"));
        vaciar.setOnAction(e -> vaciar());
        MenuItem ordenar = new MenuItem(Textos.texto("ui.ordenar"));
        ordenar.setOnAction(e -> ordenar());
        return new ContextMenu(copiar, pegar, new SeparatorMenuItem(), insertar, eliminar, ordenar, vaciar,
                new SeparatorMenuItem(), deshacer, rehacer);
    }

    /** Borra toda la tabla de esta población (se puede deshacer con Ctrl+Z). */
    private void vaciar() {
        confirmarEdicion();
        poblacion.recordar();
        List<FilaEditable> nuevas = new ArrayList<>();
        for (int i = 0; i < ar.gob.inta.cl50.ui.modelo.PoblacionEditable.FILAS_INICIALES; i++) {
            nuevas.add(new FilaEditable());
        }
        getItems().setAll(nuevas);
        irA(0, 0);
    }

    private void eliminarFilasSeleccionadas() {
        // Antes de cambiar las filas, cerrar la edición en curso (así lo escrito queda en su
        // fila y "deshacer" vuelve al estado anterior completo).
        confirmarEdicion();
        List<Integer> filas = getSelectionModel().getSelectedCells().stream().map(TablePosition::getRow)
                .distinct().sorted((a, b) -> b - a).toList();
        if (filas.isEmpty()) {
            return;
        }
        poblacion.recordar();
        for (int f : filas) {
            if (f < getItems().size()) {
                getItems().remove(f);
            }
        }
        poblacion.asegurarFilaVacia();
    }

    /** Ordena las filas por concentración (solo si el usuario lo pide, §4.3). */
    private void ordenar() {
        confirmarEdicion();
        poblacion.recordar();
        List<FilaEditable> llenas = new ArrayList<>(getItems().stream().filter(f -> !f.validacion().vacia()).toList());
        llenas.sort((a, b) -> {
            var x = ar.gob.inta.cl50.datos.LectorNumeros.decimal(a.concentracionProperty().get());
            var y = ar.gob.inta.cl50.datos.LectorNumeros.decimal(b.concentracionProperty().get());
            double dx = x.isPresent() ? x.getAsDouble() : Double.MAX_VALUE;
            double dy = y.isPresent() ? y.getAsDouble() : Double.MAX_VALUE;
            return Double.compare(dx, dy);
        });
        getItems().setAll(llenas);
        poblacion.asegurarFilaVacia();
    }
}
