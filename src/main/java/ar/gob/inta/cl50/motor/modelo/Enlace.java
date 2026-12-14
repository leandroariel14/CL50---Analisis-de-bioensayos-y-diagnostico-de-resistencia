package ar.gob.inta.cl50.motor.modelo;

import ar.gob.inta.cl50.datos.Modelo;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.motor.distribuciones.Distribuciones;

/**
 * Función de enlace del modelo dosis-respuesta: F (acumulada), su complemento, su densidad f,
 * la derivada f' y la inversa F⁻¹. ESPECIFICACION §6.2.
 *
 * <p>El modelo es P(x) = C + (1 − C)·F(a + b·x). Agregar un modelo nuevo (ej. Weibull) consiste
 * en implementar esta interfaz y sumarla a {@link #de(Modelo)}; ver docs/ARQUITECTURA.md.
 */
public sealed interface Enlace permits Enlace.Probit, Enlace.Logit {

    /** F(u). */
    double acumulada(double u);

    /** 1 − F(u), calculada sin restar para no perder precisión cuando F(u) ≈ 1. */
    double complemento(double u);

    /** f(u) = F'(u). */
    double densidad(double u);

    /** f'(u) = F''(u). Se usa en el hessiano (información observada, §6.4). */
    double derivadaDensidad(double u);

    /** F⁻¹(p). */
    double inversa(double p);

    /**
     * Valor de z para un nivel de CL. Para probit 9 el software de referencia usa z = 4,000157 (no la inversa
     * exacta); en logit, a falta de evidencia, se usa la inversa de 0,999968 (§16, sin validar).
     */
    default double z(NivelLetal nivel) {
        if (nivel.probit9() && this instanceof Probit) {
            return NivelLetal.Z_PROBIT_9;
        }
        return inversa(nivel.proporcion());
    }

    /** Devuelve el enlace correspondiente a un modelo. */
    static Enlace de(Modelo modelo) {
        return switch (modelo) {
            case PROBIT -> new Probit();
            case LOGIT -> new Logit();
        };
    }

    /** Probit: F = Φ, la normal estándar. En el software de referencia no se suma 5 a los probits. */
    record Probit() implements Enlace {
        @Override
        public double acumulada(double u) {
            return Distribuciones.normalAcumulada(u);
        }

        @Override
        public double complemento(double u) {
            return Distribuciones.normalCola(u);
        }

        @Override
        public double densidad(double u) {
            return Distribuciones.normalDensidad(u);
        }

        @Override
        public double derivadaDensidad(double u) {
            // φ'(u) = −u·φ(u)
            return -u * Distribuciones.normalDensidad(u);
        }

        @Override
        public double inversa(double p) {
            return Distribuciones.normalInversa(p);
        }
    }

    /** Logit: F(u) = 1 / (1 + e^(−u)). */
    record Logit() implements Enlace {
        @Override
        public double acumulada(double u) {
            return u >= 0 ? 1.0 / (1.0 + Math.exp(-u)) : Math.exp(u) / (1.0 + Math.exp(u));
        }

        @Override
        public double complemento(double u) {
            return acumulada(-u);
        }

        @Override
        public double densidad(double u) {
            // f = F·(1 − F)
            return acumulada(u) * complemento(u);
        }

        @Override
        public double derivadaDensidad(double u) {
            // f' = f·(1 − 2F) = f·((1 − F) − F)
            return densidad(u) * (complemento(u) - acumulada(u));
        }

        @Override
        public double inversa(double p) {
            return Math.log(p / (1.0 - p));
        }
    }
}
