package ar.gob.inta.cl50.ui;

import javafx.collections.ListChangeListener;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * Que la ventana y los diálogos entren siempre en la pantalla.
 *
 * <p>Por qué: la ventana se abría siempre de 1280 × 820. En una notebook (1366 × 768, o 1920 × 1080
 * con la escala de Windows al 150 %) quedaba más grande que la pantalla, con la barra de título
 * por encima del borde: no se podía arrastrar ni se veía el menú (lo mostró un video de la
 * prueba en el laboratorio). Ahora se mide la pantalla al abrir: si la ventana entra, se centra;
 * si no, se abre maximizada. Los diálogos se achican y se mueven para quedar adentro.
 */
final class AjustePantalla {

    /** Tamaño cómodo de la ventana principal (con su borde y barra de título). */
    static final double ANCHO = 1296;
    static final double ALTO = 860;
    static final double MIN_ANCHO = 900;
    static final double MIN_ALTO = 600;

    private AjustePantalla() {
    }

    /** Dónde y cómo abrir la ventana principal en una pantalla con esa zona útil. */
    record Ubicacion(double x, double y, double ancho, double alto, double minAncho, double minAlto,
                     boolean maximizada) {
    }

    /** @param util la zona útil de la pantalla (sin la barra de tareas) */
    static Ubicacion calcular(Rectangle2D util) {
        boolean maximizada = util.getWidth() < ANCHO || util.getHeight() < ALTO;
        double ancho = Math.min(ANCHO, util.getWidth());
        double alto = Math.min(ALTO, util.getHeight());
        return new Ubicacion(util.getMinX() + (util.getWidth() - ancho) / 2,
                util.getMinY() + (util.getHeight() - alto) / 2, ancho, alto,
                Math.min(MIN_ANCHO, util.getWidth()), Math.min(MIN_ALTO, util.getHeight()), maximizada);
    }

    /** Ubica la ventana principal antes de mostrarla. */
    static void ventanaPrincipal(Stage s) {
        Ubicacion u = calcular(Screen.getPrimary().getVisualBounds());
        s.setMinWidth(u.minAncho());
        s.setMinHeight(u.minAlto());
        s.setWidth(u.ancho());
        s.setHeight(u.alto());
        s.setX(u.x());
        s.setY(u.y());
        s.setMaximized(u.maximizada());
    }

    /** A partir de ahora, cada ventana que se abra (diálogos) se encaja en su pantalla. */
    static void encajarDialogos() {
        Window.getWindows().addListener((ListChangeListener<Window>) c -> {
            while (c.next()) {
                for (Window w : c.getAddedSubList()) {
                    // Solo ventanas y diálogos: las listas desplegables, menús y carteles de
                    // ayuda (PopupWindow) se ubican solos junto a su control.
                    if (!(w instanceof Stage)) {
                        continue;
                    }
                    w.addEventHandler(WindowEvent.WINDOW_SHOWN, e -> encajar(w));
                }
            }
        });
    }

    /** Achica la ventana si no entra y la mueve para que la barra de título quede a la vista. */
    static void encajar(Window w) {
        if (w instanceof Stage st && (st.isMaximized() || st.isFullScreen())) {
            return;
        }
        Rectangle2D util = pantallaDe(w).getVisualBounds();
        Rectangle2D r = encajado(new Rectangle2D(w.getX(), w.getY(), w.getWidth(), w.getHeight()), util);
        if (r.getWidth() != w.getWidth()) {
            w.setWidth(r.getWidth());
        }
        if (r.getHeight() != w.getHeight()) {
            w.setHeight(r.getHeight());
        }
        w.setX(r.getMinX());
        w.setY(r.getMinY());
    }

    /** El rectángulo {@code r} achicado y movido para que entre entero en {@code util}. */
    static Rectangle2D encajado(Rectangle2D r, Rectangle2D util) {
        double ancho = Math.min(r.getWidth(), util.getWidth());
        double alto = Math.min(r.getHeight(), util.getHeight());
        double x = Math.max(util.getMinX(), Math.min(r.getMinX(), util.getMaxX() - ancho));
        double y = Math.max(util.getMinY(), Math.min(r.getMinY(), util.getMaxY() - alto));
        return new Rectangle2D(x, y, ancho, alto);
    }

    private static Screen pantallaDe(Window w) {
        List<Screen> s = Screen.getScreensForRectangle(w.getX(), w.getY(),
                Math.max(1, w.getWidth()), Math.max(1, w.getHeight()));
        return s.isEmpty() ? Screen.getPrimary() : s.getFirst();
    }
}
