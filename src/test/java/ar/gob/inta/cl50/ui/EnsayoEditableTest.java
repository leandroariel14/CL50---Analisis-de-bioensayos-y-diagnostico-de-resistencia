package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.cli.EjemploAcceso;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.ui.modelo.EnsayoEditable;
import ar.gob.inta.cl50.ui.modelo.FilaEditable;
import ar.gob.inta.cl50.ui.modelo.PoblacionEditable;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Modelo editable de la interfaz (sin ventana: solo propiedades de JavaFX). */
class EnsayoEditableTest {

    @Test
    void cargarYConvertirDevuelveLoMismo() {
        Ensayo e = EjemploAcceso.ejemplo();
        EnsayoEditable ed = new EnsayoEditable();
        ed.cargar(e);
        Ensayo vuelta = ed.aEnsayo(null);
        assertEquals(e.poblaciones().size(), vuelta.poblaciones().size());
        for (int i = 0; i < e.poblaciones().size(); i++) {
            var a = e.poblaciones().get(i).grupos();
            var b = vuelta.poblaciones().get(i).grupos();
            assertEquals(a.size(), b.size());
            for (int j = 0; j < a.size(); j++) {
                assertEquals(a.get(j).dosis(), b.get(j).dosis());
                assertEquals(a.get(j).n(), b.get(j).n());
                assertEquals(a.get(j).r(), b.get(j).r());
            }
        }
        assertEquals(e.opciones(), vuelta.opciones());
        assertEquals(e.referencia(), vuelta.referencia());
        assertEquals(e.datosGenerales().camposAdicionales(), vuelta.datosGenerales().camposAdicionales());
    }

    @Test
    void cualquierCambioAvisa() {
        EnsayoEditable ed = new EnsayoEditable();
        AtomicInteger avisos = new AtomicInteger();
        ed.alCambiar(avisos::incrementAndGet);
        ed.titulo.set("x");
        ed.poblaciones.getFirst().filas().getFirst().concentracionProperty().set("4");
        assertTrue(avisos.get() >= 2, "avisos = " + avisos.get());
    }

    @Test
    void filasConErrorNoEntranPeroSeInforman() {
        PoblacionEditable p = new PoblacionEditable("P");
        p.filas().get(0).concentracionProperty().set("0");
        p.filas().get(0).nProperty().set("50");
        p.filas().get(0).muertosProperty().set("2");
        p.filas().get(1).concentracionProperty().set("4");
        p.filas().get(1).nProperty().set("50");
        p.filas().get(1).muertosProperty().set("60");
        assertEquals(1, p.aPoblacion().grupos().size());
        assertEquals(1, p.problemas().size());
        assertEquals(2, p.problemas().getFirst().fila());
    }

    @Test
    void deshacerYRehacer() {
        PoblacionEditable p = new PoblacionEditable("P");
        FilaEditable f = p.filas().getFirst();
        p.recordar();
        f.concentracionProperty().set("4");
        assertTrue(p.deshacer());
        assertEquals("", p.filas().getFirst().concentracionProperty().get());
        assertTrue(p.rehacer());
        assertEquals("4", p.filas().getFirst().concentracionProperty().get());
    }

    @Test
    void duplicarConservaSoloConcentraciones() {
        PoblacionEditable p = PoblacionEditable.de(EjemploAcceso.ejemplo().poblaciones().getFirst());
        PoblacionEditable c = p.soloConcentraciones();
        assertEquals("43,96", c.filas().get(7).concentracionProperty().get());
        assertEquals("", c.filas().get(7).nProperty().get());
    }
}
