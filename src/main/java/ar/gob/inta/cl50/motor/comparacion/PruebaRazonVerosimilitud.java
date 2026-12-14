package ar.gob.inta.cl50.motor.comparacion;

/**
 * Resultado de una prueba de cociente de verosimilitudes (ESPECIFICACION §6.8).
 *
 * @param chi2      estadístico LR = 2·(ℓ_individual − ℓ_restringido)
 * @param gl        grados de libertad
 * @param p         valor p (cola superior de χ²_gl)
 */
public record PruebaRazonVerosimilitud(double chi2, int gl, double p) {

    /** Nivel de significación de las pruebas (5 %), como el software de referencia. */
    public static final double ALFA = 0.05;

    /** @return {@code true} si la hipótesis se rechaza (p &lt; 0,05). */
    public boolean rechazada() {
        return p < ALFA;
    }
}
