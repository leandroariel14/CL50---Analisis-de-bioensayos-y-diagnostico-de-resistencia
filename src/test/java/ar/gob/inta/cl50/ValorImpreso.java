package ar.gob.inta.cl50;

import java.math.BigDecimal;

/**
 * Un número tal como lo imprimió el software de referencia (ej. "13.881", "0.62958E+06") y la tolerancia que le
 * corresponde: ±1 en el último dígito impreso (ESPECIFICACION §12).
 *
 * <p>Ejemplos: "13.881" → tolerancia 0,001; "4243.9" → 0,1; "0.62958E+06" → 10.
 */
public record ValorImpreso(String texto, double valor, double tolerancia) {

    public static ValorImpreso de(String texto) {
        BigDecimal bd = new BigDecimal(texto.trim());
        // ulp en BigDecimal = 1 en la última posición del texto, respetando el exponente.
        double tol = bd.ulp().doubleValue();
        return new ValorImpreso(texto, bd.doubleValue(), tol);
    }

    /** @return {@code true} si {@code calculado} está a ±1 en el último dígito. */
    public boolean coincide(double calculado) {
        return Math.abs(calculado - valor) <= tolerancia * (1 + 1e-9) + 1e-15;
    }
}
