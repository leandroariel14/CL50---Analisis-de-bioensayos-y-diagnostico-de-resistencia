package ar.gob.inta.cl50.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Herramienta de desarrollo: prueba la lista cerrada de productos (D-028). Agrega "ivermectina",
 * después intenta "ivernectina" y comprueba que avisa del parecido. Usa un nodo de preferencias
 * propio (no toca el del usuario). Argumento opcional: carpeta para capturas.
 */
public final class PruebaProducto {

    private PruebaProducto() {
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("cl50.preferencias", "ar/gob/inta/cl50-prueba-productos");
        Preferences.userRoot().node("ar/gob/inta/cl50-prueba-productos").removeNode();
        String carpeta = args.length > 0 ? args[0] : null;
        Platform.startup(() -> {
            Thread.currentThread().setUncaughtExceptionHandler((t, ex) -> { System.out.println("EXCEPCION: " + ex); ex.printStackTrace(System.out); });
            Stage s = new Stage();
            VentanaPrincipal v = new VentanaPrincipal(s, null);
            s.show();
            SelectorProducto sel = (SelectorProducto) s.getScene().getRoot().lookupAll(".combo-box").stream()
                    .filter(n -> n instanceof SelectorProducto).findFirst().orElseThrow();
            String agregar = sel.getItems().get(sel.getItems().size() - 2);
            List<Runnable> pasos = new ArrayList<>();
            pasos.add(() -> System.out.println("LISTA INICIAL: " + sel.getItems()));
            pasos.add(() -> elegirConMouse(sel, agregar));
            pasos.add(() -> escribirYAceptar("ivermectina", carpeta, "p1-nuevo.png"));
            pasos.add(() -> System.out.println("ELEGIDO: " + sel.getValue() + " | LISTA: " + sel.getItems()));
            pasos.add(() -> elegirConMouse(sel, agregar));
            pasos.add(() -> escribirYAceptar("ivernectina", carpeta, null));
            pasos.add(() -> captura(carpeta, "p2-parecido.png"));
            pasos.add(() -> apretar(ButtonBar.ButtonData.YES));
            pasos.add(() -> System.out.println("TRAS PARECIDO: " + sel.getValue() + " | LISTA: " + sel.getItems()));
            pasos.add(() -> elegirConMouse(sel, "Fipronil"));
            pasos.add(() -> System.out.println("ELEGIDO CON MOUSE: " + sel.getValue()));
            pasos.add(() -> elegirConMouse(sel, agregar));
            pasos.add(() -> escribirYAceptar("cipermetrina", carpeta, null));
            pasos.add(() -> System.out.println("NUEVO: " + sel.getValue() + " | LISTA: " + sel.getItems()));
            // Error de tipeo al agregar, a propósito, y después se corrige (pedido del usuario).
            pasos.add(() -> elegirConMouse(sel, agregar));
            pasos.add(() -> escribirYAceptar("Ivecmetrinaa", carpeta, null));
            pasos.add(() -> System.out.println("CON ERROR: " + sel.getValue() + " | LISTA: " + sel.getItems()));
            pasos.add(() -> elegirConMouse(sel, sel.getItems().getLast()));
            pasos.add(() -> elegirEnDialogo("Ivecmetrinaa"));
            pasos.add(() -> captura(carpeta, "p4-administrar.png"));
            pasos.add(() -> boton("Quitar de la lista"));
            pasos.add(() -> apretar(ButtonBar.ButtonData.OK_DONE));
            pasos.add(() -> boton("Corregir el nombre…"));
            pasos.add(() -> escribirYAceptar("ivermectina", carpeta, null));
            pasos.add(() -> apretar(ButtonBar.ButtonData.YES)); // unir
            pasos.add(() -> System.out.println("CORREGIDO: " + sel.getValue() + " | LISTA: " + sel.getItems()));
            pasos.add(() -> elegirEnDialogo("Cipermetrina"));
            pasos.add(() -> boton("Quitar de la lista"));
            pasos.add(() -> System.out.println("QUITADO: " + sel.getItems()));
            pasos.add(() -> captura(carpeta, "p5-despues.png"));
            pasos.add(() -> apretar(ButtonBar.ButtonData.CANCEL_CLOSE));
            pasos.add(() -> System.out.println("GUARDADO: " + new Preferencias().productos()));
            pasos.add(() -> {
                sel.show();
            });
            pasos.add(() -> {
                captura(carpeta, "p3-lista.png");
                sel.hide();
                try {
                    Preferences.userRoot().node("ar/gob/inta/cl50-prueba-productos").removeNode();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                Platform.exit();
            });
            Timeline t = new Timeline();
            for (int i = 0; i < pasos.size(); i++) {
                Runnable r = pasos.get(i);
                t.getKeyFrames().add(new KeyFrame(Duration.millis(800 + 700 * i), e -> Platform.runLater(r)));
            }
            t.play();
        });
    }

    /** Elige como el usuario: desde la lista desplegada (el camino que falló en la prueba real). */
    private static void elegirConMouse(SelectorProducto sel, String item) {
        sel.show();
        Platform.runLater(() -> Platform.runLater(() -> {
            var lista = (javafx.scene.control.ListView<?>) ((javafx.scene.control.skin.ComboBoxListViewSkin<?>) sel.getSkin())
                    .getPopupContent();
            for (var n : lista.lookupAll(".list-cell")) {
                var c = (javafx.scene.control.ListCell<?>) n;
                if (item.equals(c.getItem())) {
                    var b = c.localToScreen(c.getBoundsInLocal());
                    var r = new javafx.scene.robot.Robot();
                    r.mouseMove(b.getCenterX(), b.getCenterY());
                    r.mouseClick(javafx.scene.input.MouseButton.PRIMARY);
                    return;
                }
            }
            System.out.println("NO ENCONTRE LA CELDA");
        }));
    }

    private static void elegirEnDialogo(String item) {
        DialogPane d = dialogo();
        var lista = (javafx.scene.control.ListView<String>) d.lookup(".list-view");
        lista.getSelectionModel().select(item);
    }

    private static void boton(String texto) {
        DialogPane d = dialogo();
        for (var n : d.lookupAll(".button")) {
            if (n instanceof Button b && texto.equals(b.getText())) {
                b.fire();
                return;
            }
        }
        System.out.println("NO ENCONTRE EL BOTON " + texto);
    }

    private static DialogPane dialogo() {
        List<Window> ws = new ArrayList<>(Window.getWindows());
        java.util.Collections.reverse(ws);
        for (Window w : ws) {
            if (w.getScene() != null && w.getScene().getRoot() instanceof DialogPane d) {
                return d;
            }
        }
        return null;
    }

    private static void escribirYAceptar(String texto, String carpeta, String png) {
        DialogPane d = dialogo();
        TextField campo = (TextField) d.lookup(".text-field");
        campo.setText(texto);
        captura(carpeta, png);
        ((Button) d.lookupButton(d.getButtonTypes().stream()
                .filter(b -> b.getButtonData() == ButtonBar.ButtonData.OK_DONE).findFirst().orElseThrow())).fire();
    }

    private static void apretar(ButtonBar.ButtonData tipo) {
        DialogPane d = dialogo();
        System.out.println("AVISO: " + d.getContentText());
        ((Button) d.lookupButton(d.getButtonTypes().stream()
                .filter(b -> b.getButtonData() == tipo).findFirst().orElseThrow())).fire();
    }

    private static void captura(String carpeta, String nombre) {
        if (carpeta == null || nombre == null) {
            return;
        }
        List<Window> ws = new ArrayList<>(Window.getWindows());
        java.util.Collections.reverse(ws);
        for (Window w : ws) {
            if (w.getScene() != null && w.getScene().getRoot() instanceof DialogPane) {
                guardar(w, carpeta + "/" + nombre);
                return;
            }
        }
        Window principal = Window.getWindows().getFirst();
        guardar(principal, carpeta + "/" + nombre);
    }

    private static void guardar(Window w, String archivo) {
        try {
            ImageIO.write(SwingFXUtils.fromFXImage(w.getScene().snapshot(null), null), "png", new File(archivo));
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}
