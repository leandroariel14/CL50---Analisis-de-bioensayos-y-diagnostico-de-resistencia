package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.informe.grafico.Lienzo;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

/** {@link Lienzo} sobre un Canvas de JavaFX (el gráfico de la pantalla). */
final class LienzoFx implements Lienzo {

    private final GraphicsContext g;

    LienzoFx(GraphicsContext g) {
        this.g = g;
    }

    @Override
    public void color(int rgb) {
        Color c = Color.rgb((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
        g.setStroke(c);
        g.setFill(c);
    }

    @Override
    public void linea(double x1, double y1, double x2, double y2, double grosor, boolean punteada) {
        g.setLineWidth(grosor);
        g.setLineDashes(punteada ? new double[]{4, 3} : null);
        g.strokeLine(x1, y1, x2, y2);
    }

    @Override
    public void circulo(double x, double y, double r, boolean relleno) {
        g.setLineDashes((double[]) null);
        g.setLineWidth(1.2);
        if (relleno) {
            g.fillOval(x - r, y - r, 2 * r, 2 * r);
        } else {
            g.strokeOval(x - r, y - r, 2 * r, 2 * r);
        }
    }

    @Override
    public void texto(double x, double y, String texto, double tamano, Alineacion al, boolean vertical) {
        g.setFont(Font.font(tamano + 1.5));
        g.setTextBaseline(VPos.BASELINE);
        g.setTextAlign(switch (al) {
            case IZQUIERDA -> TextAlignment.LEFT;
            case CENTRO -> TextAlignment.CENTER;
            case DERECHA -> TextAlignment.RIGHT;
        });
        if (vertical) {
            g.save();
            g.translate(x, y);
            g.rotate(-90);
            g.fillText(texto, 0, 0);
            g.restore();
        } else {
            g.fillText(texto, x, y);
        }
    }

    @Override
    public double anchoTexto(String texto, double tamano) {
        Text t = new Text(texto);
        t.setFont(Font.font(tamano + 1.5));
        return t.getLayoutBounds().getWidth();
    }
}
