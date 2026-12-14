package ar.gob.inta.cl50.datos;

import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Interpreta los números que tipea el usuario (ESPECIFICACION §4.3).
 *
 * <ul>
 *   <li>Se acepta coma o punto como separador decimal ("43,96" o "43.96").</li>
 *   <li><b>No</b> se acepta separador de miles. "1.234" (punto seguido de exactamente 3 cifras,
 *       sin 0 adelante) es ambiguo — ¿1,234 o 1234? — y la validación de la fila lo rechaza
 *       (ver {@link #ambiguoMiles}). Un texto con más de un separador ("1.234,5") es un error.</li>
 *   <li>Se aceptan espacios alrededor. No se acepta notación científica ni signos raros.</li>
 * </ul>
 */
public final class LectorNumeros {

    private LectorNumeros() {
    }

    /** Número decimal, o vacío si el texto no es un número válido. */
    public static OptionalDouble decimal(String texto) {
        if (texto == null) {
            return OptionalDouble.empty();
        }
        String t = texto.strip();
        if (t.isEmpty() || !t.matches("-?[0-9]*([.,][0-9]*)?") || t.equals("-") || t.matches("-?[.,]")) {
            return OptionalDouble.empty();
        }
        try {
            return OptionalDouble.of(Double.parseDouble(t.replace(',', '.')));
        } catch (NumberFormatException e) {
            return OptionalDouble.empty();
        }
    }

    /**
     * Número entero (n o muertos), o vacío si no es un entero. "10,0" se acepta como 10; "10,5"
     * no (§8.1: decimales en n o muertos es error).
     */
    public static OptionalInt entero(String texto) {
        OptionalDouble d = decimal(texto);
        if (d.isEmpty() || d.getAsDouble() != Math.rint(d.getAsDouble())
                || Math.abs(d.getAsDouble()) > Integer.MAX_VALUE) {
            return OptionalInt.empty();
        }
        return OptionalInt.of((int) d.getAsDouble());
    }

    /**
     * {@code true} si el texto parece tener punto de miles: "1.234", "25.000" (ESPECIFICACION
     * §4.3). "0.125" no es ambiguo (los miles no empiezan con 0) y se acepta.
     */
    public static boolean ambiguoMiles(String texto) {
        return texto != null && texto.strip().matches("-?[1-9][0-9]{0,2}\\.[0-9]{3}");
    }

    /** {@code true} si el texto está vacío o en blanco. */
    public static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
