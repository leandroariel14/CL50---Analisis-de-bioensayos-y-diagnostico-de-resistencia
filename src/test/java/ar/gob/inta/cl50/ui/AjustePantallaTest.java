package ar.gob.inta.cl50.ui;

import javafx.geometry.Rectangle2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La ventana entra en pantallas chicas (problema visto en una notebook del laboratorio). */
class AjustePantallaTest {

    @Test
    void enPantallaGrandeSeCentraSinMaximizar() {
        var u = AjustePantalla.calcular(new Rectangle2D(0, 0, 1920, 1040));
        assertFalse(u.maximizada());
        assertEquals(AjustePantalla.ANCHO, u.ancho());
        assertEquals((1920 - AjustePantalla.ANCHO) / 2, u.x());
        assertEquals((1040 - AjustePantalla.ALTO) / 2, u.y());
    }

    @Test
    void enNotebookSeMaximizaYNadaQuedaAfuera() {
        // 1366 × 768 menos la barra de tareas; y 1920 × 1080 al 150 % (1280 × 720).
        for (var util : new Rectangle2D[] {new Rectangle2D(0, 0, 1366, 728), new Rectangle2D(0, 0, 1280, 680),
                new Rectangle2D(0, 0, 1024, 536)}) {
            var u = AjustePantalla.calcular(util);
            assertTrue(u.maximizada());
            assertTrue(u.y() >= 0, "la barra de título no puede quedar arriba del borde");
            assertTrue(u.alto() <= util.getHeight() && u.ancho() <= util.getWidth());
            assertTrue(u.minAlto() <= util.getHeight() && u.minAncho() <= util.getWidth());
        }
    }

    @Test
    void unDialogoMasAltoQueLaPantallaSeAchicaYQuedaAdentro() {
        var util = new Rectangle2D(0, 0, 1280, 680);
        var r = AjustePantalla.encajado(new Rectangle2D(300, -60, 700, 900), util);
        assertEquals(0, r.getMinY());
        assertEquals(680, r.getHeight());
        var r2 = AjustePantalla.encajado(new Rectangle2D(1000, 500, 600, 300), util);
        assertEquals(1280 - 600, r2.getMinX());
        assertEquals(680 - 300, r2.getMinY());
    }

    @Test
    void enSegundoMonitorSeRespetaSuPosicion() {
        var util = new Rectangle2D(1920, 0, 1920, 1040);
        var r = AjustePantalla.encajado(new Rectangle2D(2500, 100, 600, 400), util);
        assertEquals(2500, r.getMinX());
        assertEquals(100, r.getMinY());
    }
}
