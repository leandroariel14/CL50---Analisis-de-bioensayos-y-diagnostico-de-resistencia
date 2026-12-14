package ar.gob.inta.cl50.motor.ajuste;

import ar.gob.inta.cl50.datos.RespuestaNatural;
import ar.gob.inta.cl50.motor.Advertencia;
import ar.gob.inta.cl50.motor.CodigoAdvertencia;
import ar.gob.inta.cl50.motor.CodigoError;
import ar.gob.inta.cl50.motor.ErrorAnalisis;
import ar.gob.inta.cl50.motor.algebra.Matrices;
import ar.gob.inta.cl50.motor.modelo.Enlace;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Ajusta el modelo a UNA población, decidiendo cómo tratar la respuesta natural C según las
 * reglas comprobadas del software de referencia (ESPECIFICACION §6.3):
 *
 * <ul>
 *   <li>ESTIMAR con control con muertos → C es parámetro y la fila de control entra en el
 *       ajuste y en el χ².</li>
 *   <li>ESTIMAR con control SIN muertos → El software de referencia no estima C: C = 0, 2 parámetros, el
 *       control no entra en el χ² (comprobado con chor.dat, DECISIONES D-006).</li>
 *   <li>ESTIMAR sin control → se estima C con las dosis si hay al menos 4; si no, C = 0.</li>
 *   <li>Si la C estimada converge a 0 (&lt; 1e-6) → se reajusta con C = 0.</li>
 *   <li>FIJA_CONTROL → C = r/n del control (Abbott); el control no entra en el χ².</li>
 *   <li>NINGUNA → C = 0; el control, si lo hay, se ignora.</li>
 * </ul>
 */
public final class AjustadorIndividual {

    /** Por debajo de este valor se considera que C convergió a 0 (§6.3). */
    public static final double UMBRAL_C_CERO = 1e-6;
    /** Mínimo de dosis para estimar C sin fila de control (3 parámetros + 1 gl). */
    public static final int MIN_DOSIS_C_SIN_CONTROL = 4;
    /**
     * Si b·(x máx − x mín) supera este valor, el ajuste diverge (separación). Se multiplica por
     * el rango de x para que no dependa de la unidad cuando no se usa log10 (revisión,
     * hallazgo 4): con dosis 0,0001–0,0005 la pendiente "normal" es del orden de 10⁴.
     */
    public static final double PENDIENTE_ESCALADA_MAXIMA = 1e3;

    private AjustadorIndividual() {
    }

    /**
     * Resultado del ajuste más las advertencias producidas al decidir el tratamiento de C.
     */
    public record Salida(ResultadoAjuste ajuste, List<Advertencia> advertencias) {
    }

