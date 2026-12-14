package ar.gob.inta.cl50.motor.ajuste;

import ar.gob.inta.cl50.motor.modelo.Enlace;

import java.util.List;

/**
 * Log-verosimilitud binomial del modelo P = C + (1 − C)·F(a + b·x), con su gradiente, la
 * información OBSERVADA (−hessiano) y la información esperada (Fisher). ESPECIFICACION §6.4.
 *
 * <p>Está escrita en forma general para servir tanto al ajuste de una población como a los
 * ajustes restringidos de las pruebas de hipótesis (§6.8), donde varias poblaciones comparten
 * pendiente o pendiente e intercepto. Cada {@link Bloque} es una población y dice qué posición
 * del vector de parámetros θ usa como a, como b y como C (o el valor fijo de C).
 *
 * <p>Fórmulas por fila (u = a + b·x; Q = 1 − P = (1 − C)·(1 − F(u)), calculada sin restar):
 * <pre>
 *   ℓ      = r·ln P + (n − r)·ln Q
 *   dℓ/dP  = r/P − (n − r)/Q
 *   d²ℓ/dP² = −r/P² − (n − r)/Q²
 *   ∂P/∂a = (1−C)·f(u)     ∂P/∂b = (1−C)·f(u)·x     ∂P/∂C = 1 − F(u)
 *   ∂²P/∂a² = (1−C)·f'(u)  ∂²P/∂a∂b = (1−C)·f'(u)·x  ∂²P/∂b² = (1−C)·f'(u)·x²
 *   ∂²P/∂a∂C = −f(u)       ∂²P/∂b∂C = −f(u)·x         ∂²P/∂C² = 0
 *   Fila de control: P = C, ∂P/∂C = 1.
 *   gradiente_j      = dℓ/dP · ∂P/∂θ_j
 *   info. observada  = −(d²ℓ/dP² · ∂P/∂θ_j · ∂P/∂θ_k + dℓ/dP · ∂²P/∂θ_j∂θ_k)
 *   info. esperada   = n / (P·Q) · ∂P/∂θ_j · ∂P/∂θ_k
 * </pre>
 * Se omite la constante combinatoria ln C(n, r): no cambia el máximo ni las diferencias de
 * verosimilitud.
 */
public final class ModeloVerosimilitud {

    /** Índice de parámetro que indica "C no es parámetro: usar el valor fijo". */
    public static final int FIJO = -1;

    /**
     * Una población dentro del modelo.
     *
     * @param filas  filas que entran en la verosimilitud (la de control solo si C es parámetro)
     * @param indiceA posición de a en θ
     * @param indiceB posición de b en θ
     * @param indiceC posición de C en θ, o {@link #FIJO}
     * @param cFija   valor de C cuando no es parámetro
     */
    public record Bloque(List<FilaAnalisis> filas, int indiceA, int indiceB, int indiceC, double cFija) {
        public Bloque {
            filas = List.copyOf(filas);
        }
    }

    /**
     * Resultado de evaluar el modelo en un θ.
     *
     * @param logVerosimilitud ℓ(θ) (−∞ si θ no es válido, ej. C fuera de [0, 1))
     * @param gradiente        ∂ℓ/∂θ
     * @param infoObservada    −∂²ℓ/∂θ∂θᵀ
     * @param infoEsperada     información de Fisher
     */
    public record Evaluacion(double logVerosimilitud, double[] gradiente, double[][] infoObservada,
                             double[][] infoEsperada) {
        public boolean valida() {
            return Double.isFinite(logVerosimilitud);
        }
    }

    private final Enlace enlace;
    private final List<Bloque> bloques;
    private final int numParametros;

    public ModeloVerosimilitud(Enlace enlace, List<Bloque> bloques, int numParametros) {
        this.enlace = enlace;
        this.bloques = List.copyOf(bloques);
        this.numParametros = numParametros;
    }

    public int numParametros() {
        return numParametros;
    }

    public List<Bloque> bloques() {
        return bloques;
    }

