package ar.gob.inta.cl50.ui.modelo;

import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.datos.CriterioDiagnostico;
import ar.gob.inta.cl50.datos.DatosGenerales;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.ReferenciaResistencia;
import ar.gob.inta.cl50.datos.ResumenResultados;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * El ensayo que se está editando en la ventana. Contiene propiedades observables para que la
 * interfaz se actualice sola, y convierte de y a {@link Ensayo} (el registro inmutable que usan el
 * motor y el archivo .cl50).
 *
 * <p>Cualquier cambio dispara los oyentes registrados con {@link #alCambiar}: la ventana los usa
 * para recalcular (con un retardo) y para marcar el ensayo como modificado.
 */
public final class EnsayoEditable {

    /** Un campo adicional "nombre: valor" (§4.2). */
    public static final class CampoAdicional {
        private final StringProperty nombre = new SimpleStringProperty("");
        private final StringProperty valor = new SimpleStringProperty("");

        public CampoAdicional(String nombre, String valor) {
            this.nombre.set(nombre);
            this.valor.set(valor);
        }

        public StringProperty nombreProperty() {
            return nombre;
        }

        public StringProperty valorProperty() {
            return valor;
        }
    }

    public final StringProperty titulo = new SimpleStringProperty("");
    public final StringProperty producto = new SimpleStringProperty("");
    public final StringProperty unidad = new SimpleStringProperty("ppm");
    public final ObjectProperty<DatosGenerales.TipoMagnitud> tipoMagnitud =
            new SimpleObjectProperty<>(DatosGenerales.TipoMagnitud.CONCENTRACION);
    public final ObjectProperty<LocalDate> fecha = new SimpleObjectProperty<>(LocalDate.now());
    public final StringProperty investigador = new SimpleStringProperty("");
    public final StringProperty poblacionOrigen = new SimpleStringProperty("");
    public final StringProperty observaciones = new SimpleStringProperty("");
    public final ObservableList<CampoAdicional> camposAdicionales =
            FXCollections.observableArrayList(c -> new Observable[]{c.nombre, c.valor});
    public final ObjectProperty<OpcionesAnalisis> opciones = new SimpleObjectProperty<>(OpcionesAnalisis.porDefecto());
    public final ObservableList<PoblacionEditable> poblaciones = FXCollections.observableArrayList(
            p -> new Observable[]{p.nombreProperty(), p.cambiosProperty()});
    public final ObjectProperty<ReferenciaResistencia> referencia = new SimpleObjectProperty<>();
    public final ObjectProperty<CriterioDiagnostico> criterio =
            new SimpleObjectProperty<>(CriterioDiagnostico.NO_SUPERPOSICION);

    private final List<Runnable> oyentes = new ArrayList<>();
    private boolean silencio;

    public EnsayoEditable() {
        poblaciones.add(new PoblacionEditable(Textos.texto("ui.poblacionN", 1)));
        InvalidationListener aviso = o -> avisar();
        for (Observable o : new Observable[]{titulo, producto, unidad, tipoMagnitud, fecha, investigador,
                poblacionOrigen, observaciones, camposAdicionales, opciones, poblaciones, referencia, criterio}) {
            o.addListener(aviso);
        }
    }

    /** Registra un oyente que se llama ante cualquier cambio. */
    public void alCambiar(Runnable r) {
        oyentes.add(r);
    }

    private void avisar() {
        if (!silencio) {
            oyentes.forEach(Runnable::run);
        }
    }

    // ------------------------------------------------------------------ conversión

    /** Convierte al registro inmutable (solo filas completas y válidas). */
    public Ensayo aEnsayo(ResumenResultados resumen) {
        Map<String, String> extra = new LinkedHashMap<>();
        for (CampoAdicional c : camposAdicionales) {
            if (!c.nombre.get().isBlank()) {
                extra.put(c.nombre.get().strip(), c.valor.get().strip());
            }
        }
        DatosGenerales dg = new DatosGenerales(limpio(titulo.get()), limpio(producto.get()), limpio(unidad.get()),
                tipoMagnitud.get(), fecha.get(), limpio(investigador.get()), limpio(poblacionOrigen.get()),
                limpio(observaciones.get()), extra);
        List<Poblacion> pobs = new ArrayList<>();
        for (PoblacionEditable p : poblaciones) {
            pobs.add(p.aPoblacion());
        }
        return new Ensayo(Ensayo.VERSION_FORMATO, dg, opciones.get(), pobs, referencia.get(), criterio.get(), resumen);
    }

    /** Reemplaza todo el contenido por el de un ensayo guardado. */
    public void cargar(Ensayo e) {
        silencio = true;
        try {
            DatosGenerales dg = e.datosGenerales();
            titulo.set(dg == null ? "" : texto(dg.titulo()));
            producto.set(dg == null ? "" : texto(dg.producto()));
            unidad.set(dg == null ? "" : texto(dg.unidad()));
            tipoMagnitud.set(dg == null || dg.tipoMagnitud() == null ? DatosGenerales.TipoMagnitud.CONCENTRACION
                    : dg.tipoMagnitud());
            fecha.set(dg == null ? null : dg.fecha());
            investigador.set(dg == null ? "" : texto(dg.investigador()));
            poblacionOrigen.set(dg == null ? "" : texto(dg.poblacionOrigen()));
            observaciones.set(dg == null ? "" : texto(dg.observaciones()));
            camposAdicionales.clear();
            if (dg != null) {
                dg.camposAdicionales().forEach((k, v) -> camposAdicionales.add(new CampoAdicional(k, v)));
            }
            opciones.set(e.opciones());
            poblaciones.clear();
            for (Poblacion p : e.poblaciones()) {
                poblaciones.add(PoblacionEditable.de(p));
            }
            if (poblaciones.isEmpty()) {
                poblaciones.add(new PoblacionEditable(Textos.texto("ui.poblacionN", 1)));
            }
            referencia.set(e.referencia());
            criterio.set(e.criterio());
        } finally {
            silencio = false;
        }
        avisar();
    }

    private static String limpio(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private static String texto(String s) {
        return s == null ? "" : s;
    }

    /** Nombre libre para una nueva población ("Población N"). */
    public String nombreNuevaPoblacion() {
        int i = poblaciones.size() + 1;
        while (true) {
            String n = Textos.texto("ui.poblacionN", i);
            if (poblaciones.stream().noneMatch(p -> n.equals(p.nombre()))) {
                return n;
            }
            i++;
        }
    }
}
