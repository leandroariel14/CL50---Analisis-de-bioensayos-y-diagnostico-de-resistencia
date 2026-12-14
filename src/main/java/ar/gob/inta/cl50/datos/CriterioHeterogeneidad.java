package ar.gob.inta.cl50.datos;

/**
 * Cuándo se corrigen los límites fiduciales por heterogeneidad. ESPECIFICACION §6.6.
 */
public enum CriterioHeterogeneidad {
    /**
     * Siempre que H = χ²/gl sea mayor que 1. Es lo que hace el software de referencia en la práctica (comprobado
     * con informes reales), aunque su manual diga otra cosa. Valor por defecto.
     */
    SI_H_MAYOR_QUE_1,
    /** Solo si H &gt; 1 y además el χ² es significativo (p &lt; 0,05), como dice el manual. */
    SI_CHI2_SIGNIFICATIVO,
    /** Nunca corregir. */
    NUNCA
}
