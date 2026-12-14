package ar.gob.inta.cl50.ui;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ScrollPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.io.File;
import java.nio.file.Path;

/** Herramienta de desarrollo: abre un ensayo, despliega todos los paneles y captura la columna izquierda. */
public final class CapturaOpciones {

    private CapturaOpciones() {
    }

    public static void main(String[] args) {
        Platform.startup(() -> {
            Stage s = new Stage();
            VentanaPrincipal v = new VentanaPrincipal(s, null);
            s.show();
            v.abrirArchivo(Path.of(args[0]));
            PauseTransition p0 = new PauseTransition(Duration.seconds(1));
            p0.setOnFinished(e0 -> s.getScene().getRoot().lookupAll("*").forEach(n -> {
                if (n instanceof TitledPane t) {
                    t.setExpanded(true);
                }
            }));
            p0.play();
            PauseTransition p = new PauseTransition(Duration.seconds(3));
            p.setOnFinished(e -> {
                try {
                    var izq = (ScrollPane) s.getScene().getRoot().lookupAll(".scroll-pane").iterator().next();
                    var img = izq.getContent().snapshot(null, null);
                    ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", new File(args[1]));
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                Platform.exit();
            });
            p.play();
        });
    }
}
