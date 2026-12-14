package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.persistencia.BibliotecaReferencias;
import ar.gob.inta.cl50.textos.Textos;
import javafx.application.Platform;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextInputDialog;

import java.io.IOException;
import java.util.Comparator;
import java.util.Optional;

/**
 * Producto elegido de una LISTA CERRADA, en vez de escrito a mano (ESPECIFICACION §4.2, D-028).
 *
 * <p>Por qué: con el producto escrito a mano, un error de tipeo ("ivernectina") hacía que el
 * ensayo no se pudiera comparar con la referencia ("Ivermectina"). Ahora el producto se escribe
 * una sola vez, con "Agregar producto…", y desde entonces se elige de la lista, igual en el
 * ensayo y en la referencia. Al agregar, si el nombre se parece a uno que ya está, se pregunta.
 *
 * <p>La lista es una sola para toda la aplicación (se guarda en las preferencias del usuario y
 * suma los productos de la biblioteca de referencias).
 */
final class SelectorProducto extends ComboBox<String> {

    /** Opciones especiales al final de la lista. */
    private static final String AGREGAR = Textos.texto("ui.productoAgregar");
    private static final String ADMINISTRAR = Textos.texto("ui.productoAdministrar");

    /** Selectores abiertos (para aplicarles una corrección de nombre). */
    private static final java.util.Set<SelectorProducto> vivos =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    /** Avisos de corrección de nombre (la ventana corrige la referencia del ensayo abierto). */
    private static final java.util.List<java.util.function.BiConsumer<String, String>> alRenombrar =
            new java.util.ArrayList<>();

    private static ObservableList<String> catalogo;
    /** Productos que solo vienen de un archivo abierto: se muestran, pero no se guardan. */
    private static final java.util.Set<String> temporales = new java.util.HashSet<>();

    private final StringProperty valor;
    private boolean sincronizando;
    /** Referencia fuerte al oyente (la lista es compartida; el oyente es débil para no retener ventanas cerradas). */
    private final javafx.collections.ListChangeListener<String> oyente;

