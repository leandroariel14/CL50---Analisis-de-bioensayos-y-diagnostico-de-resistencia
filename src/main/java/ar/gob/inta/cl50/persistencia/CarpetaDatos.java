package ar.gob.inta.cl50.persistencia;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import java.util.Locale;

/**
 * Carpeta de datos de la aplicación (biblioteca de referencias, autoguardado). Es la habitual de
 * cada sistema y NO la de los ensayos: el autoguardado no va junto al archivo, que suele estar en
 * OneDrive (ESPECIFICACION §5.3).
 *
 * <ul>
 *   <li>Windows: {@code %APPDATA%\CL50}</li>
 *   <li>macOS: {@code ~/Library/Application Support/CL50}</li>
 *   <li>Linux: {@code ~/.local/share/cl50}</li>
 * </ul>
 */
public final class CarpetaDatos {

    private CarpetaDatos() {
    }

    public static Path carpeta() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String home = System.getProperty("user.home");
        if (os.contains("win")) {
            String appdata = System.getenv("APPDATA");
            return Path.of(appdata != null ? appdata : home, "CL50");
        }
        if (os.contains("mac")) {
            return Path.of(home, "Library", "Application Support", "CL50");
        }
        String xdg = System.getenv("XDG_DATA_HOME");
        return xdg != null && !xdg.isBlank() ? Path.of(xdg, "cl50") : Path.of(home, ".local", "share", "cl50");
    }

    private static final String PREFIJO = "autoguardado-";

    /**
     * Archivo de autoguardado de ESTA ventana de CL50. Lleva el número de proceso en el nombre: si
     * hay dos ventanas abiertas, cada una tiene su respaldo y una no ofrece "recuperar" el trabajo
     * en curso de la otra (revisión de la fase 3, I7).
     */
    public static Path autoguardado() {
        return carpeta().resolve(PREFIJO + ProcessHandle.current().pid() + ArchivoEnsayo.EXTENSION);
    }

    /** Archivo donde se anota de qué ensayo es el respaldo (para recuperarlo con su nombre). */
    public static Path origenDe(Path autoguardado) {
        return autoguardado.resolveSibling(autoguardado.getFileName() + ".origen");
    }

    /**
     * Respaldos que quedaron de sesiones que ya no están abiertas (el programa se cerró de golpe):
     * los de procesos que ya no existen, más el nombre antiguo sin número.
     */
    public static List<Path> autoguardadosHuerfanos() {
        List<Path> lista = new ArrayList<>();
        try (Stream<Path> s = Files.list(carpeta())) {
            s.filter(p -> p.getFileName().toString().endsWith(ArchivoEnsayo.EXTENSION)).forEach(p -> {
                String n = p.getFileName().toString();
                if (n.equals("autoguardado" + ArchivoEnsayo.EXTENSION)) {
                    lista.add(p);
                } else if (n.startsWith(PREFIJO)) {
                    String num = n.substring(PREFIJO.length(), n.length() - ArchivoEnsayo.EXTENSION.length());
                    try {
                        long pid = Long.parseLong(num);
                        if (pid != ProcessHandle.current().pid() && ProcessHandle.of(pid).map(ProcessHandle::isAlive)
                                .orElse(false) == Boolean.FALSE) {
                            lista.add(p);
                        }
                    } catch (NumberFormatException ex) {
                        // No es un respaldo nuestro.
                    }
                }
            });
        } catch (IOException ex) {
            // Sin carpeta: no hay respaldos.
        }
        return lista;
    }
}
