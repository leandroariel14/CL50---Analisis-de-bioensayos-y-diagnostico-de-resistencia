package ar.gob.inta.cl50.motor.ajuste;

import java.util.List;

/**
 * Datos de una población listos para ajustar (ESPECIFICACION §6.1).
 *
 * @param nombre  nombre de la población
 * @param dosis   filas de dosis (no control), ordenadas por dosis creciente
 * @param control fila del control con todas las réplicas sumadas, o {@code null} si no hay
 * @param log10   si x = log10(dosis)
 */
public record DatosPreparados(String nombre, List<FilaAnalisis> dosis, FilaAnalisis control,
                              boolean log10) {

    public DatosPreparados {
        dosis = List.copyOf(dosis);
    }

    /** @return número de concentraciones distintas. */
    public long concentracionesDistintas() {
        return dosis.stream().mapToDouble(FilaAnalisis::dosis).distinct().count();
    }

    /** @return menor concentración ensayada (sin contar el control). */
    public double dosisMinima() {
        return dosis.getFirst().dosis();
    }

    /** @return mayor concentración ensayada. */
    public double dosisMaxima() {
        return dosis.getLast().dosis();
    }
}