    /**
     * @throws ErrorAnalisis si no se puede ajustar
     */
    public static Salida ajustar(DatosPreparados datos, Enlace enlace, RespuestaNatural modo) {
        List<Advertencia> adv = new ArrayList<>();
        String nombre = datos.nombre();
        verificarRespuesta(datos);

        FilaAnalisis control = datos.control();
        TratamientoC tratamiento;
        double cFija = 0.0;
        boolean incluirControl = false;
        switch (modo) {
            case ESTIMAR -> {
                if (control != null && control.r() == 0) {
                    tratamiento = TratamientoC.CERO;
                    adv.add(Advertencia.de(CodigoAdvertencia.C_NO_ESTIMADA_CONTROL_CERO));
                } else if (control != null) {
                    tratamiento = TratamientoC.ESTIMADA;
                    incluirControl = true;
                } else if (concentracionesDistintas(datos.dosis()) >= MIN_DOSIS_C_SIN_CONTROL) {
                    tratamiento = TratamientoC.ESTIMADA;
                } else {
                    tratamiento = TratamientoC.CERO;
                    adv.add(Advertencia.de(CodigoAdvertencia.C_NO_ESTIMABLE));
                }
            }
            case FIJA_CONTROL -> {
                if (control != null) {
                    tratamiento = TratamientoC.FIJA_CONTROL;
                    cFija = control.proporcion();
                } else {
                    tratamiento = TratamientoC.CERO;
                    adv.add(Advertencia.de(CodigoAdvertencia.C_FIJA_SIN_CONTROL));
                }
            }
            case NINGUNA -> {
                tratamiento = TratamientoC.CERO;
                if (control != null) {
                    adv.add(Advertencia.de(CodigoAdvertencia.CONTROL_IGNORADO));
                }
            }
            default -> throw new IllegalStateException(modo.toString());
        }

        ResultadoAjuste res;
        if (tratamiento == TratamientoC.ESTIMADA) {
            res = ajustarConC(datos, enlace, incluirControl);
            if (res != null && res.c() < UMBRAL_C_CERO) {
                // C convergió al borde (0): se reajusta sin C, como el software de referencia.
                adv.add(Advertencia.de(CodigoAdvertencia.C_EN_CERO));
                res = ajustarCFija(datos, enlace, 0.0, TratamientoC.CERO);
            } else if (res == null && incluirControl) {
                // Con un control con muertos C no puede valer 0: que no converja NO significa
                // "C = 0" (revisión, hallazgo 3). Lo habitual es que, descontada la mortalidad
                // natural, queden datos separados.
                throw new ErrorAnalisis(haySeparacion(datos.dosis(), control.proporcion())
                        ? CodigoError.SEPARACION : CodigoError.NO_CONVERGE, nombre);
            } else if (res == null) {
                // Sin control, C se estima solo con las dosis y puede no ser identificable.
                adv.add(Advertencia.de(CodigoAdvertencia.C_NO_ESTIMABLE));
                res = ajustarCFija(datos, enlace, 0.0, TratamientoC.CERO);
            }
        } else {
            res = ajustarCFija(datos, enlace, cFija, tratamiento);
        }
        if (res == null) {
            throw new ErrorAnalisis(tratamiento == TratamientoC.FIJA_CONTROL && haySeparacion(datos.dosis(), cFija)
                    ? CodigoError.SEPARACION : CodigoError.NO_CONVERGE, nombre);
        }
        if (res.b() * rangoX(datos.dosis()) > PENDIENTE_ESCALADA_MAXIMA) {
            throw new ErrorAnalisis(CodigoError.SEPARACION, nombre);
        }
        if (!(res.b() > 0)) {
            throw new ErrorAnalisis(CodigoError.PENDIENTE_NO_POSITIVA, nombre);
        }
        return new Salida(res, adv);
    }

    /** Comprueba que haya alguna respuesta, que no sea toda 100 % y que no haya separación. */
    private static void verificarRespuesta(DatosPreparados datos) {
        String nombre = datos.nombre();
        boolean algunaMuerte = false;
        boolean algunaSobrevida = false;
        for (FilaAnalisis f : datos.dosis()) {
            algunaMuerte |= f.r() > 0;
            algunaSobrevida |= f.r() < f.n();
        }
        if (!algunaMuerte) {
            throw new ErrorAnalisis(CodigoError.SIN_RESPUESTA, nombre);
        }
        if (!algunaSobrevida) {
            throw new ErrorAnalisis(CodigoError.RESPUESTA_TOTAL, nombre);
        }
        if (haySeparacion(datos.dosis())) {
            throw new ErrorAnalisis(CodigoError.SEPARACION, nombre);
        }
    }

    /**
     * Separación completa o cuasi completa (§6.4): existe una concentración tal que todas las
     * menores tienen 0 % y todas las mayores 100 % (la propia puede tener cualquier valor). En
     * ese caso la pendiente de máxima verosimilitud es infinita.
     */
    static boolean haySeparacion(List<FilaAnalisis> filas) {
        return haySeparacion(filas, 0.0);
    }

    /**
     * Igual, pero contando como "0 %" las concentraciones con mortalidad ≤ c: descontada la
     * mortalidad natural no hay respuesta al producto.
     */
    static boolean haySeparacion(List<FilaAnalisis> filas, double c) {
        // Agrupar por concentración (puede haber réplicas separadas).
        List<double[]> grupos = new ArrayList<>(); // {dosis, n, r}
        for (FilaAnalisis f : filas) {
            if (!grupos.isEmpty() && grupos.getLast()[0] == f.dosis()) {
                grupos.getLast()[1] += f.n();
                grupos.getLast()[2] += f.r();
            } else {
                grupos.add(new double[]{f.dosis(), f.n(), f.r()});
            }
        }
        int m = grupos.size();
        for (int k = 0; k < m; k++) {
            boolean debajoCero = true;
            for (int i = 0; i < k; i++) {
                debajoCero &= grupos.get(i)[2] <= c * grupos.get(i)[1];
            }
            boolean arribaTotal = true;
            for (int i = k + 1; i < m; i++) {
                arribaTotal &= grupos.get(i)[2] == grupos.get(i)[1];
            }
            if (debajoCero && arribaTotal) {
                return true;
            }
        }
        return false;
    }

