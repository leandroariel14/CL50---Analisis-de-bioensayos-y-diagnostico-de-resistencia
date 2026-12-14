package ar.gob.inta.cl50.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Detector de nombres de producto casi iguales (D-028). */
class ParecidosTest {

    @Test
    void erroresDeTipeoSeDetectan() {
        assertTrue(Parecidos.casiIguales("ivernectina", "Ivermectina")); // n por m
        assertTrue(Parecidos.casiIguales("Invermectina", "Ivermectina")); // letra de más
        assertTrue(Parecidos.casiIguales("Fipronl", "Fipronil")); // letra de menos
        assertTrue(Parecidos.casiIguales("Cipermetrína", "Cipermetrina")); // solo el acento
    }

    @Test
    void igualesOProductosDistintosNoSeMarcan() {
        assertFalse(Parecidos.casiIguales("ivermectina", "Ivermectina")); // mismo nombre
        assertFalse(Parecidos.casiIguales("Fipronil", "Ivermectina"));
        assertFalse(Parecidos.casiIguales("Amitraz", "Fluazuron"));
        // Productos reales distintos a 3-4 letras de Ivermectina: el umbral no puede subir, y
        // por eso un error grande ("Ivecmetrinaa", también a 4) se corrige a mano en la lista.
        assertFalse(Parecidos.casiIguales("Doramectina", "Ivermectina"));
        assertFalse(Parecidos.casiIguales("Abamectina", "Ivermectina"));
        assertFalse(Parecidos.casiIguales("Doramectina", "Abamectina"));
        assertFalse(Parecidos.casiIguales("Ivecmetrinaa", "Ivermectina"));
        assertFalse(Parecidos.casiIguales(null, "Ivermectina"));
        assertFalse(Parecidos.casiIguales("", "Ivermectina"));
    }
}
