package ar.gob.inta.cl50.motor.comparacion;

import ar.gob.inta.cl50.datos.NivelLetal;

/**
 * Razón de dosis letales sin H: CL de la población base (la primera) dividida la CL de
 * otra población, con su IC 95 % (ESPECIFICACION §6.9).
 *
 * @param poblacion   nombre de la población comparada con la base
 * @param nivel       nivel de CL
 * @param razon       CL_base / CL_poblacion
 * @param inferior    límite inferior del IC 95 %
 * @param superior    límite superior del IC 95 %
 */
public record RazonDosisLetal(String poblacion, NivelLetal nivel, double razon, double inferior, double superior) {

    /** @return {@code true} si el IC no incluye 1 (las CL difieren). */
    public boolean significativa() {
        return inferior > 1.0 || superior < 1.0;
    }
}
