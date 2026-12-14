package ar.gob.inta.cl50.motor.resistencia;

import ar.gob.inta.cl50.datos.NivelLetal;

/**
 * Comparación población vs referencia para un nivel de CL (ESPECIFICACION §9.4).
 *
 * @param nivel             CL50 o CL99
 * @param clPoblacion       CL de la población
 * @param clReferencia      CL de la referencia
 * @param rr                RR = clPoblacion / clReferencia (siempre con las CL estimadas)
 * @param icSinH        IC 95 % de la RR sin H (sin H); {@code null} con valores
 *                          publicados
 * @param icCorregido       IC 95 % de la RR con H (o aproximado con valores publicados)
 * @param limitesPoblacion  IC 95 % de la CL de la población (con H y t); {@code null} si g ≥ 1
 * @param limitesReferencia IC 95 % de la CL de la referencia; {@code null} si no hay
 */
public record RazonResistencia(NivelLetal nivel, double clPoblacion, double clReferencia, double rr,
                               Intervalo icSinH, Intervalo icCorregido,
                               Intervalo limitesPoblacion, Intervalo limitesReferencia) {

    /** Un intervalo [inferior, superior]. */
    public record Intervalo(double inferior, double superior) {
        /** @return {@code true} si 1 queda fuera del intervalo. */
        public boolean excluyeUno() {
            return inferior > 1.0 || superior < 1.0;
        }

        /** @return {@code true} si se superpone con otro intervalo. */
        public boolean seSuperponeCon(Intervalo otro) {
            return !(inferior > otro.superior || superior < otro.inferior);
        }

        /** @return {@code true} si ambos extremos son números finitos. */
        public boolean valido() {
            return Double.isFinite(inferior) && Double.isFinite(superior);
        }
    }

    /**
     * ¿Las CL se superponen? {@code null} si falta algún intervalo.
     */
    public Boolean superpuestos() {
        if (limitesPoblacion == null || limitesReferencia == null) {
            return null;
        }
        return limitesPoblacion.seSuperponeCon(limitesReferencia);
    }
}
