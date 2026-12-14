package ar.gob.inta.cl50.motor.ajuste;

import ar.gob.inta.cl50.motor.algebra.Matrices;

import java.util.Set;

/**
 * Busca el máximo de la log-verosimilitud (ESPECIFICACION §6.4).
 *
 * <p>Algoritmo: en cada iteración se intenta un paso de Newton-Raphson (con la información
 * observada, convergencia rápida cerca del máximo); si esa matriz no es definida positiva se usa
 * Fisher scoring (información esperada, siempre definida positiva y más estable lejos del
 * máximo). El paso se reduce a la mitad hasta que la verosimilitud no empeore ("backtracking").
 * Los parámetros C se mantienen en [0, 1): si un paso los llevaría por debajo de 0, se acorta
 * para que C quede a mitad de camino hacia 0.
 *
 * <p>Convergencia: cambio relativo de los parámetros &lt; 1e-10 y |gradiente| &lt; 1e-8, con un
 * máximo de 200 iteraciones.
 */
public final class Maximizador {

    /** Máximo de iteraciones (§6.4). */
    public static final int MAX_ITERACIONES = 200;
    /** Tolerancia del cambio relativo de los parámetros. */
    public static final double TOLERANCIA_PASO = 1e-10;
    /** Tolerancia del gradiente. */
    public static final double TOLERANCIA_GRADIENTE = 1e-8;
    /**
     * Gradiente aceptado cuando el paso ya no puede mejorar ℓ en doble precisión (máximo
     * alcanzado al límite de la aritmética). Más laxa que {@link #TOLERANCIA_GRADIENTE} a
     * propósito: en ese punto exigir 1e-8 declararía "no converge" a ajustes correctos.
     */
    public static final double TOLERANCIA_GRADIENTE_RESERVA = 1e-6;

    /**
     * Resultado de la maximización.
     *
     * @param theta       parámetros en el máximo
     * @param evaluacion  evaluación del modelo en {@code theta}
     * @param iteraciones iteraciones usadas
     * @param convergio   si se alcanzó la tolerancia
     */
    public record Resultado(double[] theta, ModeloVerosimilitud.Evaluacion evaluacion, int iteraciones,
                            boolean convergio) {
    }

    private Maximizador() {
    }

    /**
     * @param modelo   modelo a maximizar
     * @param inicio   valores iniciales (deben dar una verosimilitud finita)
     * @param indicesC posiciones de θ que son respuestas naturales (se mantienen en [0, 1))
     */
    public static Resultado maximizar(ModeloVerosimilitud modelo, double[] inicio, Set<Integer> indicesC) {
        double[] theta = inicio.clone();
        ModeloVerosimilitud.Evaluacion ev = modelo.evaluar(theta);
        if (!ev.valida()) {
            return new Resultado(theta, ev, 0, false);
        }
        for (int it = 1; it <= MAX_ITERACIONES; it++) {
            double[] paso = Matrices.resolverDefinidaPositiva(ev.infoObservada(), ev.gradiente());
            boolean esNewton = paso != null;
            if (paso == null) {
                paso = Matrices.resolverDefinidaPositiva(ev.infoEsperada(), ev.gradiente());
            }
            if (paso == null) {
                return new Resultado(theta, ev, it, false);
            }
            Intento intento = buscarPaso(modelo, theta, ev, paso, indicesC);
            if (intento == null && esNewton) {
                // Newton no mejoró: probar con Fisher scoring.
                double[] pasoFisher = Matrices.resolverDefinidaPositiva(ev.infoEsperada(), ev.gradiente());
                if (pasoFisher != null) {
                    intento = buscarPaso(modelo, theta, ev, pasoFisher, indicesC);
                }
            }
            if (intento == null) {
                // No se puede mejorar más: es un máximo si el gradiente ya es chico.
                return new Resultado(theta, ev, it, maxAbs(ev.gradiente()) < TOLERANCIA_GRADIENTE_RESERVA);
            }
            double cambio = 0.0;
            for (int j = 0; j < theta.length; j++) {
                cambio = Math.max(cambio, Math.abs(intento.theta[j] - theta[j]) / Math.max(1.0, Math.abs(theta[j])));
            }
            theta = intento.theta;
            ev = intento.evaluacion;
            if (cambio < TOLERANCIA_PASO && maxAbs(ev.gradiente()) < TOLERANCIA_GRADIENTE) {
                return new Resultado(theta, ev, it, true);
            }
            if (cambio < 1e-14) {
                // El paso ya no cambia nada en doble precisión.
                return new Resultado(theta, ev, it, maxAbs(ev.gradiente()) < TOLERANCIA_GRADIENTE_RESERVA);
            }
        }
        return new Resultado(theta, ev, MAX_ITERACIONES, false);
    }

    private record Intento(double[] theta, ModeloVerosimilitud.Evaluacion evaluacion) {
    }

    private static Intento buscarPaso(ModeloVerosimilitud modelo, double[] theta,
                                      ModeloVerosimilitud.Evaluacion ev, double[] paso, Set<Integer> indicesC) {
        double lambda = 1.0;
        for (int i : indicesC) {
            double nuevo = theta[i] + paso[i];
            if (nuevo < 0.0 && paso[i] != 0.0) {
                lambda = Math.min(lambda, (0.5 * theta[i]) / -paso[i]);
            }
        }
        double tolerancia = 1e-12 * Math.max(1.0, Math.abs(ev.logVerosimilitud()));
        for (int k = 0; k < 60 && lambda > 1e-14; k++) {
            double[] candidato = new double[theta.length];
            for (int j = 0; j < theta.length; j++) {
                candidato[j] = theta[j] + lambda * paso[j];
            }
            ModeloVerosimilitud.Evaluacion evNueva = modelo.evaluar(candidato);
            if (evNueva.valida() && evNueva.logVerosimilitud() >= ev.logVerosimilitud() - tolerancia) {
                return new Intento(candidato, evNueva);
            }
            lambda /= 2.0;
        }
        return null;
    }

    private static double maxAbs(double[] v) {
        double m = 0.0;
        for (double x : v) {
            m = Math.max(m, Math.abs(x));
        }
        return m;
    }
}
