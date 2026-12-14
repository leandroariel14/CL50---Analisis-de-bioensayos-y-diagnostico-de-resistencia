package ar.gob.inta.cl50.textos;

import java.util.List;
import java.util.ArrayList;
import ar.gob.inta.cl50.motor.Advertencia;
import ar.gob.inta.cl50.motor.ErrorAnalisis;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Acceso a los textos visibles de {@code textos.properties} (ESPECIFICACION §11.4).
 *
 * <p>Los números se formatean con coma decimal (configuración regional es-AR).
 */
public final class Textos {

    /** Configuración regional de la app: español de Argentina (coma decimal). */
    public static final Locale LOCALE = Locale.forLanguageTag("es-AR");

    private static final ResourceBundle BUNDLE = ResourceBundle.getBundle("ar.gob.inta.cl50.textos", LOCALE);

    private Textos() {
    }

    /** Texto de una clave, con parámetros. Si la clave no existe devuelve "??clave??". */
    public static String texto(String clave, Object... parametros) {
        String patron;
        try {
            patron = BUNDLE.getString(clave);
        } catch (MissingResourceException e) {
            return "??" + clave + "??";
        }
        return new MessageFormat(patron, LOCALE).format(parametros);
    }

    /** Mensaje de una advertencia. */
    public static String de(Advertencia a) {
        return de(a, "CL");
    }

    /**
     * Texto de una advertencia con la sigla del ensayo ("CL" o "DL"): "La DL99 está fuera del
     * rango…" en un ensayo de dosis (revisión de la fase 3, I6).
     */
    public static String de(Advertencia a, String sigla) {
        List<Object> p = new ArrayList<>(a.parametros());
        switch (a.codigo()) {
            case EXTRAPOLACION, LIMITE_NEGATIVO -> p.set(0, nivel(sigla, String.valueOf(p.getFirst())));
            case PENDIENTE_NO_SIGNIFICATIVA -> p.add(sigla);
            default -> {
            }
        }
        return texto("advertencia." + a.codigo().name(), p.toArray());
    }

    /**
     * Nombre de un nivel letal a partir de su etiqueta corta: "CL50", "DL90" o, para probit 9,
     * "CL 99,9968 % (probit 9)" (ESPECIFICACION §7).
     */
    public static String nivel(String sigla, String etiqueta) {
        return "P9".equals(etiqueta) ? texto("nivel.probit9", sigla) : sigla + etiqueta;
    }

    /** Mensaje de un error, con el nombre de la población si se conoce. */
    public static String de(ErrorAnalisis e) {
        String msg = texto("error." + e.codigo().name(), e.parametros().toArray());
        return e.poblacion() == null || e.poblacion().isBlank() ? msg : e.poblacion() + ": " + msg;
    }

    /** Texto de un valor de enumeración: clave {@code prefijo.NOMBRE}. */
    public static String de(String prefijo, Enum<?> valor) {
        return texto(prefijo + "." + valor.name());
    }
}
