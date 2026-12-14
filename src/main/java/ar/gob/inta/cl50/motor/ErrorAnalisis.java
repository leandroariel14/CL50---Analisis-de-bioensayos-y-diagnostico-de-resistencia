package ar.gob.inta.cl50.motor;

import java.util.Arrays;
import java.util.List;

/**
 * Error que impide calcular un análisis. Lleva un {@link CodigoError} y sus parámetros; la
 * interfaz arma el mensaje en español con {@code textos.properties}.
 */
public class ErrorAnalisis extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final CodigoError codigo;
    private final transient List<Object> parametros;
    private final String poblacion;

    public ErrorAnalisis(CodigoError codigo, String poblacion, Object... parametros) {
        super(codigo + (poblacion == null ? "" : " [" + poblacion + "]") + " " + Arrays.toString(parametros));
        this.codigo = codigo;
        this.poblacion = poblacion;
        this.parametros = List.of(parametros);
    }

    public CodigoError codigo() {
        return codigo;
    }

    public List<Object> parametros() {
        return parametros;
    }

    /** Nombre de la población donde ocurrió (puede ser {@code null}). */
    public String poblacion() {
        return poblacion;
    }
}
