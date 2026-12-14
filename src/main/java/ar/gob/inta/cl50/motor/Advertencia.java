package ar.gob.inta.cl50.motor;

import java.util.List;

/**
 * Advertencia sobre los datos o el ajuste: se calcula igual, pero el usuario debe verla
 * (ESPECIFICACION §8.2). El texto está en {@code textos.properties} con la clave
 * {@code advertencia.<CODIGO>}.
 *
 * @param codigo     qué pasó
 * @param parametros valores para armar el mensaje (en el orden documentado en el código)
 */
public record Advertencia(CodigoAdvertencia codigo, List<Object> parametros) {

    public Advertencia {
        parametros = List.copyOf(parametros);
    }

    public static Advertencia de(CodigoAdvertencia codigo, Object... parametros) {
        return new Advertencia(codigo, List.of(parametros));
    }
}
