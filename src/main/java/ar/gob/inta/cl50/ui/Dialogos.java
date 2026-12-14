package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.textos.Textos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.util.Optional;

/** Cuadros de diálogo simples, en español. */
final class Dialogos {

    private Dialogos() {
    }

    private static Alert alerta(Alert.AlertType tipo, Window duena, String texto) {
        Alert a = new Alert(tipo, texto);
        a.initOwner(duena);
        a.setHeaderText(null);
        a.setTitle("CL50");
        a.getDialogPane().getStylesheets().add(AplicacionCL50.estilos());
        a.getDialogPane().setMinWidth(420);
        return a;
    }

    static void info(Window duena, String texto) {
        alerta(Alert.AlertType.INFORMATION, duena, texto).showAndWait();
    }

    /** Error con el detalle técnico (en una línea) para poder reportarlo. */
    static void error(Window duena, String texto, Exception e) {
        String detalle = e == null || e.getMessage() == null ? "" : "\n\n" + e.getMessage();
        alerta(Alert.AlertType.ERROR, duena, texto + detalle).showAndWait();
    }

    static boolean confirmar(Window duena, String texto) {
        Alert a = alerta(Alert.AlertType.CONFIRMATION, duena, texto);
        ButtonType si = new ButtonType(Textos.texto("ui.si"), ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType(Textos.texto("ui.no"), ButtonBar.ButtonData.NO);
        a.getButtonTypes().setAll(si, no);
        return a.showAndWait().filter(b -> b == si).isPresent();
    }

    /** Pregunta con tres opciones: guardar, no guardar, cancelar. Vacío = cancelar. */
    static Optional<Boolean> guardarCambios(Window duena) {
        Alert a = alerta(Alert.AlertType.CONFIRMATION, duena, Textos.texto("ui.preguntaGuardar"));
        ButtonType guardar = new ButtonType(Textos.texto("ui.guardar"), ButtonBar.ButtonData.YES);
        ButtonType noGuardar = new ButtonType(Textos.texto("ui.noGuardar"), ButtonBar.ButtonData.NO);
        ButtonType cancelar = new ButtonType(Textos.texto("ui.cancelar"), ButtonBar.ButtonData.CANCEL_CLOSE);
        a.getButtonTypes().setAll(guardar, noGuardar, cancelar);
        Optional<ButtonType> r = a.showAndWait();
        if (r.isEmpty() || r.get() == cancelar) {
            return Optional.empty();
        }
        return Optional.of(r.get() == guardar);
    }
}
