package ar.gob.inta.cl50.datos;

import java.util.List;

/**
 * Resumen de los resultados al momento de guardar, con la versión del motor que los calculó
 * (ESPECIFICACION §5.3). Al reabrir con otra versión se recalcula y, si algo cambió, se avisa:
 * "los resultados difieren de los informados con la vX".
 *
 * @param versionMotor versión de CL50 que calculó
 * @param poblaciones  CL50 y χ² de cada población (NaN si no se pudo calcular)
 */
public record ResumenResultados(String versionMotor, List<Poblacion> poblaciones) {

    /** Resumen de una población. */
    public record Poblacion(String nombre, double cl50, double chi2) {
    }

    public ResumenResultados {
        poblaciones = List.copyOf(poblaciones);
    }

    /** Tolerancia relativa para considerar que un resultado no cambió. */
    private static final double TOLERANCIA = 1e-6;

    /**
     * {@code true} si los resultados son los mismos (mismas poblaciones, CL50 y χ² iguales salvo
     * redondeo). Un valor que antes no se pudo calcular (NaN) y ahora tampoco cuenta como igual.
     */
    public boolean coincideCon(ResumenResultados otro) {
        if (otro == null || otro.poblaciones.size() != poblaciones.size()) {
            return false;
        }
        for (int i = 0; i < poblaciones.size(); i++) {
            Poblacion a = poblaciones.get(i);
            Poblacion b = otro.poblaciones.get(i);
            if (!java.util.Objects.equals(a.nombre(), b.nombre()) || !igual(a.cl50(), b.cl50())
                    || !igual(a.chi2(), b.chi2())) {
                return false;
            }
        }
        return true;
    }

    private static boolean igual(double x, double y) {
        if (Double.isNaN(x) || Double.isNaN(y)) {
            return Double.isNaN(x) && Double.isNaN(y);
        }
        return Math.abs(x - y) <= TOLERANCIA * Math.max(1.0, Math.max(Math.abs(x), Math.abs(y)));
    }
}
