package ar.gob.inta.cl50.datos;

/**
 * Cómo se trata la respuesta natural C (mortalidad sin producto). ESPECIFICACION §6.3.
 */
public enum RespuestaNatural {
    /**
     * C es un parámetro más del modelo ("Natural Response Parameter: yes" en el software de referencia).
     * Excepción comprobada: si el control tiene 0 muertos, el software de referencia NO estima C y la fija en 0.
     */
    ESTIMAR,
    /**
     * C se fija en r/n del control (equivale a la corrección de Abbott). Es lo que hace el software de referencia
     * con "Natural Response Parameter: no" cuando hay control.
     */
    FIJA_CONTROL,
    /** C = 0: no hay mortalidad natural. El control, si lo hay, se ignora (con advertencia). */
    NINGUNA
}
