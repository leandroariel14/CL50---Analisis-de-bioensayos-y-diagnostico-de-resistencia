package ar.gob.inta.cl50.ui;

import javafx.application.Application;
import javafx.stage.Stage;

import ar.gob.inta.cl50.textos.Textos;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Aplicación JavaFX: abre la ventana principal. */
public final class AplicacionCL50 extends Application {

    /** URL de la hoja de estilos. */
    static String estilos() {
        return Objects.requireNonNull(AplicacionCL50.class.getResource("estilos.css")).toExternalForm();
    }

    /** Hay un diálogo de error inesperado a la vista. */
    private boolean dialogoAbierto;

    @Override
    public void start(Stage ventana) {
        // Coma decimal y textos de los controles estándar (calendario, etc.) en español.
        Locale.setDefault(Locale.forLanguageTag("es-AR"));
        ventana.getIcons().add(new javafx.scene.image.Image(
                Objects.requireNonNull(AplicacionCL50.class.getResource("icono.png")).toExternalForm()));
        // Tamaño según la pantalla (en una notebook la ventana fija no entraba) y diálogos
        // siempre dentro de la pantalla.
        AjustePantalla.encajarDialogos();
        // Cualquier error inesperado se muestra: nunca fallar en silencio con resultados viejos.
        // Diferido y de a uno: un error que se repite en cada redibujado no debe abrir diálogos
        // en cadena.
        Thread.currentThread().setUncaughtExceptionHandler((h, ex) -> {
            ex.printStackTrace();
            if (dialogoAbierto) {
                return;
            }
            dialogoAbierto = true;
            javafx.application.Platform.runLater(() -> {
                try {
                    Dialogos.error(ventana, Textos.texto("ui.errorInesperado"),
                            ex instanceof Exception x ? x : new RuntimeException(ex));
                } finally {
                    dialogoAbierto = false;
                }
            });
        });
        VentanaPrincipal v = new VentanaPrincipal(ventana, getHostServices());
        AjustePantalla.ventanaPrincipal(ventana);
        boolean recuperado = v.mostrar();
        List<String> args = getParameters().getRaw();
        // Si se recuperó un respaldo, no abrir encima el archivo del doble clic (se perdería lo
        // recuperado); el usuario lo abre después desde Archivo.
        if (args.size() == 1 && !recuperado) {
            v.abrirArchivo(Path.of(args.getFirst()));
        }
    }
}
