package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.datos.LectorNumeros;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.ReferenciaResistencia;
import ar.gob.inta.cl50.datos.ValoresPublicados;
import ar.gob.inta.cl50.informe.Formato;
import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.ui.modelo.PoblacionEditable;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.OptionalDouble;

/**
 * Carga o edición de una cepa de referencia (ESPECIFICACION §9.2): con datos crudos (preferido)
 * o con valores publicados (CL50 con IC 95 % y, opcionalmente, CL99 con IC).
 */
final class DialogoReferencia extends Dialog<ReferenciaResistencia> {

    private final TextField nombre = new TextField();
    /** Producto de la referencia: de la misma lista cerrada que el ensayo (D-028). */
    private final javafx.beans.property.StringProperty productoValor = new javafx.beans.property.SimpleStringProperty("");
    private final SelectorProducto producto = new SelectorProducto(productoValor);
    private final TextField unidad = new TextField();
    private final RadioButton crudos = new RadioButton(Textos.texto("ui.refDatosCrudos"));
    private final RadioButton publicados = new RadioButton(Textos.texto("ui.refPublicados"));
    private final TextField cl50 = campo();
    private final TextField cl50Inf = campo();
    private final TextField cl50Sup = campo();
    private final TextField cl99 = campo();
    private final TextField cl99Inf = campo();
    private final TextField cl99Sup = campo();
    private final TextField cita = new TextField();
    private final PoblacionEditable datos;
    private final Label error = new Label();
    /** Si se marca, la referencia también se guarda en la biblioteca. */
    final CheckBox guardarEnBiblioteca = new CheckBox(Textos.texto("ui.refGuardarBiblioteca"));

