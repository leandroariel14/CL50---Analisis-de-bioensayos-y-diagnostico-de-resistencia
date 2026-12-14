package ar.gob.inta.cl50.motor.algebra;

/**
 * Álgebra lineal mínima para matrices chicas (2×2 a unas decenas de filas): inversa,
 * resolución de sistemas y comprobación de "definida positiva".
 *
 * <p>Se programa aquí para no agregar una biblioteca grande por tres operaciones. Las matrices
 * son {@code double[fila][columna]} y nunca se modifican las recibidas.
 */
public final class Matrices {

    private Matrices() {
    }

    /**
     * Factorización de Cholesky. Sirve para saber si una matriz simétrica es definida positiva
     * (la información observada debe serlo en un máximo de la verosimilitud, §6.4).
     *
     * @return la matriz triangular inferior L con A = L·Lᵀ, o {@code null} si A no es definida
     *         positiva
     */
    public static double[][] cholesky(double[][] a) {
        int n = a.length;
        double[][] l = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j <= i; j++) {
                double suma = a[i][j];
                for (int k = 0; k < j; k++) {
                    suma -= l[i][k] * l[j][k];
                }
                if (i == j) {
                    if (!(suma > 0) || !Double.isFinite(suma)) {
                        return null;
                    }
                    l[i][i] = Math.sqrt(suma);
                } else {
                    l[i][j] = suma / l[j][j];
                }
            }
        }
        return l;
    }

    /** @return {@code true} si la matriz simétrica es definida positiva. */
    public static boolean esDefinidaPositiva(double[][] a) {
        return cholesky(a) != null;
    }

    /**
     * Resuelve A·x = b con A simétrica definida positiva (vía Cholesky).
     *
     * @return x, o {@code null} si A no es definida positiva
     */
    public static double[] resolverDefinidaPositiva(double[][] a, double[] b) {
        double[][] l = cholesky(a);
        if (l == null) {
            return null;
        }
        int n = b.length;
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            double s = b[i];
            for (int k = 0; k < i; k++) {
                s -= l[i][k] * y[k];
            }
            y[i] = s / l[i][i];
        }
        double[] x = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            double s = y[i];
            for (int k = i + 1; k < n; k++) {
                s -= l[k][i] * x[k];
            }
            x[i] = s / l[i][i];
        }
        return x;
    }

    /**
     * Inversa por eliminación de Gauss-Jordan con pivoteo parcial.
     *
     * @return la inversa, o {@code null} si la matriz es singular
     */
    public static double[][] inversa(double[][] a) {
        int n = a.length;
        double[][] m = new double[n][2 * n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(a[i], 0, m[i], 0, n);
            m[i][n + i] = 1.0;
        }
        for (int col = 0; col < n; col++) {
            int piv = col;
            for (int f = col + 1; f < n; f++) {
                if (Math.abs(m[f][col]) > Math.abs(m[piv][col])) {
                    piv = f;
                }
            }
            if (m[piv][col] == 0.0 || !Double.isFinite(m[piv][col])) {
                return null;
            }
            double[] tmp = m[col];
            m[col] = m[piv];
            m[piv] = tmp;
            double p = m[col][col];
            for (int j = 0; j < 2 * n; j++) {
                m[col][j] /= p;
            }
            for (int f = 0; f < n; f++) {
                if (f != col && m[f][col] != 0.0) {
                    double factor = m[f][col];
                    for (int j = 0; j < 2 * n; j++) {
                        m[f][j] -= factor * m[col][j];
                    }
                }
            }
        }
        double[][] inv = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(m[i], n, inv[i], 0, n);
        }
        return inv;
    }
}
