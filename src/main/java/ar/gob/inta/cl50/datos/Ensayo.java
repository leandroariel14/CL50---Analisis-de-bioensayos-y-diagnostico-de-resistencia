package ar.gob.inta.cl50.datos;

import java.util.List;

/**
 * Un ensayo completo tal como se guarda en el archivo {@code .cl50} (ESPECIFICACION §5).
 *
 * <p>Se guardan los datos y las opciones, NO los resultados: se recalculan al abrir, así un
 * arreglo futuro del motor se aplica a ensayos viejos. El {@link ResumenResultados} sirve solo
 * para avisar si, al reabrir con otra versión, los resultados cambiaron.
 *
 * @param versionFormato versión del formato del archivo (para migraciones futuras)
 * @param datosGenerales título, producto, unidad, fecha…
 * @param opciones       opciones del análisis
 * @param poblaciones    una o más poblaciones; la primera es la base de las razones
 * @param referencia     cepa de referencia para el diagnóstico de resistencia (puede ser {@code null})
 * @param criterio       criterio de diagnóstico ({@code null} = el de por defecto)
 * @param resumen        resumen de los últimos resultados guardados (puede ser {@code null})
 */
public record Ensayo(int versionFormato, DatosGenerales datosGenerales, OpcionesAnalisis opciones,
                     List<Poblacion> poblaciones, ReferenciaResistencia referencia,
                     CriterioDiagnostico criterio, ResumenResultados resumen) {

    /** Versión actual del formato .cl50. */
    public static final int VERSION_FORMATO = 1;

    /**
     * Los campos faltantes (archivo incompleto o editado a mano) toman su valor por defecto en
     * vez de provocar errores más adelante (revisión, hallazgo 12).
     */
    public Ensayo {
        poblaciones = poblaciones == null ? List.of() : List.copyOf(poblaciones);
        if (opciones == null) {
            opciones = OpcionesAnalisis.porDefecto();
        }
        if (criterio == null) {
            criterio = CriterioDiagnostico.NO_SUPERPOSICION;
        }
    }

    /** Copia con otro resumen. */
    public Ensayo conResumen(ResumenResultados nuevo) {
        return new Ensayo(versionFormato, datosGenerales, opciones, poblaciones, referencia, criterio, nuevo);
    }
}
