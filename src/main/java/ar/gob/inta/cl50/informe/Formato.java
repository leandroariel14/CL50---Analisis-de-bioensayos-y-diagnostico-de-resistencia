package ar.gob.inta.cl50.informe;

import ar.gob.inta.cl50.textos.Textos;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/**
 * Formateo de números para pantalla e informe: coma decimal (formato argentino) y una cantidad
 * de decimales adecuada a la magnitud (ESPECIFICACION §4.3 y §10.1).
 *
 * <p>Regla: 3 decimales para valores entre 0,1 y 100 000 (como el software de referencia en la mayoría de sus
 * salidas); entre 0,000001 y 0,1, los decimales necesarios para mostrar al menos 3 cifras
 * significativas (0,00340, no "0,003": con unidades como % las CL son muy chicas); fuera de ese
 * rango, notación científica. Los valores no finitos se muestran como "—".
 */
public final class Formato {

    private static final DecimalFormatSymbols SIMBOLOS = DecimalFormatSymbols.getInstance(Textos.LOCALE);

    private Formato() {
    }

    /** Número con la regla general. */
    public static String numero(double v) {
        if (!Double.isFinite(v)) {
            return "—";
        }
        double abs = Math.abs(v);
        if (abs == 0.0) {
            return "0";
        }
        if (abs >= 1e5) {
            return new DecimalFormat("0.000E0", SIMBOLOS).format(v);
        }
        if (abs < 1e-6) {
            return new DecimalFormat("0.00E0", SIMBOLOS).format(v);
        }
        int dec = Math.max(3, 2 - (int) Math.floor(Math.log10(abs)));
        return decimales(v, dec);
    }

    /** Número con una cantidad fija de decimales. */
    public static String decimales(double v, int decimales) {
        if (!Double.isFinite(v)) {
            return "—";
        }
        String patron = decimales == 0 ? "0" : "0." + "0".repeat(decimales);
        return new DecimalFormat(patron, SIMBOLOS).format(v);
    }

    /** Proporción como porcentaje con 1 decimal (ej. 0,0667 → "6,7 %"). */
    public static String porcentaje(double proporcion) {
        return decimales(100 * proporcion, 1) + " %";
    }

    /**
     * Concentración: hasta 6 cifras significativas, sin ceros de más (ej. 43,96; 4; 0,000058).
     * Nunca redondea una concentración chica a "0" (revisión de la fase 3, G3).
     */
    public static String concentracion(double v) {
        if (!Double.isFinite(v)) {
            return "—";
        }
        if (v == 0) {
            return "0";
        }
        return conComa(new BigDecimal(v).round(new MathContext(6)));
    }

    /**
     * Número exacto, sin redondear (el más corto que representa al double), con coma decimal.
     * Para rellenar campos que el usuario puede volver a aceptar sin que el valor cambie.
     */
    public static String exacto(double v) {
        if (!Double.isFinite(v)) {
            return "";
        }
        return conComa(BigDecimal.valueOf(v));
    }

    private static String conComa(BigDecimal b) {
        String t = b.stripTrailingZeros().toPlainString();
        return t.replace('.', SIMBOLOS.getDecimalSeparator());
    }
}
