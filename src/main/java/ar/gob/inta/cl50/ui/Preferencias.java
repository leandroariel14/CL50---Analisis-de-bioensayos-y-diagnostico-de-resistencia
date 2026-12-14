package ar.gob.inta.cl50.ui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Preferencias del usuario guardadas por el sistema: ensayos recientes, la lista de productos y la
 * última carpeta usada.
 */
final class Preferencias {

    private static final int MAX_RECIENTES = 10;
    private static final String SEPARADOR = "\n";
    /** Nodo de preferencias; las herramientas de prueba usan otro para no tocar el del usuario. */
    private final Preferences p = Preferences.userRoot().node(System.getProperty("cl50.preferencias", "ar/gob/inta/cl50"));

    List<Path> recientes() {
        List<Path> lista = new ArrayList<>();
        for (String s : p.get("recientes", "").split(SEPARADOR)) {
            if (!s.isBlank() && Files.exists(Path.of(s))) {
                lista.add(Path.of(s));
            }
        }
        return lista;
    }

    void agregarReciente(Path archivo) {
        List<String> lista = new ArrayList<>(recientes().stream().map(Path::toString).toList());
        lista.remove(archivo.toAbsolutePath().toString());
        lista.addFirst(archivo.toAbsolutePath().toString());
        p.put("recientes", String.join(SEPARADOR, lista.subList(0, Math.min(MAX_RECIENTES, lista.size()))));
    }

    /**
     * Lista cerrada de productos (D-028). Clave nueva a propósito: la lista vieja ("productos")
     * guardaba lo que se escribía a mano, errores de tipeo incluidos, y no se arrastra.
     */
    List<String> productos() {
        List<String> lista = new ArrayList<>();
        for (String s : p.get("catalogoProductos", "").split(SEPARADOR)) {
            if (!s.isBlank()) {
                lista.add(s);
            }
        }
        return lista;
    }

    /** Guarda la lista completa de productos (la lista cerrada de {@link SelectorProducto}). */
    void guardarProductos(List<String> productos) {
        p.put("catalogoProductos", String.join(SEPARADOR, productos));
    }

    Path ultimaCarpeta() {
        String s = p.get("ultimaCarpeta", System.getProperty("user.home"));
        Path c = Path.of(s);
        return Files.isDirectory(c) ? c : Path.of(System.getProperty("user.home"));
    }

    void ultimaCarpeta(Path carpeta) {
        if (carpeta != null) {
            p.put("ultimaCarpeta", carpeta.toAbsolutePath().toString());
        }
    }
}
