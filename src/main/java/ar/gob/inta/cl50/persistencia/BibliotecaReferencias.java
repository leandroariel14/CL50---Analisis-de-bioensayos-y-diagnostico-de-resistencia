package ar.gob.inta.cl50.persistencia;

import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.datos.ReferenciaResistencia;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Biblioteca local de cepas de referencia (ESPECIFICACION §5.2): un archivo
 * {@code .cl50ref} (JSON) por referencia, en la carpeta de datos del usuario. Se pueden copiar
 * entre computadoras con "Exportar" / "Importar".
 *
 * <p>La app no trae referencias precargadas (§9.2): el laboratorio carga las suyas.
 */
public final class BibliotecaReferencias {

    /** Extensión de los archivos de referencia. */
    public static final String EXTENSION = ".cl50ref";

    private static final ObjectMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    private final Path carpeta;

    public BibliotecaReferencias(Path carpeta) {
        this.carpeta = carpeta;
    }

    /** Biblioteca en la carpeta de datos del usuario. */
    public static BibliotecaReferencias delUsuario() {
        return new BibliotecaReferencias(CarpetaDatos.carpeta().resolve("referencias"));
    }

    /** Referencias guardadas, ordenadas por nombre. Los archivos dañados se saltean. */
    public List<ReferenciaResistencia> listar() throws IOException {
        List<ReferenciaResistencia> lista = new ArrayList<>();
        if (!Files.isDirectory(carpeta)) {
            return lista;
        }
        try (Stream<Path> s = Files.list(carpeta)) {
            for (Path p : s.filter(x -> x.toString().endsWith(EXTENSION)).toList()) {
                try {
                    lista.add(leer(p));
                } catch (IOException e) {
                    // Archivo dañado o de otra versión: no impide usar las demás.
                }
            }
        }
        lista.sort(Comparator.comparing(r -> r.nombre().toLowerCase()));
        return lista;
    }

    /** Guarda (o reemplaza) una referencia; el archivo se nombra según su nombre. */
    public void guardar(ReferenciaResistencia r) throws IOException {
        Files.createDirectories(carpeta);
        exportar(r, archivoDe(r.nombre()));
    }

    /**
     * La referencia guardada con el mismo nombre de archivo que {@code r}, si existe y es
     * distinta: guardar {@code r} la reemplazaría (hay que preguntar antes).
     */
    public java.util.Optional<ReferenciaResistencia> pisaria(ReferenciaResistencia r) {
        Path p = archivoDe(r.nombre());
        if (!Files.exists(p)) {
            return java.util.Optional.empty();
        }
        try {
            ReferenciaResistencia vieja = leer(p);
            return vieja.equals(r) ? java.util.Optional.empty() : java.util.Optional.of(vieja);
        } catch (IOException e) {
            return java.util.Optional.empty(); // dañada: se puede reemplazar sin pena
        }
    }

    public void eliminar(ReferenciaResistencia r) throws IOException {
        Files.deleteIfExists(archivoDe(r.nombre()));
    }

    /** Escribe una referencia en un archivo elegido por el usuario (escritura atómica). */
    public static void exportar(ReferenciaResistencia r, Path destino) throws IOException {
        Path abs = destino.toAbsolutePath();
        Path tmp = Files.createTempFile(abs.getParent(), ".guardando-", ".tmp");
        try {
            Files.writeString(tmp, JSON.writeValueAsString(r), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, abs, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, abs, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /** Lee una referencia de un archivo. */
    public static ReferenciaResistencia leer(Path archivo) throws IOException {
        ReferenciaResistencia r;
        try {
            r = JSON.readValue(Files.readString(archivo, StandardCharsets.UTF_8), ReferenciaResistencia.class);
        } catch (com.fasterxml.jackson.core.JacksonException | IllegalArgumentException e) {
            throw new ArchivoEnsayo.ArchivoInvalido(Textos.texto("archivo.referenciaInvalida"), e);
        }
        // Sin nombre no se puede listar ni guardar (antes, un NullPointerException rompía la lista).
        if (r == null || r.nombre() == null || r.nombre().isBlank()) {
            throw new ArchivoEnsayo.ArchivoInvalido(Textos.texto("archivo.referenciaInvalida"), null);
        }
        return r;
    }

    private Path archivoDe(String nombre) {
        String seguro = nombre.replaceAll("[\\\\/:*?\"<>|]", "_").strip();
        return carpeta.resolve((seguro.isEmpty() ? "referencia" : seguro) + EXTENSION);
    }
}
