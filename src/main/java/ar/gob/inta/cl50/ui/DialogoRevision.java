package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.informe.ResumenClaro;
import ar.gob.inta.cl50.informe.TablasResultados;
import ar.gob.inta.cl50.textos.Textos;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/**
 * Paso de revisión antes del informe (ESPECIFICACION §4.1, paso 5): muestra la tabla de datos
 * completa en grande y pregunta "¿Los datos son correctos?". Es la última barrera contra un error
 * de tipeo antes de que el resultado quede en un PDF.
 */
final class DialogoRevision extends Dialog<Boolean> {

    DialogoRevision(Window duena, Ensayo e) {
        initOwner(duena);
        setTitle(Textos.texto("ui.revisionTitulo"));
        setResizable(true);
        getDialogPane().getStylesheets().add(AplicacionCL50.estilos());
        ButtonType si = new ButtonType(Textos.texto("ui.revisionSi"), ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType(Textos.texto("ui.revisionNo"), ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(si, no);

        VBox v = new VBox(10);
        v.setPadding(new Insets(12));
        v.getStyleClass().add("revision");
        v.getChildren().add(PanelResultados.parrafo(Textos.texto("ui.revisionTexto"), "resumen"));
        String unidad = ResumenClaro.unidad(e.datosGenerales());
        for (Poblacion p : e.poblaciones()) {
            v.getChildren().add(PanelResultados.titulo(p.nombre()));
            v.getChildren().add(PanelResultados.tabla(TablasResultados.datos(p, unidad)));
        }
        ScrollPane sp = new ScrollPane(v);
        sp.setFitToWidth(true);
        sp.setPrefSize(640, 520);
        getDialogPane().setContent(sp);
        setResultConverter(b -> b == si);
    }
}
