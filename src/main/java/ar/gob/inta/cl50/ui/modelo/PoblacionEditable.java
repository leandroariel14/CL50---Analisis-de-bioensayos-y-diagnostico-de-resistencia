package ar.gob.inta.cl50.ui.modelo;

import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.ValidadorFila;
import ar.gob.inta.cl50.informe.Formato;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ListChangeListener;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Una población en edición: nombre y filas. Mantiene siempre una fila vacía al final (para
 * seguir cargando) y una pila para deshacer/rehacer (ESPECIFICACION §4.3).
 */
public final class PoblacionEditable {

    /** Filas mínimas visibles al crear una población (control + 7 concentraciones). */
    public static final int FILAS_INICIALES = 8;
    private static final int MAX_DESHACER = 200;

    private final StringProperty nombre = new SimpleStringProperty();
    /**
     * Filas. SIN "extractor" a propósito: con extractor, cada cambio de una celda genera un
     * evento de "actualización" de la lista que hace que la TableView corra la selección (el
     * cursor saltaba de celda al tipear). Los cambios de celda se avisan por {@link #cambios}.
     */
    private final ObservableList<FilaEditable> filas = FXCollections.observableArrayList();
    /** Aumenta con cada cambio de cualquier celda o de la lista de filas. */
    private final IntegerProperty cambios = new SimpleIntegerProperty();
    private final InvalidationListener alCambiarCelda = o -> cambios.set(cambios.get() + 1);
    private final Deque<List<String[]>> deshacer = new ArrayDeque<>();
    private final Deque<List<String[]>> rehacer = new ArrayDeque<>();

    public PoblacionEditable(String nombre) {
        this.nombre.set(nombre);
        filas.addListener((ListChangeListener<FilaEditable>) c -> {
            while (c.next()) {
                for (FilaEditable f : c.getRemoved()) {
                    for (Observable o : f.observables()) {
                        o.removeListener(alCambiarCelda);
                    }
                }
                for (FilaEditable f : c.getAddedSubList()) {
                    for (Observable o : f.observables()) {
                        o.addListener(alCambiarCelda);
                    }
                }
            }
            cambios.set(cambios.get() + 1);
        });
        for (int i = 0; i < FILAS_INICIALES; i++) {
            filas.add(new FilaEditable());
        }
    }

    /** Población con los datos de un {@link Poblacion} guardado. */
    public static PoblacionEditable de(Poblacion p) {
        PoblacionEditable pe = new PoblacionEditable(p.nombre());
        pe.filas.clear();
        if (p.borrador() != null) {
            // Se guardó a medio cargar: se recupera la tabla tal como se había tipeado.
            for (Poblacion.FilaTexto f : p.borrador()) {
                pe.filas.add(new FilaEditable(f.concentracion(), f.n(), f.muertos(), f.observacion()));
            }
            pe.asegurarFilaVacia();
            return pe;
        }
        for (Grupo g : p.grupos()) {
            String c = g.textoDosis() != null ? g.textoDosis() : Formato.exacto(g.dosis());
            pe.filas.add(new FilaEditable(c, Integer.toString(g.n()), Integer.toString(g.r()), g.observacion()));
        }
        pe.asegurarFilaVacia();
        return pe;
    }

    public StringProperty nombreProperty() {
        return nombre;
    }

    public String nombre() {
        return nombre.get();
    }

    public ObservableList<FilaEditable> filas() {
        return filas;
    }

    /** Contador que cambia con cualquier modificación de los datos (para observar la población). */
    public ReadOnlyIntegerProperty cambiosProperty() {
        return cambios;
    }

    /** Agrega filas vacías al final hasta que la última esté vacía. */
    public void asegurarFilaVacia() {
        if (filas.isEmpty() || !filas.getLast().validacion().vacia()) {
            filas.add(new FilaEditable());
        }
    }