    DialogoReferencia(Window duena, ReferenciaResistencia inicial, String productoEnsayo, String unidadEnsayo) {
        initOwner(duena);
        setTitle(Textos.texto("ui.refTitulo"));
        setResizable(true);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        getDialogPane().getStylesheets().add(AplicacionCL50.estilos());

        ToggleGroup tg = new ToggleGroup();
        crudos.setToggleGroup(tg);
        publicados.setToggleGroup(tg);
        guardarEnBiblioteca.setSelected(true);

        if (inicial != null) {
            nombre.setText(inicial.nombre());
            productoValor.set(nulo(inicial.producto()));
            unidad.setText(nulo(inicial.unidad()));
        } else {
            productoValor.set(nulo(productoEnsayo));
            unidad.setText(nulo(unidadEnsayo));
        }
        datos = inicial != null && inicial.datos() != null ? PoblacionEditable.de(inicial.datos())
                : new PoblacionEditable(Textos.texto("ui.referencia"));
        if (inicial != null && inicial.publicados() != null) {
            ValoresPublicados v = inicial.publicados();
            cl50.setText(Formato.exacto(v.cl50()));
            cl50Inf.setText(v.cl50Inf() == null ? "" : Formato.exacto(v.cl50Inf()));
            cl50Sup.setText(v.cl50Sup() == null ? "" : Formato.exacto(v.cl50Sup()));
            if (v.cl99() != null) {
                cl99.setText(Formato.exacto(v.cl99()));
                cl99Inf.setText(v.cl99Inf() == null ? "" : Formato.exacto(v.cl99Inf()));
                cl99Sup.setText(v.cl99Sup() == null ? "" : Formato.exacto(v.cl99Sup()));
            }
            cita.setText(nulo(v.cita()));
        }
        (inicial == null || inicial.tipo() == ReferenciaResistencia.Tipo.DATOS_CRUDOS ? crudos : publicados)
                .setSelected(true);

        GridPane cabecera = new GridPane();
        cabecera.setHgap(8);
        cabecera.setVgap(6);
        cabecera.addRow(0, new Label(Textos.texto("ui.refNombre")), nombre);
        cabecera.addRow(1, new Label(Textos.texto("campo.producto")), producto);
        cabecera.addRow(2, new Label(Textos.texto("campo.unidad")), unidad);
        nombre.setPromptText(Textos.texto("ui.refEjemploNombre"));
        nombre.setPrefColumnCount(28);

        GridPane pub = new GridPane();
        pub.setHgap(8);
        pub.setVgap(6);
        pub.addRow(0, new Label(""), new Label(Textos.texto("tabla.valor")), new Label(Textos.texto("ui.refInf")),
                new Label(Textos.texto("ui.refSup")));
        pub.addRow(1, new Label(Textos.texto("ui.refCl50")), cl50, cl50Inf, cl50Sup);
        pub.addRow(2, new Label(Textos.texto("ui.refCl99")), cl99, cl99Inf, cl99Sup);
        pub.add(new Label(Textos.texto("ui.refCita")), 0, 3);
        pub.add(cita, 1, 3, 3, 1);
        pub.add(PanelResultados.parrafo(Textos.texto("resistencia.publicada"), "nota"), 0, 4, 4, 1);

        TablaDatos tabla = new TablaDatos(datos);
        tabla.setPrefHeight(260);
        StackPane cuerpo = new StackPane(tabla, pub);
        Runnable alternar = () -> {
            tabla.setVisible(crudos.isSelected());
            pub.setVisible(publicados.isSelected());
        };
        tg.selectedToggleProperty().addListener(o -> alternar.run());
        alternar.run();

        error.getStyleClass().add("advertencia-grave");
        error.setWrapText(true);
        error.visibleProperty().bind(error.textProperty().isNotEmpty()); // sin recuadro vacío
        error.managedProperty().bind(error.visibleProperty());
        VBox v = new VBox(10, cabecera, new HBox(16, crudos, publicados), cuerpo, guardarEnBiblioteca, error);
        v.setPadding(new Insets(10));
        v.setPrefWidth(560);
        getDialogPane().setContent(v);

        getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                construir();
            } catch (IllegalArgumentException ex) {
                error.setText(ex.getMessage());
                ev.consume();
            }
        });
        setResultConverter(b -> b == ButtonType.OK ? construir() : null);
    }

    private ReferenciaResistencia construir() {
        if (nombre.getText().isBlank()) {
            throw new IllegalArgumentException(Textos.texto("ui.refFaltaNombre"));
        }
        if (crudos.isSelected()) {
            Poblacion p = datos.aPoblacion();
            if (p.grupos().isEmpty() || !datos.problemas().isEmpty()) {
                throw new IllegalArgumentException(Textos.texto("ui.refDatosInvalidos"));
            }
            return new ReferenciaResistencia(nombre.getText().strip(), (productoValor.get() == null || productoValor.get().isBlank() ? null : productoValor.get().strip()), vacioANulo(unidad),
                    ReferenciaResistencia.Tipo.DATOS_CRUDOS, new Poblacion(nombre.getText().strip(), p.grupos()), null);
        }
        double c = numero(cl50, true);
        // Los límites son opcionales (D-027): muchas veces solo se conoce la CL50.
        Double i = opcional(cl50Inf);
        Double s = opcional(cl50Sup);
        Double c99 = opcional(cl99);
        Double i99 = c99 == null ? null : opcional(cl99Inf);
        Double s99 = c99 == null ? null : opcional(cl99Sup);
        if (!(c > 0) || !limitesBien(c, i, s) || (c99 != null && !limitesBien(c99, i99, s99))) {
            throw new IllegalArgumentException(Textos.texto("error.REFERENCIA_INVALIDA"));
        }
        return new ReferenciaResistencia(nombre.getText().strip(), (productoValor.get() == null || productoValor.get().isBlank() ? null : productoValor.get().strip()), vacioANulo(unidad),
                ReferenciaResistencia.Tipo.VALORES_PUBLICADOS, null,
                new ValoresPublicados(c, i, s, c99, i99, s99, cita.getText().strip()));
    }

    private static Double opcional(TextField t) {
        double d = numero(t, false);
        return Double.isNaN(d) ? null : d;
    }

    /** Sin límites, o los dos y encerrando la CL. */
    private static boolean limitesBien(double c, Double i, Double s) {
        return (i == null && s == null) || (i != null && s != null && i > 0 && i <= c && c <= s);
    }

    private static double numero(TextField t, boolean obligatorio) {
        if (LectorNumeros.ambiguoMiles(t.getText())) {
            throw new IllegalArgumentException(t.getText().strip() + ": " + Textos.texto("celda.ambiguoMiles"));
        }
        OptionalDouble d = LectorNumeros.decimal(t.getText());
        // Un texto que no es número es un error aunque el campo sea opcional (no se ignora).
        if (d.isEmpty() && (obligatorio || !LectorNumeros.vacio(t.getText()))) {
            throw new IllegalArgumentException(Textos.texto("ui.refNumeroInvalido", t.getText()));
        }
        return d.orElse(Double.NaN);
    }

    private static TextField campo() {
        TextField t = new TextField();
        t.setPrefColumnCount(7);
        return t;
    }

    private static String nulo(String s) {
        return s == null ? "" : s;
    }

    private static String vacioANulo(TextField t) {
        return t.getText().isBlank() ? null : t.getText().strip();
    }
}