    /** Evalúa ℓ, gradiente y ambas matrices de información en θ. */
    public Evaluacion evaluar(double[] theta) {
        int p = numParametros;
        double ll = 0.0;
        double[] grad = new double[p];
        double[][] obs = new double[p][p];
        double[][] esp = new double[p][p];
        double[] dP = new double[p];
        double[][] d2P = new double[p][p];

        for (Bloque bl : bloques) {
            double a = theta[bl.indiceA()];
            double b = theta[bl.indiceB()];
            double c = bl.indiceC() == FIJO ? bl.cFija() : theta[bl.indiceC()];
            if (!(c >= 0.0 && c < 1.0)) {
                return invalida(p);
            }
            for (FilaAnalisis f : bl.filas()) {
                java.util.Arrays.fill(dP, 0.0);
                for (double[] fila : d2P) {
                    java.util.Arrays.fill(fila, 0.0);
                }
                double prob;
                double q;
                if (f.control()) {
                    // Solo llega aquí si C es parámetro.
                    prob = c;
                    q = 1.0 - c;
                    dP[bl.indiceC()] = 1.0;
                } else {
                    double u = a + b * f.x();
                    double fAcum = enlace.acumulada(u);
                    double fComp = enlace.complemento(u);
                    double dens = enlace.densidad(u);
                    double dDens = enlace.derivadaDensidad(u);
                    prob = c + (1.0 - c) * fAcum;
                    q = (1.0 - c) * fComp;
                    double x = f.x();
                    int ia = bl.indiceA();
                    int ib = bl.indiceB();
                    // Se usa += porque, en los ajustes restringidos, a y b pueden compartir índice
                    // con otro bloque, pero nunca entre sí dentro del mismo bloque.
                    dP[ia] += (1.0 - c) * dens;
                    dP[ib] += (1.0 - c) * dens * x;
                    d2P[ia][ia] += (1.0 - c) * dDens;
                    d2P[ia][ib] += (1.0 - c) * dDens * x;
                    d2P[ib][ia] += (1.0 - c) * dDens * x;
                    d2P[ib][ib] += (1.0 - c) * dDens * x * x;
                    if (bl.indiceC() != FIJO) {
                        int ic = bl.indiceC();
                        dP[ic] += fComp;
                        d2P[ia][ic] -= dens;
                        d2P[ic][ia] -= dens;
                        d2P[ib][ic] -= dens * x;
                        d2P[ic][ib] -= dens * x;
                    }
                }
                int r = f.r();
                int s = f.n() - f.r();
                if ((r > 0 && !(prob > 0)) || (s > 0 && !(q > 0))) {
                    return invalida(p);
                }
                if (r > 0) {
                    ll += r * Math.log(prob);
                }
                if (s > 0) {
                    ll += s * Math.log(q);
                }
                // Un término con conteo 0 no aporta. Se divide en dos pasos (r/P/P, no r/(P·P))
                // porque con P o Q < 1e-154 el producto desborda a 0 y daría 0/0 = NaN
                // (revisión del motor, hallazgo 1).
                double d1 = (r > 0 ? r / prob : 0.0) - (s > 0 ? s / q : 0.0);
                double d2 = -(r > 0 ? r / prob / prob : 0.0) - (s > 0 ? s / q / q : 0.0);
                boolean conFisher = prob > 0 && q > 0;
                for (int j = 0; j < p; j++) {
                    if (dP[j] == 0.0 && rowZero(d2P[j])) {
                        continue;
                    }
                    grad[j] += d1 * dP[j];
                    for (int k = 0; k < p; k++) {
                        obs[j][k] -= d2 * dP[j] * dP[k] + d1 * d2P[j][k];
                        if (conFisher) {
                            // n·P'_j·P'_k/(P·Q), escrito así para no desbordar.
                            esp[j][k] += f.n() * (dP[j] / prob) * (dP[k] / q);
                        }
                    }
                }
            }
        }
        if (!Double.isFinite(ll)) {
            return invalida(p);
        }
        return new Evaluacion(ll, grad, obs, esp);
    }

    /**
     * Log-verosimilitud solo de las filas de dosis (sin el control). Es la que se compara en
     * las pruebas de cociente de verosimilitudes (§6.8): el aporte del control es constante
     * porque C queda fija en su estimación individual.
     */
    public double logVerosimilitudDosis(double[] theta) {
        double ll = 0.0;
        for (Bloque bl : bloques) {
            double a = theta[bl.indiceA()];
            double b = theta[bl.indiceB()];
            double c = bl.indiceC() == FIJO ? bl.cFija() : theta[bl.indiceC()];
            for (FilaAnalisis f : bl.filas()) {
                if (f.control()) {
                    continue;
                }
                double u = a + b * f.x();
                double prob = c + (1.0 - c) * enlace.acumulada(u);
                double q = (1.0 - c) * enlace.complemento(u);
                if (f.r() > 0) {
                    ll += f.r() * Math.log(prob);
                }
                if (f.n() - f.r() > 0) {
                    ll += (f.n() - f.r()) * Math.log(q);
                }
            }
        }
        return ll;
    }

    private static boolean rowZero(double[] fila) {
        for (double v : fila) {
            if (v != 0.0) {
                return false;
            }
        }
        return true;
    }

    private static Evaluacion invalida(int p) {
        return new Evaluacion(Double.NEGATIVE_INFINITY, new double[p], new double[p][p], new double[p][p]);
    }
}
