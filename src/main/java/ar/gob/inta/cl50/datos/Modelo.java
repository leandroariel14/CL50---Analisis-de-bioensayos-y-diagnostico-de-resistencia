package ar.gob.inta.cl50.datos;

/**
 * Modelo de la curva dosis-respuesta (ESPECIFICACION §6.2).
 */
public enum Modelo {
    /** Distribución normal acumulada. Es el modelo por defecto y el validado contra el software de referencia. */
    PROBIT,
    /** Distribución logística. Todavía no validado contra un informe del software de referencia (§16). */
    LOGIT
}
