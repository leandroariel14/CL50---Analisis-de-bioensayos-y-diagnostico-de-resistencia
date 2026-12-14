package ar.gob.inta.cl50.motor.distribuciones;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Distribuciones contra valores de tabla (ESPECIFICACION §12.10).
 */
class DistribucionesTest {

    @ParameterizedTest(name = "Φ⁻¹({0}) = {1}")
    @CsvSource({
            "0.5,   0.0",
            "0.95,  1.6448536269514722",
            "0.975, 1.959963984540054",
            "0.995, 2.5758293035489004",
            "0.9,   1.2815515655446004"
    })
    void normalInversa(double p, double esperado) {
        assertEquals(esperado, Distribuciones.normalInversa(p), 1e-12);
        assertEquals(p, Distribuciones.normalAcumulada(esperado), 1e-12);
    }

    @Test
    void colaNormalSinCancelacion() {
        // 1 − Φ(8) ≈ 6,22e-16: restando 1 − Φ(8) en doble precisión daría 0 o ruido.
        assertEquals(6.220960574271784e-16, Distribuciones.normalCola(8.0), 1e-24);
    }

    /** Valores de tabla de t_{0,975; gl} (Fisher y Yates). */
    @ParameterizedTest(name = "t(0,975; {0}) = {1}")
    @CsvSource({
            "1,   12.706",
            "2,   4.303",
            "3,   3.182",
            "4,   2.776",
            "5,   2.571",
            "6,   2.447",
            "10,  2.228",
            "30,  2.042",
            "100, 1.984"
    })
    void tInversa(int gl, double esperado) {
        assertEquals(esperado, Distribuciones.tInversa(0.975, gl), 5e-4);
    }

    /** Valores críticos de χ² al 5 %. */
    @ParameterizedTest(name = "χ²(0,05; {0}) = {1}")
    @CsvSource({
            "1, 3.841",
            "2, 5.991",
            "4, 9.488",
            "6, 12.592",
            "10, 18.307"
    })
    void chiCuadrado(int gl, double critico) {
        assertEquals(0.05, Distribuciones.chiCuadradoCola(critico, gl), 1e-4);
    }
}
