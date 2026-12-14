package ar.gob.inta.cl50.ui;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Prueba fija de la tabla de datos con tecleo simulado (revisión de la fase 3, N1): a ninguna
 * velocidad se pueden perder ni desviar teclas. 220 ms entre teclas es la velocidad que hace
 * coincidir el recálculo (300 ms después de cada cambio) con la escritura de la celda siguiente,
 * donde antes "361" quedaba "61" sin ningún aviso.
 *
 * <p>Necesita pantalla: en una computadora sin entorno gráfico se saltea.
 */
class TecleoTest {

    @BeforeAll
    static void iniciarJavaFx() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "sin pantalla");
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException yaIniciada) {
            // Ya estaba iniciada por otra prueba.
        }
        Platform.setImplicitExit(false);
    }

    @Test
    void tecleoRapidoSinPegar() throws Exception {
        assertEquals(PruebaTecleo.ESPERADO, PruebaTecleo.correr(40, null, false));
    }

    @Test
    void tecleoAlRitmoDelRecalculo() throws Exception {
        assertEquals(PruebaTecleo.ESPERADO, PruebaTecleo.correr(220, null, true));
    }
}