    /** Cantidad de concentraciones distintas (las réplicas separadas cuentan una vez). */
    static int concentracionesDistintas(List<FilaAnalisis> filas) {
        return (int) filas.stream().mapToDouble(FilaAnalisis::dosis).distinct().count();
    }

    private static double rangoX(List<FilaAnalisis> filas) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (FilaAnalisis f : filas) {
            min = Math.min(min, f.x());
            max = Math.max(max, f.x());
        }
        return max > min ? max - min : 1.0;
    }

    /** Ajuste con C como parámetro (θ = a, b, C). Devuelve {@code null} si no converge. */
    private static ResultadoAjuste ajustarConC(DatosPreparados datos, Enlace enlace, boolean incluirControl) {
        List<FilaAnalisis> filas = new ArrayList<>(datos.dosis());
        if (incluirControl) {
            filas.add(datos.control());
        }
        double c0 = incluirControl
                ? datos.control().proporcion()
                : Math.min(0.2, Math.max(0.001, 0.5 * datos.dosis().getFirst().proporcion()));
        double[] ab = valoresIniciales(datos.dosis(), enlace, c0);
        ModeloVerosimilitud modelo = new ModeloVerosimilitud(enlace,
                List.of(new ModeloVerosimilitud.Bloque(filas, 0, 1, 2, 0.0)), 3);
        Maximizador.Resultado max = Maximizador.maximizar(modelo, new double[]{ab[0], ab[1], c0}, Set.of(2));
        if (!max.convergio()) {
            return null;
        }
        double[] t = max.theta();
        double[][] v = covarianza(max.evaluacion().infoObservada(), datos.nombre());
        double llDosis = modelo.logVerosimilitudDosis(t);
        return new ResultadoAjuste(t[0], t[1], t[2], TratamientoC.ESTIMADA, v,
                max.evaluacion().logVerosimilitud(), llDosis, filas, max.iteraciones());
    }

    /** Ajuste con C fija (θ = a, b). Devuelve {@code null} si no converge. */
    private static ResultadoAjuste ajustarCFija(DatosPreparados datos, Enlace enlace, double c,
                                                TratamientoC tratamiento) {
        List<FilaAnalisis> filas = datos.dosis();
        double[] ab = valoresIniciales(filas, enlace, c);
        ModeloVerosimilitud modelo = new ModeloVerosimilitud(enlace,
                List.of(new ModeloVerosimilitud.Bloque(filas, 0, 1, ModeloVerosimilitud.FIJO, c)), 2);
        Maximizador.Resultado max = Maximizador.maximizar(modelo, ab, Set.of());
        if (!max.convergio()) {
            return null;
        }
        double[] t = max.theta();
        double[][] v = covarianza(max.evaluacion().infoObservada(), datos.nombre());
        double ll = max.evaluacion().logVerosimilitud();
        return new ResultadoAjuste(t[0], t[1], c, tratamiento, v, ll, ll, filas, max.iteraciones());
    }

    /**
     * V = inversa de la información observada (§6.4). Con la información esperada los
     * resultados NO coinciden con el software de referencia (DECISIONES D-001).
     */
    private static double[][] covarianza(double[][] infoObservada, String nombre) {
        if (!Matrices.esDefinidaPositiva(infoObservada)) {
            throw new ErrorAnalisis(CodigoError.MATRIZ_SINGULAR, nombre);
        }
        double[][] v = Matrices.inversa(infoObservada);
        if (v == null) {
            throw new ErrorAnalisis(CodigoError.MATRIZ_SINGULAR, nombre);
        }
        return v;
    }

    /**
     * Valores iniciales de (a, b): regresión lineal ponderada (pesos n) de F⁻¹ de la mortalidad
     * corregida por C contra x. Las proporciones 0 y 1 se reemplazan por 0,25/n y 1 − 0,25/n.
     */
    static double[] valoresIniciales(List<FilaAnalisis> filas, Enlace enlace, double c) {
        double sw = 0, sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (FilaAnalisis f : filas) {
            double p = (f.proporcion() - c) / (1.0 - c);
            double min = 0.25 / f.n();
            p = Math.min(Math.max(p, min), 1.0 - min);
            double y = enlace.inversa(p);
            double w = f.n();
            sw += w;
            sx += w * f.x();
            sy += w * y;
            sxx += w * f.x() * f.x();
            sxy += w * f.x() * y;
        }
        double den = sw * sxx - sx * sx;
        double b = den > 0 ? (sw * sxy - sx * sy) / den : 1.0;
        if (!(b > 0)) {
            b = 1.0;
        }
        double a = (sy - b * sx) / sw;
        return new double[]{a, b};
    }
}
