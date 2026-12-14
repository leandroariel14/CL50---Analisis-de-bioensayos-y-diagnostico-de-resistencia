package ar.gob.inta.cl50.motor.dosisletal;

/**
 * Límites fiduciales de una CL a un nivel de confianza (ESPECIFICACION §6.7).
 *
 * @param nivel     nivel de confianza (ej. 0,95)
 * @param g         índice g de Finney a ese nivel (no depende del porcentaje de la CL)
 * @param inferior  límite inferior (NaN si g ≥ 1)
 * @param superior  límite superior (NaN si g ≥ 1)
 */
public record Limites(double nivel, double g, double inferior, double superior) {

    /**
     * Umbral de g a partir del cual el software de referencia no imprime los límites (comprobado en 6 casos:
     * g = 0,408 se imprime; 0,532, 0,786 y 2,058 no). El manual dice "mayor que 0,5"; usamos
     * ≥, indistinguible en la práctica (DECISIONES D-005).
     */
    public static final double UMBRAL_G_NO_CONFIABLE = 0.5;

    /** @return {@code true} si los límites existen (g &lt; 1). */
    public boolean calculables() {
        return g < 1.0;
    }

    /** @return {@code true} si el software de referencia los imprimiría (g &lt; 0,5). */
    public boolean confiables() {
        return g < UMBRAL_G_NO_CONFIABLE;
    }
}