    /** @param valor el producto (se mantiene sincronizado en los dos sentidos) */
    SelectorProducto(StringProperty valor) {
        this.valor = valor;
        setEditable(false);
        setMaxWidth(Double.MAX_VALUE);
        setPromptText(Textos.texto("ui.productoElegir"));
        // La opción "Agregar" se distingue de los productos (azul y en cursiva).
        setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(String item, boolean vacio) {
                super.updateItem(item, vacio);
                setText(vacio ? null : item);
                setStyle(!vacio && (AGREGAR.equals(item) || ADMINISTRAR.equals(item)) ? "-fx-text-fill: #1f6fb2; -fx-font-style: italic;" : "");
            }
        });
        ObservableList<String> items = FXCollections.observableArrayList();
        setItems(items);
        Runnable rearmar = () -> {
            sincronizando = true;
            try {
                items.setAll(catalogo());
                items.add(AGREGAR);
                items.add(ADMINISTRAR);
                setValue(textoValor());
            } finally {
                sincronizando = false;
            }
        };
        oyente = c -> rearmar.run();
        catalogo().addListener(new javafx.collections.WeakListChangeListener<>(oyente));
        rearmar.run();
        vivos.add(this);

        valor.addListener((o, antes, ahora) -> {
            if (sincronizando) {
                return;
            }
            // Producto que llega de un archivo abierto: si no está en la lista se muestra, pero
            // no se guarda en la lista (podría tener un error de tipeo de antes de la lista
            // cerrada; el panel de resultados ofrece corregirlo si se parece a otro).
            if (ahora != null && !ahora.isBlank() && buscar(ahora).isEmpty()) {
                agregarSinGuardar(ahora.strip());
                temporales.add(ahora.strip().toLowerCase(Textos.LOCALE));
            }
            sincronizando = true;
            try {
                setValue(textoValor());
            } finally {
                sincronizando = false;
            }
        });
        valueProperty().addListener((o, antes, ahora) -> {
            if (sincronizando) {
                return;
            }
            if (AGREGAR.equals(ahora) || ADMINISTRAR.equals(ahora)) {
                // Volver al valor anterior y abrir el diálogo DESPUÉS: cambiar el valor dentro de
                // este aviso, mientras la lista desplegada todavía procesa el clic, hace fallar a
                // JavaFX (IndexOutOfBoundsException en la selección de la lista).
                Platform.runLater(() -> {
                    sincronizando = true;
                    try {
                        setValue(textoValor());
                    } finally {
                        sincronizando = false;
                    }
                    if (AGREGAR.equals(ahora)) {
                        agregarNuevo();
                    } else {
                        new DialogoProductos(getScene() == null ? null : getScene().getWindow()).showAndWait();
                    }
                });
            } else {
                valor.set(ahora == null ? "" : ahora);
            }
        });
    }

    private String textoValor() {
        String v = valor.get();
        if (v == null || v.isBlank()) {
            return null;
        }
        return buscar(v).orElse(v.strip());
    }

    /** Pide el nombre de un producto nuevo, avisa si se parece a uno existente y lo agrega. */
    private void agregarNuevo() {
        TextInputDialog d = new TextInputDialog();
        d.initOwner(getScene() == null ? null : getScene().getWindow());
        d.setTitle("CL50");
        d.setHeaderText(Textos.texto("ui.productoNuevoTitulo"));
        d.setContentText(Textos.texto("ui.productoNuevoCampo"));
        d.getDialogPane().getStylesheets().add(AplicacionCL50.estilos());
        Optional<String> r = d.showAndWait().map(String::strip).filter(s -> !s.isEmpty());
        if (r.isEmpty()) {
            return;
        }
        String nuevo = mayuscula(r.get());
        Optional<String> igual = buscar(nuevo);
        if (igual.isPresent()) {
            valor.set(igual.get());
            return;
        }
        Optional<String> parecido = catalogo().stream().filter(x -> Parecidos.casiIguales(x, nuevo)).findFirst();
        if (parecido.isPresent()) {
            Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                    Textos.texto("ui.productoParecidoAlAgregar", nuevo, parecido.get()));
            a.initOwner(d.getOwner());
            a.setHeaderText(null);
            a.setTitle("CL50");
            a.getDialogPane().getStylesheets().add(AplicacionCL50.estilos());
            ButtonType usar = new ButtonType(Textos.texto("ui.productoUsarExistente", parecido.get()),
                    ButtonBar.ButtonData.YES);
            ButtonType agregar = new ButtonType(Textos.texto("ui.productoAgregarIgual", nuevo),
                    ButtonBar.ButtonData.OTHER);
            a.getButtonTypes().setAll(usar, agregar, ButtonType.CANCEL);
            Optional<ButtonType> b = a.showAndWait();
            if (b.isEmpty() || b.get() == ButtonType.CANCEL) {
                return;
            }
            if (b.get() == usar) {
                valor.set(parecido.get());
                return;
            }
        }
        agregarAlCatalogo(nuevo);
        valor.set(nuevo);
    }

    // ------------------------------------------------------------------ lista compartida

    /** La lista de productos (se arma una vez: preferencias + biblioteca de referencias). */
    static ObservableList<String> catalogo() {
        if (catalogo == null) {
            catalogo = FXCollections.observableArrayList();
            for (String s : new Preferencias().productos()) {
                agregarSinGuardar(s);
            }
            try {
                for (var ref : BibliotecaReferencias.delUsuario().listar()) {
                    if (ref.producto() != null && !ref.producto().isBlank()) {
                        agregarSinGuardar(ref.producto().strip());
                    }
                }
            } catch (IOException | RuntimeException ex) {
                // Sin biblioteca legible, la lista queda con los productos guardados.
            }
        }
        return catalogo;
    }

    /** Agrega a la lista y la guarda en las preferencias. */
    static void agregarAlCatalogo(String producto) {
        if (producto == null || producto.isBlank()) {
            return;
        }
        temporales.remove(producto.strip().toLowerCase(Textos.LOCALE));
        agregarSinGuardar(producto.strip());
        guardar();
    }

    private static void guardar() {
        new Preferencias().guardarProductos(catalogo().stream()
                .filter(x -> !temporales.contains(x.toLowerCase(Textos.LOCALE))).toList());
    }

    /** Para que la ventana corrija también la referencia del ensayo abierto. */
    static void alRenombrar(java.util.function.BiConsumer<String, String> aviso) {
        alRenombrar.add(aviso);
    }

    /**
     * Corrige el nombre de un producto (o lo une con uno existente) en la lista, en el ensayo
     * abierto y en las referencias de la biblioteca. Sin esto, un error de tipeo al agregar
     * quedaba para siempre en la lista cerrada.
     *
     * @return las referencias de la biblioteca que se corrigieron
     */
    static java.util.List<String> renombrar(String viejo, String nuevo) throws IOException {
        // Orden: primero agregar el nuevo, después mover a los que usan el viejo, al final
        // quitar el viejo (así nunca queda un selector con un valor fuera de la lista).
        agregarAlCatalogo(nuevo);
        for (SelectorProducto s : new java.util.ArrayList<>(vivos)) {
            if (s.valor.get() != null && s.valor.get().strip().equalsIgnoreCase(viejo)) {
                s.valor.set(nuevo);
            }
        }
        for (var aviso : alRenombrar) {
            aviso.accept(viejo, nuevo);
        }
        java.util.List<String> corregidas = new java.util.ArrayList<>();
        BibliotecaReferencias b = BibliotecaReferencias.delUsuario();
        for (var r : b.listar()) {
            if (r.producto() != null && r.producto().strip().equalsIgnoreCase(viejo)) {
                b.guardar(new ar.gob.inta.cl50.datos.ReferenciaResistencia(r.nombre(), nuevo, r.unidad(),
                        r.tipo(), r.datos(), r.publicados()));
                corregidas.add(r.nombre());
            }
        }
        if (!viejo.equalsIgnoreCase(nuevo)) {
            catalogo().removeIf(x -> x.equalsIgnoreCase(viejo));
            temporales.remove(viejo.toLowerCase(Textos.LOCALE));
        }
        guardar();
        return corregidas;
    }

    /**
     * Quita un producto de la lista si nadie lo usa.
     *
     * @return el motivo por el que no se puede quitar, o vacío si se quitó
     */
    static Optional<String> quitar(String producto) {
        for (SelectorProducto s : vivos) {
            // Solo los que están a la vista (un diálogo ya cerrado no cuenta).
            if (s.getScene() != null && s.getScene().getWindow() != null && s.getScene().getWindow().isShowing()
                    && s.valor.get() != null && s.valor.get().strip().equalsIgnoreCase(producto)) {
                return Optional.of(Textos.texto("ui.productoEnUsoEnsayo", producto));
            }
        }
        try {
            for (var r : BibliotecaReferencias.delUsuario().listar()) {
                if (r.producto() != null && r.producto().strip().equalsIgnoreCase(producto)) {
                    return Optional.of(Textos.texto("ui.productoEnUsoReferencia", producto, r.nombre()));
                }
            }
        } catch (IOException | RuntimeException ex) {
            // Biblioteca ilegible: no impide quitar.
        }
        catalogo().removeIf(x -> x.equalsIgnoreCase(producto));
        temporales.remove(producto.toLowerCase(Textos.LOCALE));
        guardar();
        return Optional.empty();
    }

    private static void agregarSinGuardar(String producto) {
        if (catalogo.stream().noneMatch(x -> x.equalsIgnoreCase(producto))) {
            catalogo.add(producto);
            FXCollections.sort(catalogo, Comparator.comparing(s -> s.toLowerCase(Textos.LOCALE)));
        }
    }

    /** El producto de la lista con ese nombre (sin distinguir mayúsculas). */
    private static Optional<String> buscar(String nombre) {
        String n = nombre.strip();
        return catalogo().stream().filter(x -> x.equalsIgnoreCase(n)).findFirst();
    }

    static String mayuscula(String s) {
        return s.substring(0, 1).toUpperCase(Textos.LOCALE) + s.substring(1);
    }
}
