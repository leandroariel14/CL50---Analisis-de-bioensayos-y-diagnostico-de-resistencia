package ar.gob.inta.cl50.datos;

/**
 * CL publicadas de una cepa de referencia, cuando no se tienen sus datos crudos
 * (ESPECIFICACION §9.2, forma 2).
 *
 * @param cl50       CL50
 * @param cl50Inf    límite inferior del IC 95 % de la CL50 ({@code null} si no se conoce)
 * @param cl50Sup    límite superior del IC 95 % de la CL50 ({@code null} si no se conoce)
 * @param cl99       CL99 (puede ser {@code null})
 * @param cl99Inf    límite inferior del IC 95 % de la CL99 ({@code null} si no se conoce)
 * @param cl99Sup    límite superior del IC 95 % de la CL99 ({@code null} si no se conoce)
 *
 * <p>El laboratorio muchas veces tiene SOLO la CL50 de la referencia (p. ej. INTA A26 = 6,7 ppm),
 * sin su intervalo. Con eso se calcula la RR50, pero no se puede clasificar con Castro-Janer
 * (hace falta saber si la CL50 es "estadísticamente distinta"); ver DECISIONES D-027.
 * @param cita       referencia bibliográfica de donde salen los valores
 */
public record ValoresPublicados(double cl50, Double cl50Inf, Double cl50Sup,
                                Double cl99, Double cl99Inf, Double cl99Sup, String cita) {
}
