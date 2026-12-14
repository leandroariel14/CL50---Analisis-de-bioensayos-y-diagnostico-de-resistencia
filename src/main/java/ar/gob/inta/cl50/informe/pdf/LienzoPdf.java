package ar.gob.inta.cl50.informe.pdf;

import ar.gob.inta.cl50.informe.grafico.Lienzo;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.util.Matrix;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * {@link Lienzo} sobre una página PDF: el gráfico queda vectorial (se puede ampliar sin perder
 * calidad). Traduce las coordenadas del gráfico (y hacia abajo) a las del PDF (y hacia arriba).
 */
final class LienzoPdf implements Lienzo {

    /** Constante para aproximar un círculo con 4 curvas de Bézier. */
    private static final double K = 0.5522847498;

    private final PDPageContentStream cs;
    private final Fuentes fuentes;
    private final double origenX;
    private final double origenYSup;

    /**
     * @param origenX    x de la esquina superior izquierda del gráfico en la página
     * @param origenYSup y (PDF) de la esquina superior izquierda del gráfico en la página
     */
    LienzoPdf(PDPageContentStream cs, Fuentes fuentes, double origenX, double origenYSup) {
        this.cs = cs;
        this.fuentes = fuentes;
        this.origenX = origenX;
        this.origenYSup = origenYSup;
    }

    private float x(double v) {
        return (float) (origenX + v);
    }

    private float y(double v) {
        return (float) (origenYSup - v);
    }

    @Override
    public void color(int rgb) {
        try {
            float r = ((rgb >> 16) & 0xFF) / 255f;
            float g = ((rgb >> 8) & 0xFF) / 255f;
            float b = (rgb & 0xFF) / 255f;
            cs.setStrokingColor(r, g, b);
            cs.setNonStrokingColor(r, g, b);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void linea(double x1, double y1, double x2, double y2, double grosor, boolean punteada) {
        try {
            cs.setLineWidth((float) grosor);
            cs.setLineDashPattern(punteada ? new float[]{3f, 2.5f} : new float[0], 0);
            cs.moveTo(x(x1), y(y1));
            cs.lineTo(x(x2), y(y2));
            cs.stroke();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void circulo(double cx, double cy, double r, boolean relleno) {
        try {
            float x = x(cx);
            float y = y(cy);
            float k = (float) (K * r);
            float rr = (float) r;
            cs.setLineDashPattern(new float[0], 0);
            cs.setLineWidth(1f);
            cs.moveTo(x + rr, y);
            cs.curveTo(x + rr, y + k, x + k, y + rr, x, y + rr);
            cs.curveTo(x - k, y + rr, x - rr, y + k, x - rr, y);
            cs.curveTo(x - rr, y - k, x - k, y - rr, x, y - rr);
            cs.curveTo(x + k, y - rr, x + rr, y - k, x + rr, y);
            cs.closePath();
            if (relleno) {
                cs.fill();
            } else {
                cs.stroke();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void texto(double tx, double ty, String texto, double tamano, Alineacion al, boolean vertical) {
        try {
            float w = fuentes.ancho(fuentes.normal, texto, (float) tamano);
            float desplaz = switch (al) {
                case IZQUIERDA -> 0f;
                case CENTRO -> -w / 2;
                case DERECHA -> -w;
            };
            cs.beginText();
            cs.setFont(fuentes.normal, (float) tamano);
            if (vertical) {
                cs.setTextMatrix(Matrix.getRotateInstance(Math.PI / 2, x(tx), y(ty) + desplaz));
            } else {
                cs.newLineAtOffset(x(tx) + desplaz, y(ty));
            }
            cs.showText(fuentes.apto(fuentes.normal, texto));
            cs.endText();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public double anchoTexto(String texto, double tamano) {
        return fuentes.ancho(fuentes.normal, texto, (float) tamano);
    }
}
