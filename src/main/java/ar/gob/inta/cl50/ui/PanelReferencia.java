package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.datos.ReferenciaResistencia;
import ar.gob.inta.cl50.informe.Formato;
import ar.gob.inta.cl50.persistencia.BibliotecaReferencias;
import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.ui.modelo.EnsayoEditable;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.io.File;

/**
 * Cepa de referencia del ensayo para el diagnóstico de resistencia (ESPECIFICACION §9.2). El
 * ensayo guarda una COPIA de la referencia: si la biblioteca cambia, el ensayo no.
 */
final class PanelReferencia extends TitledPane {

    private final EnsayoEditable e;
    private final BibliotecaReferencias biblioteca = BibliotecaReferencias.delUsuario();
    private final Label resumen = new Label();

    PanelReferencia(EnsayoEditable e) {
        this.e = e;
        setText(Textos.texto("ui.referenciaTitulo"));
        resumen.setWrapText(true);
        Button biblio = new Button(Textos.texto("ui.refElegir"));
        biblio.setOnAction(ev -> elegirDeBiblioteca());
        Button nueva = new Button(Textos.texto("ui.refNueva"));
        nueva.setOnAction(ev -> editar(null));
        Button editar = new Button(Textos.texto("ui.refEditar"));
        editar.setOnAction(ev -> editar(e.referencia.get()));
        Button quitar = new Button(Textos.texto("ui.refQuitar"));
        quitar.setOnAction(ev -> e.referencia.set(null));
        editar.disableProperty().bind(e.referencia.isNull());
        quitar.disableProperty().bind(e.referencia.isNull());
        VBox v = new VBox(8, resumen, new FlowPane(6, 6, biblio, nueva, editar, quitar));
        v.setPadding(new Insets(4));
        setContent(v);
        e.referencia.addListener(o -> actualizar());
        actualizar();
    }

    private void actualizar() {
        ReferenciaResistencia r = e.referencia.get();
        setExpanded(r != null || isExpanded());
        resumen.setText(r == null ? Textos.texto("ui.refNinguna") : describir(r));
    }

    static String describir(ReferenciaResistencia r) {
        String detalle = r.tipo() == ReferenciaResistencia.Tipo.DATOS_CRUDOS
                ? Textos.texto("ui.refDescCrudos", r.datos().grupos().size())
                : r.publicados().cl50Inf() == null
                ? Textos.texto("ui.refDescSoloCl50", Formato.numero(r.publicados().cl50()))
                : Textos.texto("ui.refDescPublicados", Formato.numero(r.publicados().cl50()),
                Formato.numero(r.publicados().cl50Inf()), Formato.numero(r.publicados().cl50Sup()));
        // Producto y unidad a la vista: si no coinciden con los del ensayo, la referencia no se
        // puede usar, y antes solo se veía el nombre.
        String pu = java.util.stream.Stream.of(r.producto(), r.unidad())
                .filter(x -> x != null && !x.isBlank()).map(String::strip)
                .collect(java.util.stream.Collectors.joining(", "));
        return r.nombre() + (pu.isEmpty() ? "" : " (" + pu + ")") + " — " + detalle;
    }

    /** Si ya hay otra referencia con ese nombre en la biblioteca, pregunta antes de pisarla. */
    private boolean confirmarReemplazo(ReferenciaResistencia r) {
        return biblioteca.pisaria(r).isEmpty()
                || Dialogos.confirmar(getScene().getWindow(), Textos.texto("ui.refReemplazar", r.nombre()));
    }

    private void editar(ReferenciaResistencia inicial) {
        DialogoReferencia d = new DialogoReferencia(getScene().getWindow(), inicial, e.producto.get(), e.unidad.get());
        d.showAndWait().ifPresent(r -> {
            e.referencia.set(r);
            if (d.guardarEnBiblioteca.isSelected() && confirmarReemplazo(r)) {
                try {
                    biblioteca.guardar(r);
                } catch (IOException ex) {
                    Dialogos.error(getScene().getWindow(), Textos.texto("ui.errorGuardarBiblioteca"), ex);
                }
            }
        });
    }

