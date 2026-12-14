package ar.gob.inta.cl50.datos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lectura de números y validación de filas tipeadas (ESPECIFICACION §4.3 y §8.1). */
class ValidadorFilaTest {

    @Test
    void comaOPuntoDecimal() {
        assertEquals(43.96, LectorNumeros.decimal("43,96").getAsDouble());
        assertEquals(43.96, LectorNumeros.decimal(" 43.96 ").getAsDouble());
        assertTrue(LectorNumeros.ambiguoMiles("1.234"), "¿1,234 o 1234?");
        assertTrue(LectorNumeros.ambiguoMiles("25.000"));
        assertFalse(LectorNumeros.ambiguoMiles("0.125"));
        assertFalse(LectorNumeros.ambiguoMiles("1,234"), "con coma es decimal, sin ambigüedad");
        assertEquals("celda.ambiguoMiles", ValidadorFila.validar("1.234", "10", "1", "").claveError());
        assertEquals("celda.ambiguoMiles", ValidadorFila.validar("4", "1.200", "1", "").claveError());
        assertTrue(ValidadorFila.validar("0.125", "10", "1", "").grupo().isPresent());
        assertTrue(LectorNumeros.decimal("1.234,5").isEmpty(), "dos separadores: ambiguo");
        assertTrue(LectorNumeros.decimal("abc").isEmpty());
        assertTrue(LectorNumeros.decimal("1e3").isEmpty());
        assertTrue(LectorNumeros.decimal(",").isEmpty());
        assertEquals(10, LectorNumeros.entero("10,0").getAsInt());
        assertTrue(LectorNumeros.entero("10,5").isEmpty());
    }

    @Test
    void filaValida() {
        var r = ValidadorFila.validar("5,8", "223", "20", " obs ");
        assertTrue(r.grupo().isPresent());
        assertEquals(5.8, r.grupo().get().dosis());
        assertEquals("5,8", r.grupo().get().textoDosis(), "se guarda el texto original");
        assertEquals("obs", r.grupo().get().observacion());
    }

    @Test
    void erroresPorCelda() {
        assertEquals(ValidadorFila.Columna.MUERTOS, ValidadorFila.validar("4", "10", "11", "").columna());
        assertEquals("celda.muertosMayorQueN", ValidadorFila.validar("4", "10", "11", "").claveError());
        assertEquals("celda.decimales", ValidadorFila.validar("4", "10,5", "1", "").claveError());
        assertEquals("celda.nCero", ValidadorFila.validar("4", "0", "0", "").claveError());
        assertEquals("celda.negativo", ValidadorFila.validar("-4", "10", "1", "").claveError());
        assertEquals(ValidadorFila.Columna.CONCENTRACION, ValidadorFila.validar("x", "10", "1", "").columna());
    }

    @Test
    void vaciaEIncompleta() {
        assertTrue(ValidadorFila.validar("", " ", null, "nota").vacia());
        var inc = ValidadorFila.validar("4", "10", "", "");
        assertTrue(inc.incompleta());
        assertFalse(inc.tieneError(), "mientras se escribe no es error");
    }
}
