package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.textos.Textos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Corregir o quitar productos de la lista cerrada (D-028). Un nombre mal escrito al agregarlo
 * ("Ivecmetrinaa") se corrige acá, y la corrección llega al ensayo abierto y a la biblioteca.
 */
final class DialogoProductos extends Dialog<Void> {

    DialogoProductos(Window duena) {
        initOwner(duena);
        setTitle(Textos.texto("ui.productosTitulo"));
        getDialogPane().getStylesheets().add(AplicacionCL50.estilos());
        getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        ListView<String> lista = new ListView<>(SelectorProducto.catalogo());
        lista.setPrefSize(380, 260);
        Label ayuda = new Label(Textos.texto("ui.productosAyuda"));
        ayuda.setWrapText(true);
        ayuda.setMaxWidth(380);
        Button renombrar = new Button(Textos.texto("ui.productoRenombrar"));
        Button quitar = new Button(Textos.texto("ui.productoQuitar"));
        renombrar.disableProperty().bind(lista.getSelectionModel().selectedItemProperty().isNull());
        quitar.disableProperty().bind(lista.getSelectionModel().selectedItemProperty().isNull());
        renombrar.setOnAction(e -> renombrar(lista.getSelectionModel().getSelectedItem()));
        quitar.setOnAction(e -> quitar(lista.getSelectionModel().getSelectedItem()));
        getDialogPane().setContent(new VBox(8, ayuda, lista, new HBox(8, renombrar, quitar)));
    }

    private Window ventana() {
        return getDialogPane().getScene().getWindow();
    }

    private void renombrar(String viejo) {
        TextInputDialog d = new TextInputDialog(viejo);
        d.initOwner(ventana());
        d.setTitle("CL50");
        d.setHeaderText(Textos.texto("ui.productoRenombrarTitulo", viejo));
        d.setContentText(Textos.texto("ui.productoNuevoCampo"));
        d.getDialogPane().getStylesheets().add(AplicacionCL50.estilos());
        Optional<String> r = d.showAndWait().map(String::strip).filter(s -> !s.isEmpty());
        if (r.isEmpty() || r.get().equals(viejo)) {
            return;
        }
        String nuevo = SelectorProducto.mayuscula(r.get());
        Optional<String> existente = SelectorProducto.catalogo().stream()
                .filter(x -> x.equalsIgnoreCase(nuevo) && !x.equalsIgnoreCase(viejo)).findFirst();
        if (existente.isPresent()
                && !Dialogos.confirmar(ventana(), Textos.texto("ui.productoUnir", existente.get(), viejo))) {
            return;
        }
        try {
            List<String> refs = SelectorProducto.renombrar(viejo, existente.orElse(nuevo));
            if (!refs.isEmpty()) {
                Dialogos.info(ventana(), Textos.texto("ui.productoReferenciasCorregidas",
                        existente.orElse(nuevo), String.join(", ", refs)));
            }
        } catch (IOException ex) {
            Dialogos.error(ventana(), Textos.texto("ui.productoErrorBiblioteca"), ex);
        }
    }

    private void quitar(String producto) {
        Optional<String> motivo = SelectorProducto.quitar(producto);
        motivo.ifPresent(m -> Dialogos.info(ventana(), m));
    }
}
