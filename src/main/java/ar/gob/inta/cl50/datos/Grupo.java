package ar.gob.inta.cl50.datos;

/**
 * Una fila de la tabla de datos de un bioensayo: una concentración (o dosis), cuántos individuos
 * se expusieron y cuántos murieron.
 *
 * <p>La fila con {@code dosis == 0} es el <b>control</b> (mortalidad natural, sin producto). Puede
 * haber varias filas de control (réplicas): el motor las suma (ver ESPECIFICACION §4.3).
 *
 * <p>Este registro no valida sus valores a propósito: la interfaz necesita representar filas a
 * medio cargar o con errores para mostrarlos en la celda. La validación la hace el motor antes
 * de calcular ({@code PreparadorDatos}).
 *
 * @param dosis       concentración o dosis (0 = control), en la unidad del ensayo
 * @param n           número de individuos expuestos
 * @param r           número de individuos muertos (respondieron)
 * @param textoDosis  la concentración tal como la tipeó el usuario (ej. "34,4"); se guarda para
 *                    trazabilidad (ESPECIFICACION §5.3). Puede ser {@code null}
 * @param observacion texto libre de la fila (puede ser {@code null})
 */
public record Grupo(double dosis, int n, int r, String textoDosis, String observacion) {

    /** Crea una fila sin texto original ni observación. */
    public Grupo(double dosis, int n, int r) {
        this(dosis, n, r, null, null);
    }

    /** @return {@code true} si la fila es de control (dosis 0). */
    public boolean esControl() {
        return dosis == 0.0;
    }

    /** @return mortalidad observada r/n (NaN si n = 0). */
    public double proporcion() {
        return n == 0 ? Double.NaN : (double) r / n;
    }
}
