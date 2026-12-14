package ar.gob.inta.cl50.motor.ajuste;

import java.util.List;

/**
 * Resultado del ajuste por máxima verosimilitud de una población (ESPECIFICACION §6.4).
 *
 * <p><b>Importante:</b> la matriz {@link #covarianza()} es la inversa de la información
 * observada y NO está multiplicada por la heterogeneidad H. Así la informa el software de referencia, igual que
 * los errores estándar y las razones t (§6.6). H solo se aplica al calcular límites
 * fiduciales.
 *
 * @param a                 intercepto (escala probit/logit, sin sumar 5)
 * @param b                 pendiente
 * @param c                 respuesta natural (estimada, fija o 0)
 * @param tratamientoC      cómo se trató C
 * @param covarianza        V (sin H), en el orden a, b y, si C fue estimada, C
 * @param logVerosimilitud  ℓ en el máximo, incluida la fila de control si C fue estimada
 * @param logVerosimilitudDosis ℓ de las filas de dosis solamente (para las pruebas LR, §6.8)
 * @param filasIncluidas    filas que entraron en el ajuste y en el χ² (dosis, y el control si C
 *                          fue estimada)
 * @param iteraciones       iteraciones del algoritmo
 */
public record ResultadoAjuste(
        double a,
        double b,
        double c,
        TratamientoC tratamientoC,
        double[][] covarianza,
        double logVerosimilitud,
        double logVerosimilitudDosis,
        List<FilaAnalisis> filasIncluidas,
        int iteraciones) {

    public ResultadoAjuste {
        filasIncluidas = List.copyOf(filasIncluidas);
        covarianza = copiar(covarianza);
    }

    /** Copia de V: el record es inmutable y un {@code double[][]} no lo es. */
    @Override
    public double[][] covarianza() {
        return copiar(covarianza);
    }

    private static double[][] copiar(double[][] m) {
        double[][] c = new double[m.length][];
        for (int i = 0; i < m.length; i++) {
            c[i] = m[i].clone();
        }
        return c;
    }

    /** @return {@code true} si C fue un parámetro estimado. */
    public boolean estimaC() {
        return tratamientoC == TratamientoC.ESTIMADA;
    }

    /** @return número de parámetros estimados (2 o 3). */
    public int numParametros() {
        return estimaC() ? 3 : 2;
    }

    /** Var(a). */
    public double vaa() {
        return covarianza[0][0];
    }

    /** Cov(a, b). */
    public double vab() {
        return covarianza[0][1];
    }

    /** Var(b). */
    public double vbb() {
        return covarianza[1][1];
    }

    /** Var(C) (NaN si C no se estimó). */
    public double vcc() {
        return estimaC() ? covarianza[2][2] : Double.NaN;
    }

    /** Cov(a, C) (NaN si C no se estimó). */
    public double vac() {
        return estimaC() ? covarianza[0][2] : Double.NaN;
    }

    /** Cov(b, C) (NaN si C no se estimó). */
    public double vbc() {
        return estimaC() ? covarianza[1][2] : Double.NaN;
    }

    /** Error estándar de a (sin H). */
    public double eeA() {
        return Math.sqrt(vaa());
    }

    /** Error estándar de b (sin H). */
    public double eeB() {
        return Math.sqrt(vbb());
    }

    /** Error estándar de C (sin H; NaN si no se estimó). */
    public double eeC() {
        return Math.sqrt(vcc());
    }

    /** Razón t de la pendiente, b / EE(b), sin H (como el software de referencia). */
    public double tB() {
        return b / eeB();
    }
}
