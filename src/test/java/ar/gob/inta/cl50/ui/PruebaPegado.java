package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.ui.modelo.FilaEditable;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.control.TableView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.util.Duration;

/** Herramienta de desarrollo: pega texto con espacios (como un archivo del software de referencia), luego Ctrl+A y Supr. */
public final class PruebaPegado {

    private PruebaPegado() {
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        Platform.startup(() -> {
            Stage s = new Stage();
            new VentanaPrincipal(s, null);
            s.show();
            TableView<FilaEditable> t = (TableView<FilaEditable>) s.getScene().lookup(".tabla-datos");
            String anterior = Clipboard.getSystemClipboard().getString();
            Runnable mostrar = () -> {
                StringBuilder sb = new StringBuilder();
                t.getItems().forEach(f -> sb.append(String.join("/", f.textos())).append(" | "));
                System.out.println(sb);
            };
            Timeline tl = new Timeline(
                    new KeyFrame(Duration.millis(500), e -> {
                        ClipboardContent cc = new ClipboardContent();
                        cc.putString("0     63   4\r\n4.0   305 14\r\n5.8   223 20\r\n43.96 128 102 lote 2\r\n");
                        Clipboard.getSystemClipboard().setContent(cc);
                        t.getSelectionModel().clearAndSelect(0, t.getColumns().getFirst());
                        t.getFocusModel().focus(0, t.getColumns().getFirst());
                        t.requestFocus();
                        Event.fireEvent(t, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.V, false, true, false, false));
                    }),
                    new KeyFrame(Duration.millis(900), e -> {
                        System.out.print("PEGADO:  ");
                        mostrar.run();
                        Event.fireEvent(t, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.A, false, true, false, false));
                    }),
                    new KeyFrame(Duration.millis(1200), e -> Event.fireEvent(t,
                            new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DELETE, false, false, false, false))),
                    new KeyFrame(Duration.millis(1600), e -> {
                        System.out.print("BORRADO: ");
                        mostrar.run();
                        Event.fireEvent(t, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.Z, false, true, false, false));
                    }),
                    new KeyFrame(Duration.millis(2000), e -> {
                        System.out.print("DESHECHO:");
                        mostrar.run();
                        if (anterior != null) {
                            ClipboardContent cc = new ClipboardContent();
                            cc.putString(anterior);
                            Clipboard.getSystemClipboard().setContent(cc);
                        }
                        Platform.exit();
                    }));
            tl.play();
        });
    }
}
