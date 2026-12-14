package ar.gob.inta.cl50.datos;

import java.util.List;

/**
 * Una población (o "preparación", en la terminología del software de referencia) con su tabla de datos.
 *
 * <p>A diferencia del software de referencia, el nombre no tiene límite de 8 caracteres
 * (ESPECIFICACION §7).
 *
 * @param nombre   nombre de la población, cepa o establecimiento (ej. "LIT 023")
 * @param grupos   filas válidas de la tabla, incluidas las de control (dosis 0), en el orden en
 *                 que se cargaron. Es lo único que se analiza.
 * @param borrador la tabla completa tal como se tipeó, solo si tiene filas que no entran en el
 *                 análisis (incompletas, con error o solo con observación); si no, {@code null}.
 *                 Sirve para no perder trabajo a medio cargar al guardar (DECISIONES D-025).
 *                 El motor no lo usa.
 */
public record Poblacion(String nombre, List<Grupo> grupos, List<FilaTexto> borrador) {

    public Poblacion {
        nombre = nombre == null ? "" : nombre;
        grupos = List.copyOf(grupos);
        borrador = borrador == null || borrador.isEmpty() ? null : List.copyOf(borrador);
    }

    /** Población sin borrador (todas sus filas son válidas). */
    public Poblacion(String nombre, List<Grupo> grupos) {
        this(nombre, grupos, null);
    }

    /** Una fila de la tabla como texto, sin validar. */
    public record FilaTexto(String concentracion, String n, String muertos, String observacion) {
        public FilaTexto {
            concentracion = concentracion == null ? "" : concentracion;
            n = n == null ? "" : n;
            muertos = muertos == null ? "" : muertos;
            observacion = observacion == null ? "" : observacion;
        }
    }
}
