package ar.gob.inta.cl50.datos;

/**
 * Cómo se decide si la CL50 de una población es "estadísticamente distinta" de la de la
 * referencia (ESPECIFICACION §9.3). La app calcula y muestra los tres; este es el que se usa
 * para clasificar.
 */
public enum CriterioDiagnostico {
    /**
     * Los IC 95 % de las dos CL50 (con H y t) no se superponen. Es el criterio publicado por el
     * laboratorio (Sarli et al. 2021). Valor por defecto.
     */
    NO_SUPERPOSICION,
    /**
     * El IC 95 % de la RR50, con cada varianza multiplicada por su H &gt; 1, no incluye 1.
     * Recomendado estadísticamente cuando hay heterogeneidad.
     */
    IC_RR_CORREGIDO,
    /**
     * El IC 95 % de la RR50 sin H (sin H) no incluye 1. Con H alto subestima el error
     * y casi todo sale "distinto". Solo disponible con referencia de datos crudos.
     */
    IC_RR_SIN_H
}