    private void elegirDeBiblioteca() {
        Dialog<ReferenciaResistencia> d = new Dialog<>();
        d.initOwner(getScene().getWindow());
        d.setTitle(Textos.texto("ui.bibliotecaTitulo"));
        d.getDialogPane().getStylesheets().add(AplicacionCL50.estilos());
        ButtonType usar = new ButtonType(Textos.texto("ui.usar"), ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(usar, ButtonType.CANCEL);
        ListView<ReferenciaResistencia> lista = new ListView<>();
        lista.setPrefSize(520, 300);
        lista.setPlaceholder(new Label(Textos.texto("ui.bibliotecaVacia")));
        lista.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(ReferenciaResistencia r, boolean vacio) {
                super.updateItem(r, vacio);
                setText(vacio || r == null ? null : describir(r));
            }
        });
        Runnable cargar = () -> {
            try {
                lista.setItems(FXCollections.observableArrayList(biblioteca.listar()));
            } catch (IOException ex) {
                Dialogos.error(getScene().getWindow(), Textos.texto("ui.errorLeerBiblioteca"), ex);
            }
        };
        cargar.run();
        Button importar = new Button(Textos.texto("ui.importar"));
        importar.setOnAction(ev -> {
            File f = selectorRef().showOpenDialog(d.getDialogPane().getScene().getWindow());
            if (f != null) {
                try {
                    ReferenciaResistencia r = BibliotecaReferencias.leer(f.toPath());
                    if (confirmarReemplazo(r)) {
                        biblioteca.guardar(r);
                    }
                    cargar.run();
                } catch (IOException ex) {
                    Dialogos.error(getScene().getWindow(), Textos.texto("ui.errorAbrir"), ex);
                }
            }
        });
        Button exportar = new Button(Textos.texto("ui.exportar"));
        exportar.setOnAction(ev -> {
            ReferenciaResistencia r = lista.getSelectionModel().getSelectedItem();
            if (r == null) {
                return;
            }
            FileChooser fc = selectorRef();
            fc.setInitialFileName(r.nombre() + BibliotecaReferencias.EXTENSION);
            File f = fc.showSaveDialog(d.getDialogPane().getScene().getWindow());
            if (f != null) {
                try {
                    BibliotecaReferencias.exportar(r, f.toPath());
                } catch (IOException ex) {
                    Dialogos.error(getScene().getWindow(), Textos.texto("ui.errorGuardar"), ex);
                }
            }
        });
        Button eliminar = new Button(Textos.texto("ui.eliminar"));
        eliminar.setOnAction(ev -> {
            ReferenciaResistencia r = lista.getSelectionModel().getSelectedItem();
            if (r != null && Dialogos.confirmar(getScene().getWindow(),
                    Textos.texto("ui.confirmarEliminarRef", r.nombre()))) {
                try {
                    biblioteca.eliminar(r);
                    cargar.run();
                } catch (IOException ex) {
                    Dialogos.error(getScene().getWindow(), Textos.texto("ui.errorGuardar"), ex);
                }
            }
        });
        exportar.disableProperty().bind(lista.getSelectionModel().selectedItemProperty().isNull());
        eliminar.disableProperty().bind(lista.getSelectionModel().selectedItemProperty().isNull());
        d.getDialogPane().lookupButton(usar).disableProperty()
                .bind(lista.getSelectionModel().selectedItemProperty().isNull());
        d.getDialogPane().setContent(new VBox(8, lista, new HBox(6, importar, exportar, eliminar)));
        d.setResultConverter(b -> b == usar ? lista.getSelectionModel().getSelectedItem() : null);
        d.showAndWait().ifPresent(e.referencia::set);
    }

    private static FileChooser selectorRef() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(Textos.texto("ui.filtroReferencia"),
                "*" + BibliotecaReferencias.EXTENSION));
        return fc;
    }
}
