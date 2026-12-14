package ar.gob.inta.cl50.motor.dosisletal;

import ar.gob.inta.cl50.datos.NivelLetal;

import java.util.List;
import java.util.Optional;

/**
 * Una CL/DL estimada con sus límites a cada nivel de confianza.
 *
 * @param nivel   porcentaje de mortalidad (ej. CL50)
 * @param m       CL en la escala del modelo: log10(CL) si se usa log10, o CL si no
 * @param valor   CL en la unidad del ensayo
 * @param limites límites por nivel de confianza
 */
public record DosisLetal(NivelLetal nivel, double m, double valor, List<Limites> limites) {

    public DosisLetal {
        limites = List.copyOf(limites);
    }

    /** Límites a un nivel de confianza dado, si se calcularon. */
    public Optional<Limites> limitesA(double nivelConfianza) {
        return limites.stream().filter(l -> Math.abs(l.nivel() - nivelConfianza) < 1e-9).findFirst();
    }
}
