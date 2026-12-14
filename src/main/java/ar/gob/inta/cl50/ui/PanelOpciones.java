package ar.gob.inta.cl50.ui;

import ar.gob.inta.cl50.datos.CriterioDiagnostico;
import ar.gob.inta.cl50.datos.CriterioHeterogeneidad;
import ar.gob.inta.cl50.datos.LectorNumeros;
import ar.gob.inta.cl50.datos.Modelo;
import ar.gob.inta.cl50.datos.ModoReplicas;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.RespuestaNatural;
import ar.gob.inta.cl50.informe.grafico.GraficoDosisRespuesta;
import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.ui.modelo.EnsayoEditable;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Opciones avanzadas, plegadas por defecto (ESPECIFICACION §4.4 y §6.10). Los valores por defecto
 * son los del software de referencia; cambiar algo aquí cambia los números, por eso hay un botón para volver a
 * los valores por defecto.
 */
final class PanelOpciones extends TitledPane {

    private final EnsayoEditable e;
    private boolean actualizando;

    /** Opciones del gráfico (no se guardan en el ensayo). */
    final ObjectProperty<GraficoDosisRespuesta.Opciones> opcionesGrafico =
            new SimpleObjectProperty<>(GraficoDosisRespuesta.Opciones.porDefecto());

    PanelOpciones(EnsayoEditable e) {
        this.e = e;
        setText(Textos.texto("ui.opcionesAvanzadas"));
        setExpanded(false);
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(6);
        int f = 0;

        ComboBox<Modelo> modelo = combo(Modelo.values(), m -> Textos.de("modelo", m));
        CheckBox log10 = new CheckBox(Textos.texto("ui.usarLog10"));
        ComboBox<RespuestaNatural> rn = combo(RespuestaNatural.values(), v -> Textos.de("respuestaNatural", v));
        ComboBox<CriterioHeterogeneidad> het = combo(CriterioHeterogeneidad.values(),
                v -> Textos.de("heterogeneidad", v));
        ComboBox<ModoReplicas> rep = combo(ModoReplicas.values(), v -> Textos.de("replicas", v));
        ComboBox<CriterioDiagnostico> crit = combo(CriterioDiagnostico.values(), v -> Textos.de("criterio", v));
        crit.valueProperty().bindBidirectional(e.criterio);

        List<CheckBox> niveles = new ArrayList<>();
        FlowPane panelNiveles = new FlowPane(10, 4);
        for (NivelLetal n : List.of(NivelLetal.CL10, NivelLetal.CL50, NivelLetal.CL90, NivelLetal.CL99,
                NivelLetal.PROBIT_9)) {
            CheckBox c = new CheckBox();
            // "CL90" o "DL90" según el tipo de magnitud; probit 9 con su nombre completo.
            c.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(() -> Textos.nivel(
                    e.tipoMagnitud.get() == null ? "CL" : e.tipoMagnitud.get().sigla(), n.etiqueta()), e.tipoMagnitud));
            c.setUserData(n);
            niveles.add(c);
            panelNiveles.getChildren().add(c);
        }
        TextField otros = new TextField();
        otros.setPromptText(Textos.texto("ui.otrosNiveles"));
        otros.setPrefColumnCount(10);
        panelNiveles.getChildren().add(otros);

        g.addRow(f++, etiqueta("ui.modelo"), modelo);
        g.add(log10, 1, f++);
        g.addRow(f++, etiqueta("ui.respuestaNatural"), rn);
        g.addRow(f++, etiqueta("ui.heterogeneidad"), het);
        g.addRow(f++, etiqueta("ui.replicas"), rep);
        g.addRow(f++, etiqueta("ui.niveles"), panelNiveles);
        g.addRow(f++, etiqueta("ui.criterioDiagnostico"), crit);

        CheckBox probit = new CheckBox(Textos.texto("ui.graficoProbit"));
        probit.setSelected(true);
        CheckBox corregido = new CheckBox(Textos.texto("ui.graficoCorregido"));
        Runnable grafico = () -> opcionesGrafico.set(new GraficoDosisRespuesta.Opciones(probit.isSelected(),
                corregido.isSelected()));
        probit.setOnAction(ev -> grafico.run());
        corregido.setOnAction(ev -> grafico.run());
        g.addRow(f++, etiqueta("ui.grafico"), new FlowPane(10, 4, probit, corregido));