    /**
     * Convierte a {@link Poblacion}: los grupos son las filas completas y válidas (las demás se
     * informan aparte). Si hay filas que no entran (incompletas, con error, solo observación),
     * se adjunta la tabla completa como borrador para no perderlas al guardar.
     */
    public Poblacion aPoblacion() {
        List<Grupo> grupos = new ArrayList<>();
        boolean hayPendientes = false;
        for (FilaEditable f : filas) {
            ValidadorFila.Resultado v = f.validacion();
            v.grupo().ifPresent(grupos::add);
            boolean soloObservacion = v.vacia() && !f.observacionProperty().get().isBlank();
            hayPendientes |= v.grupo().isEmpty() && (!v.vacia() || soloObservacion);
        }
        List<Poblacion.FilaTexto> borrador = null;
        if (hayPendientes) {
            borrador = new ArrayList<>();
            for (FilaEditable f : filas) {
                String[] t = f.textos();
                borrador.add(new Poblacion.FilaTexto(t[0], t[1], t[2], t[3]));
            }
            // Sin las filas vacías del final.
            while (!borrador.isEmpty() && borrador.getLast().equals(new Poblacion.FilaTexto("", "", "", ""))) {
                borrador.removeLast();
            }
        }
        return new Poblacion(nombre.get() == null ? "" : nombre.get().strip(), grupos, borrador);
    }

    /** Problemas de carga: celdas con error y filas incompletas, con su número de fila (desde 1). */
    public List<ProblemaCarga> problemas() {
        List<ProblemaCarga> lista = new ArrayList<>();
        for (int i = 0; i < filas.size(); i++) {
            ValidadorFila.Resultado v = filas.get(i).validacion();
            if (v.tieneError()) {
                lista.add(new ProblemaCarga(i + 1, v.claveError()));
            } else if (v.incompleta()) {
                lista.add(new ProblemaCarga(i + 1, "celda.incompleta"));
            } else if (v.vacia() && !filas.get(i).observacionProperty().get().isBlank()) {
                // Igual criterio que el borrador: una observación sin datos no se analiza (la
                // ventana y la línea de comandos tienen que coincidir).
                lista.add(new ProblemaCarga(i + 1, "celda.soloObservacion"));
            }
        }
        return lista;
    }

    /** Un problema de carga en una fila. */
    public record ProblemaCarga(int fila, String clave) {
    }

    /** Duplicado con las mismas concentraciones y n/muertos vacíos (§4.3 "Duplicar ensayo"). */
    public PoblacionEditable soloConcentraciones() {
        PoblacionEditable copia = new PoblacionEditable(nombre.get());
        copia.filas.clear();
        for (FilaEditable f : filas) {
            if (!f.concentracionProperty().get().isBlank()) {
                copia.filas.add(new FilaEditable(f.concentracionProperty().get(), "", "", ""));
            }
        }
        copia.asegurarFilaVacia();
        return copia;
    }

    // ------------------------------------------------------------------ deshacer / rehacer

    private List<String[]> foto() {
        List<String[]> foto = new ArrayList<>();
        for (FilaEditable f : filas) {
            foto.add(f.textos());
        }
        return foto;
    }

    private void restaurar(List<String[]> foto) {
        filas.clear();
        for (String[] t : foto) {
            filas.add(new FilaEditable(t[0], t[1], t[2], t[3]));
        }
        asegurarFilaVacia();
    }

    /** Guarda el estado actual antes de un cambio, para poder deshacerlo. */
    public void recordar() {
        deshacer.push(foto());
        if (deshacer.size() > MAX_DESHACER) {
            deshacer.removeLast();
        }
        rehacer.clear();
    }

    public boolean deshacer() {
        if (deshacer.isEmpty()) {
            return false;
        }
        rehacer.push(foto());
        restaurar(deshacer.pop());
        return true;
    }

    public boolean rehacer() {
        if (rehacer.isEmpty()) {
            return false;
        }
        deshacer.push(foto());
        restaurar(rehacer.pop());
        return true;
    }
}
