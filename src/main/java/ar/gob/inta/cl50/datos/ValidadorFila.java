package ar.gob.inta.cl50.datos;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Valida una fila de la tabla de datos tal como la tipeó el usuario y, si está completa y es
 * válida, la convierte en {@link Grupo} (ESPECIFICACION §4.3 y §8.1).
 *
 * <p>Se usa para marcar en rojo cada celda con error. Una fila totalmente vacía se ignora; una
 * fila a medio completar no es error mientras se escribe (se informa como "incompleta").
 */
public final class ValidadorFila {

    /** Columna con problema. */
    public enum Columna { CONCENTRACION, N, MUERTOS }

    /**
     * Resultado de validar una fila.
     *
     * @param grupo      el grupo, si la fila es completa y válida
     * @param vacia      la fila no tiene nada cargado
     * @param incompleta falta alguna de las tres celdas
     * @param columna    columna con error, si hay
     * @param claveError clave del texto del error en textos.properties
     */
    public record Resultado(Optional<Grupo> grupo, boolean vacia, boolean incompleta, Columna columna,
                            String claveError) {
        public boolean tieneError() {
            return claveError != null;
        }
    }

    private ValidadorFila() {
    }

    /** Valida los textos de una fila (concentración 0 = control). */
    public static Resultado validar(String concentracion, String n, String muertos, String observacion) {
        boolean vc = LectorNumeros.vacio(concentracion);
        boolean vn = LectorNumeros.vacio(n);
        boolean vm = LectorNumeros.vacio(muertos);
        if (vc && vn && vm) {
            return new Resultado(Optional.empty(), true, false, null, null);
        }
        if (LectorNumeros.ambiguoMiles(concentracion)) {
            return error(Columna.CONCENTRACION, "celda.ambiguoMiles");
        }
        if (LectorNumeros.ambiguoMiles(n)) {
            return error(Columna.N, "celda.ambiguoMiles");
        }
        if (LectorNumeros.ambiguoMiles(muertos)) {
            return error(Columna.MUERTOS, "celda.ambiguoMiles");
        }
        OptionalDouble c = LectorNumeros.decimal(concentracion);
        if (!vc && c.isEmpty()) {
            return error(Columna.CONCENTRACION, "celda.noNumerico");
        }
        if (c.isPresent() && c.getAsDouble() < 0) {
            return error(Columna.CONCENTRACION, "celda.negativo");
        }
        OptionalInt nn = LectorNumeros.entero(n);
        if (!vn && nn.isEmpty()) {
            return error(Columna.N, LectorNumeros.decimal(n).isPresent() ? "celda.decimales" : "celda.noNumerico");
        }
        if (nn.isPresent() && nn.getAsInt() <= 0) {
            return error(Columna.N, "celda.nCero");
        }
        OptionalInt mm = LectorNumeros.entero(muertos);
        if (!vm && mm.isEmpty()) {
            return error(Columna.MUERTOS, LectorNumeros.decimal(muertos).isPresent() ? "celda.decimales"
                    : "celda.noNumerico");
        }
        if (mm.isPresent() && mm.getAsInt() < 0) {
            return error(Columna.MUERTOS, "celda.negativo");
        }
        if (nn.isPresent() && mm.isPresent() && mm.getAsInt() > nn.getAsInt()) {
            return error(Columna.MUERTOS, "celda.muertosMayorQueN");
        }
        if (vc || vn || vm) {
            return new Resultado(Optional.empty(), false, true, null, null);
        }
        String obs = observacion == null || observacion.isBlank() ? null : observacion.strip();
        return new Resultado(Optional.of(new Grupo(c.getAsDouble(), nn.getAsInt(), mm.getAsInt(),
                concentracion.strip(), obs)), false, false, null, null);
    }

    private static Resultado error(Columna col, String clave) {
        return new Resultado(Optional.empty(), false, false, col, clave);
    }
}
