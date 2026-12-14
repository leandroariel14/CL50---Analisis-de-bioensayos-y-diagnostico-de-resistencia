package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.informe.grafico.GraficoDosisRespuesta;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.transform.Transform;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;

/** Gráfico dosis-respuesta en pantalla; se redibuja al cambiar de tamaño. */
final class VistaGrafico extends Pane {

    private final Canvas canvas = new Canvas();
    private AnalizadorEnsayo.Resultado resultado;
    private GraficoDosisRespuesta.Opciones opciones = GraficoDosisRespuesta.Opciones.porDefecto();

    VistaGrafico() {
        getChildren().add(canvas);
        setMinHeight(320);
        setPrefHeight(360);
        widthProperty().addListener(o -> redibujar());
        heightProperty().addListener(o -> redibujar());
    }

    void mostrar(AnalizadorEnsayo.Resultado r, GraficoDosisRespuesta.Opciones op) {
        this.resultado = r;
        this.opciones = op;
        redibujar();
    }

    private void redibujar() {
        double w = getWidth();
        double h = getHeight();
        canvas.setWidth(w);
        canvas.setHeight(h);
        var g = canvas.getGraphicsContext2D();
        g.setFill(Color.WHITE);
        g.fillRect(0, 0, w, h);
        if (resultado != null && w > 50 && h > 50) {
            GraficoDosisRespuesta.dibujar(new LienzoFx(g), resultado, w, h, opciones);
        }
    }

    /** Guarda el gráfico como PNG al doble de resolución (§4.5). */
    void guardarPng(Path destino) throws IOException {
        SnapshotParameters sp = new SnapshotParameters();
        sp.setTransform(Transform.scale(2, 2));
        WritableImage img = canvas.snapshot(sp, null);
        ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", destino.toFile());
    }
}
