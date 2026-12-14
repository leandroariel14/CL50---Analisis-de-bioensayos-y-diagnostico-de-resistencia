package ar.gob.inta.cl50.datos;

/**
 * Cepa de referencia (susceptible) para el diagnóstico de resistencia (ESPECIFICACION §9.2).
 * Se guarda una COPIA dentro de cada ensayo, no un vínculo a la biblioteca: así el ensayo no
 * cambia si después se edita la biblioteca.
 *
 * <p>Exactamente uno de {@code datos} o {@code publicados} es distinto de {@code null}, según
 * {@code tipo}.
 *
 * @param nombre      ej. "INTA A26 – Ivermectina"
 * @param producto    principio activo (debe coincidir con el del ensayo)
 * @param unidad      unidad (debe coincidir con la del ensayo)
 * @param tipo        datos crudos o valores publicados
 * @param datos       tabla de la cepa (si {@code tipo == DATOS_CRUDOS})
 * @param publicados  CL publicadas (si {@code tipo == VALORES_PUBLICADOS})
 */
public record ReferenciaResistencia(String nombre, String producto, String unidad, Tipo tipo,
                                    Poblacion datos, ValoresPublicados publicados) {

    /** Forma en que se cargó la referencia. */
    public enum Tipo {
        /** Concentraciones, n y muertos: la app la ajusta como una población más (preferida). */
        DATOS_CRUDOS,
        /** Solo las CL publicadas con su IC 95 %: RR aproximada. */
        VALORES_PUBLICADOS
    }

    public ReferenciaResistencia {
        if (tipo == Tipo.DATOS_CRUDOS && datos == null) {
            throw new IllegalArgumentException("Falta la tabla de datos de la referencia");
        }
        if (tipo == Tipo.VALORES_PUBLICADOS && publicados == null) {
            throw new IllegalArgumentException("Faltan los valores publicados de la referencia");
        }
    }
}
