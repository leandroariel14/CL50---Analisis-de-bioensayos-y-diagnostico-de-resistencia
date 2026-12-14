package ar.gob.inta.cl50.datos;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Datos descriptivos del ensayo (ESPECIFICACION §4.2). Salvo título, producto, unidad, tipo de
 * magnitud y fecha, todo es opcional.
 *
 * @param titulo             ej. "LIT 023 – Ivermectina"
 * @param producto           principio activo
 * @param unidad             ppm, %, mg/L…
 * @param tipoMagnitud       concentración (CL) o dosis (DL)
 * @param fecha              fecha del ensayo
 * @param investigador       responsable (aparece en el informe si se completa)
 * @param poblacionOrigen    población / cepa / establecimiento
 * @param observaciones      texto libre
 * @param camposAdicionales  campos "nombre: valor" (especie, estadio, temperatura… §4.2), en orden
 */
public record DatosGenerales(String titulo, String producto, String unidad, TipoMagnitud tipoMagnitud,
                             LocalDate fecha, String investigador, String poblacionOrigen,
                             String observaciones, Map<String, String> camposAdicionales) {

    /** Si el ensayo mide concentración o dosis: cambia "CL" por "DL" en pantalla e informe. */
    public enum TipoMagnitud {
        CONCENTRACION("CL"), DOSIS("DL");

        private final String sigla;

        TipoMagnitud(String sigla) {
            this.sigla = sigla;
        }

        /** "CL" o "DL". */
        public String sigla() {
            return sigla;
        }
    }

    public DatosGenerales {
        camposAdicionales = camposAdicionales == null ? Map.of()
                : java.util.Collections.unmodifiableMap(new LinkedHashMap<>(camposAdicionales));
    }
}
