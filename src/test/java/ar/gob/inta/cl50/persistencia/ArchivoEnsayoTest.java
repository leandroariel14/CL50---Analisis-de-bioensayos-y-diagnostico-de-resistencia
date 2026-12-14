package ar.gob.inta.cl50.persistencia;

import ar.gob.inta.cl50.Version;
import ar.gob.inta.cl50.cli.EjemploAcceso;
import ar.gob.inta.cl50.datos.Ensayo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Archivo .cl50 (ESPECIFICACION §5.3). */
class ArchivoEnsayoTest {

    @Test
    void guardarYLeerDevuelveLoMismo(@TempDir Path dir) throws IOException {
        Ensayo e = EjemploAcceso.ejemplo();
        Path archivo = dir.resolve("prueba.cl50");
        ArchivoEnsayo.guardar(e, archivo);
        Ensayo leido = ArchivoEnsayo.leer(archivo);
        assertEquals(e, leido);
        try (var s = Files.list(dir)) {
            assertEquals(1, s.count(), "no deben quedar archivos temporales");
        }
        String json = Files.readString(archivo);
        assertTrue(json.contains("\"versionFormato\" : 1"), json);
    }

    @Test
    void camposDesconocidosSeIgnoran() throws IOException {
        Ensayo e = EjemploAcceso.ejemplo();
        String json = ArchivoEnsayo.aTexto(e).replaceFirst("\\{", "{ \"campoDelFuturo\": 123,");
        assertEquals(e, ArchivoEnsayo.desdeTexto(json));
    }

    @Test
    void huellaCambiaConLosDatosPeroNoConElTitulo() {
        Ensayo e = EjemploAcceso.ejemplo();
        String h = ArchivoEnsayo.huella(e, Version.VERSION);
        assertEquals(12, h.length());
        assertEquals(h, ArchivoEnsayo.huella(e, Version.VERSION));
        assertNotEquals(h, ArchivoEnsayo.huella(e, "9.9.9"));
        var dg = e.datosGenerales();
        var otroTitulo = new ar.gob.inta.cl50.datos.DatosGenerales("Otro", dg.producto(), dg.unidad(),
                dg.tipoMagnitud(), dg.fecha(), dg.investigador(), dg.poblacionOrigen(), dg.observaciones(),
                dg.camposAdicionales());
        Ensayo e2 = new Ensayo(e.versionFormato(), otroTitulo, e.opciones(), e.poblaciones(), e.referencia(),
                e.criterio(), null);
        assertEquals(h, ArchivoEnsayo.huella(e2, Version.VERSION));
    }

    @Test
    void decimalesEnNoSeTruncan() throws IOException {
        String json = ArchivoEnsayo.aTexto(EjemploAcceso.ejemplo()).replaceFirst("\"n\" : 63", "\"n\" : 63.7");
        org.junit.jupiter.api.Assertions.assertThrows(ArchivoEnsayo.ArchivoInvalido.class,
                () -> ArchivoEnsayo.desdeTexto(json));
    }

    @Test
    void versionFuturaYArchivoVacioSonErrorClaro() throws IOException {
        String futuro = ArchivoEnsayo.aTexto(EjemploAcceso.ejemplo())
                .replaceFirst("\"versionFormato\" : 1", "\"versionFormato\" : 99");
        var e = org.junit.jupiter.api.Assertions.assertThrows(ArchivoEnsayo.ArchivoInvalido.class,
                () -> ArchivoEnsayo.desdeTexto(futuro));
        assertTrue(e.getMessage().contains("más nueva"), e.getMessage());
        org.junit.jupiter.api.Assertions.assertThrows(ArchivoEnsayo.ArchivoInvalido.class,
                () -> ArchivoEnsayo.desdeTexto("{}"));
        org.junit.jupiter.api.Assertions.assertThrows(ArchivoEnsayo.ArchivoInvalido.class,
                () -> ArchivoEnsayo.desdeTexto("esto no es json"));
    }
}
