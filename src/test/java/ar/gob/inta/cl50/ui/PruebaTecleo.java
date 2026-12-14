package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.ui.modelo.FilaEditable;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TableView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Simula a un usuario que tipea en la tabla (Tab, Enter), corrige un error, pega desde Excel y
 * deja una fila incompleta. Devuelve el contenido de la tabla como texto, para compararlo.
 * Las teclas se mandan al control que tiene el foco, como haría el teclado real.
 *
 * <p>La usa {@code TecleoTest} (prueba fija) y sirve como herramienta de desarrollo:
 * <pre>java -cp ... ar.gob.inta.cl50.ui.PruebaTecleo milisegundosEntreTeclas [captura.png]</pre>
 */
public final class PruebaTecleo {

    /** Lo que debe quedar en la tabla, fila por fila (concentración/n/muertos/observación). */
    public static final String ESPERADO = "0/60/4/ | 4/361/16/ | 5,8/382/37/ | 8,2/352/89/ | 11/397/142/ | "
            + "16,8/363/189/ | 34,3/180/161/ | 51,4/191/191/ | 70/100// | /// | ";

    private PruebaTecleo() {
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> { });
        int paso = args.length > 0 ? Integer.parseInt(args[0]) : 60;
        String r = correr(paso, args.length > 1 ? new File(args[1]) : null, true);
        System.out.println("TABLA:" + r);
        System.out.println(ESPERADO.equals(r) ? "OK" : "DISTINTO");
        Platform.exit();
    }

    /**
     * Corre la simulación (hay que llamarla fuera del hilo de JavaFX, con la plataforma ya
     * iniciada).
     *
     * @param paso    milisegundos entre teclas
     * @param captura archivo PNG para una captura final, o {@code null}
     * @param pegar   si se prueba también pegar desde el portapapeles
     * @return el contenido de la tabla
     */
    public static String correr(int paso, File captura, boolean pegar) throws Exception {
        CompletableFuture<String> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                iniciar(paso, captura, pegar, resultado);
            } catch (RuntimeException ex) {
                resultado.completeExceptionally(ex);
            }
        });
        return resultado.get(120, TimeUnit.SECONDS);
    }

    @SuppressWarnings("unchecked")
    private static void iniciar(int paso, File captura, boolean pegar, CompletableFuture<String> resultado) {
        Stage s = new Stage();
        new VentanaPrincipal(s, null);
        s.show();
        Scene escena = s.getScene();
        TableView<FilaEditable> tabla = (TableView<FilaEditable>) escena.lookup(".tabla-datos");
        List<Runnable> pasos = new ArrayList<>();
        pasos.add(() -> ir(tabla, 0, 0));
        // Fila 1 (control) y 2 tipeadas; "5,8" con coma; una fila con error (muertos > n).
        teclas(pasos, escena, "0\t60\t4\t\n4\t361\t16\t\n5,8\t382\t999\t\n");
        // Corregir el error: volver a la celda (fila 3, Muertos) y escribir 37.
        pasos.add(() -> ir(tabla, 2, 2));
        teclas(pasos, escena, "37\n");
        String resto = "8,2\t352\t89\r\n11\t397\t142\r\n16,8\t363\t189\r\n34,3\t180\t161\r\n51,4\t191\t191\r\n";
        if (pegar) {
            // Pegar el resto desde "Excel" en la fila 4.
            pasos.add(() -> {
                // Se usa el portapapeles del sistema y enseguida se devuelve lo que había (para no
                // pisarle al usuario lo que tenía copiado cada vez que corren las pruebas).
                Clipboard cb = Clipboard.getSystemClipboard();
                String anterior = cb.hasString() ? cb.getString() : null;
                ClipboardContent cc = new ClipboardContent();
                cc.putString(resto);
                cb.setContent(cc);
                ir(tabla, 3, 0);
                Event.fireEvent(tabla, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.V, false, true, false, false));
                if (anterior != null) {
                    ClipboardContent viejo = new ClipboardContent();
                    viejo.putString(anterior);
                    cb.setContent(viejo);
                } else {
                    cb.clear();
                }
            });
        } else {
            pasos.add(() -> ir(tabla, 3, 0));
            teclas(pasos, escena, resto.replace("\r\n", "\t\n"));
        }
        // Fila incompleta al final (no es error, se avisa).
        pasos.add(() -> ir(tabla, 8, 0));
        teclas(pasos, escena, "70\t100\n");

        Timeline t = new Timeline();
        for (int i = 0; i < pasos.size(); i++) {
            Runnable r = pasos.get(i);
            t.getKeyFrames().add(new KeyFrame(Duration.millis((double) paso * (i + 1)), e -> r.run()));
        }
        // Esperar más que el retardo del recálculo, para que todo se asiente.
        t.getKeyFrames().add(new KeyFrame(Duration.millis((double) paso * pasos.size() + 1500), e -> {
            StringBuilder sb = new StringBuilder();
            for (FilaEditable f : tabla.getItems()) {
                sb.append(String.join("/", f.textos())).append(" | ");
            }
            if (captura != null) {
                try {
                    ImageIO.write(SwingFXUtils.fromFXImage(escena.snapshot(null), null), "png", captura);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            s.close();
            resultado.complete(sb.toString());
        }));
        t.play();
    }

    private static void ir(TableView<FilaEditable> tabla, int fila, int columna) {
        tabla.getSelectionModel().clearAndSelect(fila, tabla.getColumns().get(columna));
        tabla.getFocusModel().focus(fila, tabla.getColumns().get(columna));
        tabla.requestFocus();
    }

    private static void teclas(List<Runnable> pasos, Scene escena, String texto) {
        for (char c : texto.toCharArray()) {
            pasos.add(() -> tecla(escena, c));
        }
    }

    private static void tecla(Scene escena, char c) {
        Node destino = escena.getFocusOwner();
        if (c == '\t' || c == '\n') {
            KeyCode k = c == '\t' ? KeyCode.TAB : KeyCode.ENTER;
            Event.fireEvent(destino, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", k, false, false, false, false));
        } else {
            Event.fireEvent(destino, new KeyEvent(KeyEvent.KEY_TYPED, String.valueOf(c), "", KeyCode.UNDEFINED,
                    false, false, false, false));
        }
    }
}
