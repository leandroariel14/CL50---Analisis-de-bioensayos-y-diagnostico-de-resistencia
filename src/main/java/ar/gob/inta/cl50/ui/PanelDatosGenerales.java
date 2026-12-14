package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.datos.DatosGenerales;
import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.ui.modelo.EnsayoEditable;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Datos generales del ensayo (ESPECIFICACION §4.2). Los obligatorios arriba; los opcionales y los
 * campos adicionales en un panel plegable para no recargar la pantalla.
 */
final class PanelDatosGenerales extends VBox {

    /** Unidades frecuentes; se puede escribir otra. */
    static final List<String> UNIDADES = List.of("ppm", "%", "mg/L", "µg/mL", "mg/kg", "µg/insecto", "µg/cm²");

    /** Campos adicionales sugeridos (§4.2), a confirmar con el laboratorio. */
    static final List<String> CAMPOS_SUGERIDOS = List.of(Textos.texto("ui.camposSugeridos").split("\\s*;\\s*"));

    PanelDatosGenerales(EnsayoEditable e) {
        super(6);
        GridPane g = grilla();
        int f = 0;
        TextField titulo = new TextField();
        titulo.textProperty().bindBidirectional(e.titulo);
        titulo.setPromptText(Textos.texto("ui.ejemploTitulo"));
        g.addRow(f++, etiqueta("campo.titulo", true), titulo);

        // Lista cerrada (D-028): el producto se elige, no se escribe, para evitar errores de tipeo.
        SelectorProducto producto = new SelectorProducto(e.producto);
        ComboBox<String> unidad = new ComboBox<>(FXCollections.observableArrayList(UNIDADES));
        unidad.setEditable(true);
        unidad.setPrefWidth(110);
        unidad.getEditor().textProperty().bindBidirectional(e.unidad);
        HBox prodUnidad = new HBox(6, producto, fija(new Label(Textos.texto("campo.unidad"))), unidad);
        prodUnidad.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(producto, Priority.ALWAYS);
        g.addRow(f++, etiqueta("campo.producto", true), prodUnidad);

        ComboBox<DatosGenerales.TipoMagnitud> tipo = new ComboBox<>(
                FXCollections.observableArrayList(DatosGenerales.TipoMagnitud.values()));
        tipo.valueProperty().bindBidirectional(e.tipoMagnitud);
        tipo.setConverter(new StringConverter<>() {
            @Override
            public String toString(DatosGenerales.TipoMagnitud t) {
                return t == null ? "" : Textos.de("tipoMagnitud", t);
            }

            @Override
            public DatosGenerales.TipoMagnitud fromString(String s) {
                return null;
            }
        });
        DatePicker fecha = new DatePicker();
        fecha.valueProperty().bindBidirectional(e.fecha);
        fecha.setConverter(convertidorFecha());
        fecha.setPrefWidth(130);
        tipo.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        fecha.setMinWidth(120);
        HBox tipoFecha = new HBox(6, tipo, fija(new Label(Textos.texto("campo.fecha"))), fecha);
        tipoFecha.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        g.addRow(f++, etiqueta("campo.tipoMagnitud", true), tipoFecha);
        getChildren().add(g);

        // Opcionales
        GridPane opc = grilla();
        int o = 0;
        TextField inv = new TextField();
        inv.textProperty().bindBidirectional(e.investigador);
        opc.addRow(o++, etiqueta("campo.investigador", false), inv);
        TextField origen = new TextField();
        origen.textProperty().bindBidirectional(e.poblacionOrigen);
        opc.addRow(o++, etiqueta("campo.poblacionOrigen", false), origen);
        TextArea obs = new TextArea();
        obs.setPrefRowCount(2);
        obs.setWrapText(true);
        obs.textProperty().bindBidirectional(e.observaciones);
        opc.addRow(o++, etiqueta("campo.observaciones", false), obs);

        VBox adicionales = new VBox(4);
        Runnable redibujar = () -> {
            adicionales.getChildren().clear();
            for (EnsayoEditable.CampoAdicional c : e.camposAdicionales) {
                ComboBox<String> nombre = new ComboBox<>(FXCollections.observableArrayList(CAMPOS_SUGERIDOS));
                nombre.setEditable(true);
                nombre.setPrefWidth(190);
                nombre.getEditor().textProperty().bindBidirectional(c.nombreProperty());
                TextField valor = new TextField();
                valor.textProperty().bindBidirectional(c.valorProperty());
                HBox.setHgrow(valor, Priority.ALWAYS);
                Button quitar = new Button("✕");
                quitar.getStyleClass().add("boton-chico");
                quitar.setOnAction(ev -> e.camposAdicionales.remove(c));
                adicionales.getChildren().add(new HBox(4, nombre, valor, quitar));
            }
        };
        e.camposAdicionales.addListener((javafx.collections.ListChangeListener<EnsayoEditable.CampoAdicional>) ch -> {
            boolean estructura = false;
            while (ch.next()) {
                estructura |= ch.wasAdded() || ch.wasRemoved();
            }
            if (estructura) {
                redibujar.run();
            }
        });
        redibujar.run();
        Button agregar = new Button(Textos.texto("ui.agregarCampo"));
        agregar.setOnAction(ev -> e.camposAdicionales.add(new EnsayoEditable.CampoAdicional("", "")));
        VBox masDatos = new VBox(6, opc, new Label(Textos.texto("ui.camposAdicionales")), adicionales, agregar);
        TitledPane plegable = new TitledPane(Textos.texto("ui.masDatos"), masDatos);
        plegable.setExpanded(false);
        getChildren().add(plegable);
    }

    private static GridPane grilla() {
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(6);
        g.setPadding(new Insets(2));
        ColumnConstraints c0 = new ColumnConstraints();
        c0.setMinWidth(120);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        c1.setFillWidth(true);
        g.getColumnConstraints().addAll(c0, c1);
        return g;
    }

    private static Label etiqueta(String clave, boolean obligatorio) {
        Label l = new Label(Textos.texto(clave) + (obligatorio ? " *" : ""));
        l.getStyleClass().add("etiqueta-campo");
        return l;
    }

    static StringConverter<LocalDate> convertidorFecha() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate d) {
                return d == null ? "" : d.format(f);
            }

            @Override
            public LocalDate fromString(String s) {
                try {
                    return s == null || s.isBlank() ? null : LocalDate.parse(s.strip(), f);
                } catch (java.time.format.DateTimeParseException ex) {
                    return null;
                }
            }
        };
    }

    /** Etiqueta que no se achica (para que no quede "Fecha del…" en pantallas chicas). */
    private static Label fija(Label l) {
        l.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        return l;
    }
}
