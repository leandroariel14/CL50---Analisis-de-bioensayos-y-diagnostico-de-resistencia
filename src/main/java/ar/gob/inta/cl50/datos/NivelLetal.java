package ar.gob.inta.cl50.datos;

import java.util.Locale;

/**
 * Un porcentaje de mortalidad para el que se calcula la CL/DL (ej. CL50, CL99, probit 9).
 *
 * @param proporcion proporción de mortalidad entre 0 y 1 (exclusivo); para probit 9 vale
 *                   0,999968 (solo informativo: el cálculo usa {@link #Z_PROBIT_9})
 * @param probit9    {@code true} si es el nivel "probit 9" (CL 99,9968 %)
 */
public record NivelLetal(double proporcion, boolean probit9) {

    /**
     * Valor de z que usa el software de referencia para "probit 9". No es exactamente 4: se dedujo de sus
     * informes y reproduce sus resultados al último decimal (ESPECIFICACION §6.7,
     * DECISIONES D-004).
     */
    public static final double Z_PROBIT_9 = 4.000157;

    /** Proporción nominal del nivel probit 9 (99,9968 %). */
    public static final double PROPORCION_PROBIT_9 = 0.999968;

    public static final NivelLetal CL10 = new NivelLetal(0.10, false);
    public static final NivelLetal CL50 = new NivelLetal(0.50, false);
    public static final NivelLetal CL90 = new NivelLetal(0.90, false);
    public static final NivelLetal CL99 = new NivelLetal(0.99, false);
    public static final NivelLetal PROBIT_9 = new NivelLetal(PROPORCION_PROBIT_9, true);

    public NivelLetal {
        if (!(proporcion > 0 && proporcion < 1)) {
            throw new IllegalArgumentException("La proporción debe estar entre 0 y 1: " + proporcion);
        }
    }

    /** Crea un nivel a partir de un porcentaje (ej. 50 → CL50). */
    public static NivelLetal porcentaje(double porcentaje) {
        return new NivelLetal(porcentaje / 100.0, false);
    }

    /**
     * Interpreta un texto como "50", "99,9" o "P9" (probit 9).
     *
     * @throws IllegalArgumentException si el texto no es un nivel válido
     */
    public static NivelLetal parsear(String texto) {
        String t = texto.trim().toUpperCase(Locale.ROOT);
        if (t.equals("P9")) {
            return PROBIT_9;
        }
        return porcentaje(Double.parseDouble(t.replace(',', '.')));
    }

    /** @return etiqueta corta: "50", "99", "99,9" o "P9". */
    public String etiqueta() {
        if (probit9) {
            return "P9";
        }
        double pct = proporcion * 100.0;
        if (Math.abs(pct - Math.rint(pct)) < 1e-9) {
            return Long.toString(Math.round(pct));
        }
        return String.format(Locale.ROOT, "%s", stripCeros(pct)).replace('.', ',');
    }

    private static String stripCeros(double v) {
        String s = String.format(Locale.ROOT, "%.6f", v);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
