package ar.gob.inta.cl50;

/**
 * Versión de CL50. Se guarda en cada archivo .cl50 y se imprime en cada informe, para saber
 * qué versión del motor calculó un resultado (ESPECIFICACION §5.3 y §10.1).
 *
 * <p>Al publicar una versión, actualizar este valor, el de {@code pom.xml} y CHANGELOG.md.
 */
public final class Version {

    /** Versión actual. */
    public static final String VERSION = "0.1.0";

    private Version() {
    }
}
