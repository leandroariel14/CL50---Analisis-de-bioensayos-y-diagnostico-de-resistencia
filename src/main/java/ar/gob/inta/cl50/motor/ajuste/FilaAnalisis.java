package ar.gob.inta.cl50.motor.ajuste;

/**
 * Una fila tal como entra al ajuste: ya validada, con la variable x calculada.
 *
 * @param dosis   concentración original (0 en el control)
 * @param x       variable del modelo: log10(dosis) o dosis (sin uso en el control)
 * @param n       expuestos
 * @param r       muertos
 * @param control {@code true} si es la fila (ya sumada) del control
 */
public record FilaAnalisis(double dosis, double x, int n, int r, boolean control) {

    /** @return r/n. */
    public double proporcion() {
        return (double) r / n;
    }
}
