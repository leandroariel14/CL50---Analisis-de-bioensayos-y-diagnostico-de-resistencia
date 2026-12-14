package ar.gob.inta.cl50.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Prueba de humo del modo línea de comandos (§11.2). */
class LineaDeComandosTest {

    @Test
    void ejemploYAnalizarTerminanBien(@TempDir Path dir) {
        String archivo = dir.resolve("e.cl50").toString();
        assertEquals(0, LineaDeComandos.ejecutar(new String[]{"ejemplo", archivo}));
        assertEquals(0, LineaDeComandos.ejecutar(new String[]{"analizar", archivo}));
        assertEquals(0, LineaDeComandos.ejecutar(new String[]{"version"}));
    }

    @Test
    void erroresDevuelvenCodigoDistintoDeCero(@TempDir Path dir) {
        assertEquals(1, LineaDeComandos.ejecutar(new String[]{}));
        assertEquals(1, LineaDeComandos.ejecutar(new String[]{"otracosa"}));
        assertEquals(2, LineaDeComandos.ejecutar(new String[]{"analizar", dir.resolve("no.cl50").toString()}));
    }
}
