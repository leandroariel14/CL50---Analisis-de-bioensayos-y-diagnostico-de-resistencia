package ar.gob.inta.cl50.ui.modelo;

import ar.gob.inta.cl50.datos.LectorNumeros;
import ar.gob.inta.cl50.datos.ValidadorFila;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.ObjectBinding;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Una fila de la tabla tal como la ve el usuario: guarda el TEXTO tipeado (no el número), para no
 * alterar lo que se cargó (principio 2 de la ESPECIFICACION) y para poder marcar errores por celda.
 */
public final class FilaEditable {

    private final StringProperty concentracion = new SimpleStringProperty("");
    private final StringProperty n = new SimpleStringProperty("");
    private final StringProperty muertos = new SimpleStringProperty("");
    private final StringProperty observacion = new SimpleStringProperty("");
    private final ObjectBinding<ValidadorFila.Resultado> validacion = Bindings.createObjectBinding(
            () -> ValidadorFila.validar(concentracion.get(), n.get(), muertos.get(), observacion.get()),
            concentracion, n, muertos, observacion);

    public FilaEditable() {
    }

    public FilaEditable(String concentracion, String n, String muertos, String observacion) {
        this.concentracion.set(nulo(concentracion));
        this.n.set(nulo(n));
        this.muertos.set(nulo(muertos));
        this.observacion.set(nulo(observacion));
    }

    private static String nulo(String s) {
        return s == null ? "" : s;
    }

    public StringProperty concentracionProperty() {
        return concentracion;
    }

    public StringProperty nProperty() {
        return n;
    }

    public StringProperty muertosProperty() {
        return muertos;
    }

    public StringProperty observacionProperty() {
        return observacion;
    }

    /** Resultado de validar la fila; se recalcula al cambiar cualquier celda. */
    public ObjectBinding<ValidadorFila.Resultado> validacionProperty() {
        return validacion;
    }

    public ValidadorFila.Resultado validacion() {
        return validacion.get();
    }

    /** {@code true} si la fila es de control (concentración 0). */
    public boolean esControl() {
        var c = LectorNumeros.decimal(concentracion.get());
        return c.isPresent() && c.getAsDouble() == 0.0;
    }

    /** Copia de los textos (para deshacer). */
    public String[] textos() {
        return new String[]{concentracion.get(), n.get(), muertos.get(), observacion.get()};
    }

    /** Propiedades observables, para la lista con "extractor". */
    public Observable[] observables() {
        return new Observable[]{concentracion, n, muertos, observacion};
    }

    /** Propiedad de la columna {@code i} (0 = concentración … 3 = observación). */
    public StringProperty columna(int i) {
        return switch (i) {
            case 0 -> concentracion;
            case 1 -> n;
            case 2 -> muertos;
            case 3 -> observacion;
            default -> throw new IndexOutOfBoundsException(i);
        };
    }
}
