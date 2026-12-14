package ar.gob.inta.cl50.informe.grafico;

/**
 * Superficie de dibujo mínima. El gráfico se dibuja UNA sola vez en {@link GraficoDosisRespuesta}
 * y se envía a la pantalla (JavaFX) o al PDF (vectorial) con distintas implementaciones, así los
 * dos son idénticos (ESPECIFICACION §11.1).
 *
 * <p>Coordenadas en puntos, origen arriba a la izquierda, y hacia abajo.
 */
public interface Lienzo {

    /** Alineación horizontal del texto respecto del punto dado. */
    enum Alineacion { IZQUIERDA, CENTRO, DERECHA }

    /** Color de trazo y relleno, como 0xRRGGBB. */
    void color(int rgb);

    /** Segmento. */
    void linea(double x1, double y1, double x2, double y2, double grosor, boolean punteada);

    /** Círculo, relleno o solo borde. */
    void circulo(double x, double y, double radio, boolean relleno);

    /**
     * Texto con la línea de base en {@code y}.
     *
     * @param vertical si {@code true}, rotado 90° (se lee de abajo hacia arriba)
     */
    void texto(double x, double y, String texto, double tamano, Alineacion alineacion, boolean vertical);

    /** Ancho aproximado del texto, para no superponer etiquetas. */
    double anchoTexto(String texto, double tamano);
}