        Button defecto = new Button(Textos.texto("ui.valoresPorDefecto"));
        defecto.setOnAction(ev -> e.opciones.set(OpcionesAnalisis.porDefecto()
                .conNiveles(e.opciones.get().niveles())));
        g.add(defecto, 1, f);
        setContent(g);

        // Del modelo a los controles
        Runnable mostrar = () -> {
            actualizando = true;
            OpcionesAnalisis o = e.opciones.get();
            modelo.setValue(o.modelo());
            log10.setSelected(o.log10());
            rn.setValue(o.respuestaNatural());
            het.setValue(o.heterogeneidad());
            rep.setValue(o.replicas());
            StringBuilder txt = new StringBuilder();
            for (CheckBox c : niveles) {
                c.setSelected(o.niveles().contains((NivelLetal) c.getUserData()));
            }
            for (NivelLetal n : o.niveles()) {
                if (niveles.stream().noneMatch(c -> c.getUserData().equals(n))) {
                    txt.append(txt.isEmpty() ? "" : "; ").append(n.etiqueta());
                }
            }
            otros.setText(txt.toString());
            actualizando = false;
        };
        e.opciones.addListener(o -> mostrar.run());
        mostrar.run();

        // De los controles al modelo
        Runnable guardar = () -> {
            if (actualizando) {
                return;
            }
            List<NivelLetal> lista = new ArrayList<>();
            for (CheckBox c : niveles) {
                if (c.isSelected()) {
                    lista.add((NivelLetal) c.getUserData());
                }
            }
            for (String parte : otros.getText().split("[;\\s]+")) {
                var v = LectorNumeros.decimal(parte);
                if (v.isPresent() && v.getAsDouble() > 0 && v.getAsDouble() < 100) {
                    NivelLetal n = new NivelLetal(v.getAsDouble() / 100, false);
                    if (!lista.contains(n)) {
                        lista.add(n);
                    }
                }
            }
            if (lista.isEmpty()) {
                lista.add(NivelLetal.CL50);
            }
            if (!lista.contains(NivelLetal.CL50)) {
                lista.addFirst(NivelLetal.CL50); // la CL50 siempre se calcula (resumen, gráfico, RR)
            }
            lista.sort((a, b) -> Double.compare(a.proporcion(), b.proporcion()));
            OpcionesAnalisis nuevas = new OpcionesAnalisis(modelo.getValue(), log10.isSelected(), rn.getValue(),
                    het.getValue(), rep.getValue(), lista, e.opciones.get().nivelesConfianza());
            // Solo si cambió algo: entrar y salir de un campo no es una modificación del ensayo.
            if (!nuevas.equals(e.opciones.get())) {
                e.opciones.set(nuevas);
            }
        };
        modelo.setOnAction(ev -> guardar.run());
        log10.setOnAction(ev -> guardar.run());
        rn.setOnAction(ev -> guardar.run());
        het.setOnAction(ev -> guardar.run());
        rep.setOnAction(ev -> guardar.run());
        niveles.forEach(c -> c.setOnAction(ev -> guardar.run()));
        otros.setOnAction(ev -> guardar.run());
        otros.focusedProperty().addListener((o, a, ahora) -> {
            if (!ahora) {
                guardar.run();
            }
        });
    }

    private static <T> ComboBox<T> combo(T[] valores, Function<T, String> texto) {
        ComboBox<T> c = new ComboBox<>(FXCollections.observableArrayList(valores));
        c.setConverter(new StringConverter<>() {
            @Override
            public String toString(T t) {
                return t == null ? "" : texto.apply(t);
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        });
        c.setMaxWidth(Double.MAX_VALUE);
        return c;
    }

    /** Etiqueta de fila que no se corta (el combo de al lado es el que se achica). */
    private static Label etiqueta(String clave) {
        Label l = new Label(Textos.texto(clave));
        l.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        return l;
    }
}
