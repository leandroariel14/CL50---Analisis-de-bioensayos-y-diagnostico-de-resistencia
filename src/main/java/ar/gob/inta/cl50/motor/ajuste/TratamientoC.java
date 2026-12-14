package ar.gob.inta.cl50.motor.ajuste;

/**
 * Cómo terminó tratándose la respuesta natural C en un ajuste (puede diferir del modo pedido,
 * ver ESPECIFICACION §6.3).
 */
public enum TratamientoC {
    /** C fue un parámetro estimado (el software de referencia: "Estimating natural response"). */
    ESTIMADA,
    /** C se fijó en r/n del control (Abbott). */
    FIJA_CONTROL,
    /** C = 0 (el software de referencia: "Not estimating natural response"). */
    CERO
}
