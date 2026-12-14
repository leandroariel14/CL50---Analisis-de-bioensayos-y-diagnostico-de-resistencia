package ar.gob.inta.cl50.motor.resistencia;

/**
 * Clasificación de una población según Castro-Janer et al. (2011) (ESPECIFICACION §9.1).
 */
public enum Clasificacion {
    /** La CL50 no difiere de la referencia. */
    SUSCEPTIBLE,
    /** Difiere y 1 ≤ RR50 &lt; 2. */
    RESISTENCIA_INCIPIENTE,
    /** Difiere y RR50 ≥ 2. */
    RESISTENTE,
    /**
     * Difiere y RR50 &lt; 1: la población es MÁS susceptible que la referencia. El criterio de
     * Castro-Janer no contempla este caso (lo clasificaría como "incipiente"); la app lo
     * distingue para no informar un resultado absurdo y sugiere revisar la referencia
     * (DECISIONES D-010).
     */
    MAS_SUSCEPTIBLE_QUE_REFERENCIA,
    /**
     * RR50 &lt; 2 con una referencia de la que solo se conoce la CL50: sin su intervalo no se
     * distingue "susceptible" de "resistencia incipiente" (D-027).
     */
    RR_MENOR_QUE_DOS,
    /** No se puede decidir (faltan límites o el criterio elegido no está disponible). */
    INDETERMINADA
}
