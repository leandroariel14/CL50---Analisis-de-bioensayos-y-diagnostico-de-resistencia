package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.persistencia.ArchivoEnsayo;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.control.Dialog;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.io.File;
import java.nio.file.Path;

/**
 * Herramienta de desarrollo: muestra los diálogos de referencia y de revisión con un ensayo y
 * guarda capturas en PNG.
 *
 * <pre>java -cp ... ar.gob.inta.cl50.ui.CapturaDialogos ensayo.cl50 carpetaSalida</pre>
 */
public final class CapturaDialogos {

    private CapturaDialogos() {
    }

    public static void main(String[] args) throws Exception {
        var ensayo = ArchivoEnsayo.leer(Path.of(args[0]));
        Platform.startup(() -> {
            Stage s = new Stage();
            s.setScene(new javafx.scene.Scene(new javafx.scene.layout.Pane(), 200, 100));
            s.show();
            Dialog<?> ref = new DialogoReferencia(s, ensayo.referencia(), "Ivermectina", "ppm");
            Dialog<?> refNueva = new DialogoReferencia(s, null, "Ivermectina", "ppm");
            Dialog<?> rev = new DialogoRevision(s, ensayo);
            ref.show();
            refNueva.show();
            rev.show();
            PauseTransition p = new PauseTransition(Duration.seconds(1.5));
            p.setOnFinished(e -> {
                guardar(ref, args[1] + "/dlg-ref.png");
                guardar(refNueva, args[1] + "/dlg-ref-nueva.png");
                guardar(rev, args[1] + "/dlg-revision.png");
                Platform.exit();
            });
            p.play();
        });
    }

    private static void guardar(Dialog<?> d, String archivo) {
        try {
            var img = d.getDialogPane().getScene().snapshot(null);
            ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", new File(archivo));
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}
