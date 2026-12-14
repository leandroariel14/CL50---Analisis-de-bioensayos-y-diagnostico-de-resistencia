package ar.gob.inta.cl50.ui;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.io.File;
import java.nio.file.Path;

/**
 * Herramienta de desarrollo (no es una prueba automática): abre la ventana con un ensayo y guarda
 * una captura en PNG, para revisar la interfaz sin intervención.
 *
 * <pre>java -cp ... ar.gob.inta.cl50.ui.CapturaVentana ensayo.cl50 captura.png [ancho alto]</pre>
 */
public final class CapturaVentana {

    private CapturaVentana() {
    }

    public static void main(String[] args) {
        Platform.startup(() -> {
            Stage s = new Stage();
            VentanaPrincipal v = new VentanaPrincipal(s, null);
            if (args.length > 3) {
                s.setWidth(Double.parseDouble(args[2]));
                s.setHeight(Double.parseDouble(args[3]));
            }
            s.show();
            if (!args[0].equals("-")) {
                v.abrirArchivo(Path.of(args[0]));
            }
            PauseTransition p = new PauseTransition(Duration.seconds(2));
            p.setOnFinished(e -> {
                try {
                    WritableImage img = s.getScene().snapshot(null);
                    ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", new File(args[1]));
                    // Además, el panel de resultados completo (aunque no entre en la pantalla).
                    var panel = s.getScene().lookup(".panel-resultados");
                    if (panel != null) {
                        WritableImage todo = panel.snapshot(null, null);
                        ImageIO.write(SwingFXUtils.fromFXImage(todo, null), "png",
                                new File(args[1].replace(".png", "-resultados.png")));
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                Platform.exit();
            });
            p.play();
        });
    }
}
