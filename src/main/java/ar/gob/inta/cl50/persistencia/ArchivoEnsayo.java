package ar.gob.inta.cl50.persistencia;

import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.datos.Ensayo;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Lectura y escritura del archivo de ensayo {@code .cl50} (ESPECIFICACION §5.3).
 *
 * <ul>
 *   <li>Formato: JSON en UTF-8, legible, con {@code versionFormato}.</li>
 *   <li>Escritura atómica: se escribe un archivo temporal en la misma carpeta y se renombra.
 *       Importante porque los ensayos suelen estar en OneDrive: nunca queda un archivo a medio
 *       escribir.</li>
 *   <li>Campos desconocidos se ignoran al leer, para poder abrir archivos de versiones más
 *       nuevas (con aviso de la interfaz si {@code versionFormato} es mayor).</li>
 * </ul>
 */
public final class ArchivoEnsayo {

    /** Extensión de los archivos de ensayo. */
    public static final String EXTENSION = ".cl50";

    private static final ObjectMapper JSON = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            // "n": 10.7 debe ser un error, no truncarse a 10 (§8.1; revisión, hallazgo 12).
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(SerializationFeature.INDENT_OUTPUT)
            // Los campos vacíos (p. ej. el borrador de una población) no se escriben.
            .serializationInclusion(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
            .build();

    /** Mapper canónico para la huella: claves ordenadas, sin sangría. */
    private static final ObjectMapper CANONICO = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .build();

    private ArchivoEnsayo() {
    }

    /**
     * Archivo que no se pudo interpretar como ensayo. El mensaje está en español; el detalle
     * técnico de Jackson queda como causa.
     */
    public static final class ArchivoInvalido extends IOException {
        public ArchivoInvalido(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }

    /**
     * Lee un ensayo.
     *
     * @throws ArchivoInvalido si no es un ensayo válido o es de una versión más nueva de CL50
     */
    public static Ensayo leer(Path archivo) throws IOException {
        return desdeTexto(Files.readString(archivo, StandardCharsets.UTF_8));
    }

    /** Convierte un ensayo a texto JSON. */
    public static String aTexto(Ensayo ensayo) throws IOException {
        return JSON.writeValueAsString(ensayo);
    }

    /** Lee un ensayo desde texto JSON. */
    public static Ensayo desdeTexto(String json) throws IOException {
        Ensayo e;
        try {
            e = JSON.readValue(json, Ensayo.class);
        } catch (com.fasterxml.jackson.core.JacksonException ex) {
            throw new ArchivoInvalido(Textos.texto("archivo.danado"), ex);
        }
        if (e.versionFormato() > Ensayo.VERSION_FORMATO) {
            throw new ArchivoInvalido(Textos.texto("archivo.versionNueva", e.versionFormato()), null);
        }
        if (e.versionFormato() < 1 || e.poblaciones().isEmpty()) {
            throw new ArchivoInvalido(Textos.texto("archivo.incompleto"), null);
        }
        return e;
    }

    /** Guarda un ensayo de forma atómica. */
    public static void guardar(Ensayo ensayo, Path archivo) throws IOException {
        Path destino = archivo.toAbsolutePath();
        Path carpeta = destino.getParent();
        Files.createDirectories(carpeta);
        Path temporal = Files.createTempFile(carpeta, ".guardando-", ".tmp");
        try {
            Files.writeString(temporal, aTexto(ensayo), StandardCharsets.UTF_8);
            try {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    /**
     * Huella corta (12 caracteres hexadecimales de SHA-256) de las poblaciones (con sus nombres
     * y observaciones de fila), las opciones, la referencia, el criterio y la versión del motor.
     * Va al pie del informe PDF para trazabilidad (§10.1): si dos informes tienen la misma
     * huella, salieron de los mismos datos con la misma versión. No incluye el resumen ni los
     * datos generales (título, fecha, observaciones generales).
     */
    public static String huella(Ensayo ensayo, String versionMotor) {
        ObjectNode nodo = CANONICO.createObjectNode();
        nodo.set("opciones", CANONICO.valueToTree(ensayo.opciones()));
        com.fasterxml.jackson.databind.node.ArrayNode pobs = CANONICO.valueToTree(ensayo.poblaciones());
        // El borrador (filas sin validar) no se analiza: no forma parte de la huella.
        pobs.forEach(p -> ((ObjectNode) p).remove("borrador"));
        nodo.set("poblaciones", pobs);
        JsonNode ref = CANONICO.valueToTree(ensayo.referencia());
        nodo.set("referencia", ref);
        nodo.put("criterio", ensayo.criterio().name());
        nodo.put("versionMotor", versionMotor);
        try {
            byte[] bytes = CANONICO.writeValueAsBytes(nodo);
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes);
            return HexFormat.of().formatHex(hash, 0, 6);
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
