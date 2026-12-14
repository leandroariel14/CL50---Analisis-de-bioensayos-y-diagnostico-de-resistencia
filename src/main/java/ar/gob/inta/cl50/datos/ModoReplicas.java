package ar.gob.inta.cl50.datos;

/**
 * Qué hacer con varias filas de la misma concentración. ESPECIFICACION §4.3.
 *
 * <p>Los parámetros (a, b) y las CL son iguales en ambos modos; cambian el χ², los grados de
 * libertad, H y, por lo tanto, los límites fiduciales.
 */
public enum ModoReplicas {
    /** Cada fila es un grupo de dosis independiente, como en el software de referencia. Valor por defecto. */
    SEPARADAS,
    /** Las filas de igual concentración se suman (n y muertos) antes de analizar. */
    SUMADAS
}
