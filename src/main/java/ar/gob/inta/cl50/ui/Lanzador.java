package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.persistencia.ArchivoEnsayo;
import ar.gob.inta.cl50.cli.LineaDeComandos;
import javafx.application.Application;

/**
 * Punto de entrada del programa. NO extiende {@code Application} a propósito: así JavaFX puede
 * cargarse desde el classpath (PDFBox y Jackson no son módulos), como se planteó en
 * ESPECIFICACION §11.1.
 *
 * <p>Sin argumentos abre la ventana; con argumentos funciona como línea de comandos
 * ({@code analizar}, {@code pdf}, {@code excel}, {@code ejemplo}, {@code version}).
 */
public final class Lanzador {

    private Lanzador() {
    }

    public static void main(String[] args) {
        // Un solo argumento que es un ensayo (doble clic en un .cl50): abrirlo en la ventana.
        boolean abrirEnsayo = args.length == 1
                && args[0].toLowerCase(java.util.Locale.ROOT).endsWith(ArchivoEnsayo.EXTENSION);
        if (args.length > 0 && !abrirEnsayo) {
            LineaDeComandos.main(args);
        } else {
            Application.launch(AplicacionCL50.class, args);
        }
    }
}
