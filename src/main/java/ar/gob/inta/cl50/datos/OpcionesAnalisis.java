package ar.gob.inta.cl50.datos;

import java.util.List;

/**
 * Opciones de un análisis. Los valores por defecto ({@link #porDefecto()}) son los de
 * ESPECIFICACION §6.10 y reproducen al software de referencia.
 *
 * @param modelo             probit o logit
 * @param log10              {@code true} para usar log10 de la dosis como variable (lo habitual)
 * @param respuestaNatural   tratamiento de la mortalidad natural
 * @param heterogeneidad     cuándo corregir por heterogeneidad
 * @param replicas           tratamiento de filas con la misma concentración
 * @param niveles            CL a calcular (ej. 50, 99)
 * @param nivelesConfianza   niveles de confianza de los límites (ej. 0,90, 0,95, 0,99)
 */
public record OpcionesAnalisis(
        Modelo modelo,
        boolean log10,
        RespuestaNatural respuestaNatural,
        CriterioHeterogeneidad heterogeneidad,
        ModoReplicas replicas,
        List<NivelLetal> niveles,
        List<Double> nivelesConfianza) {

    /** Niveles de confianza que imprime el software de referencia. */
    public static final List<Double> NIVELES_CONFIANZA_POR_DEFECTO = List.of(0.90, 0.95, 0.99);

    public OpcionesAnalisis {
        niveles = List.copyOf(niveles);
        nivelesConfianza = List.copyOf(nivelesConfianza);
    }

    /** Opciones por defecto: probit, log10, estimar C, H &gt; 1, réplicas separadas, CL50 y CL99. */
    public static OpcionesAnalisis porDefecto() {
        return new OpcionesAnalisis(Modelo.PROBIT, true, RespuestaNatural.ESTIMAR,
                CriterioHeterogeneidad.SI_H_MAYOR_QUE_1, ModoReplicas.SEPARADAS,
                List.of(NivelLetal.CL50, NivelLetal.CL99), NIVELES_CONFIANZA_POR_DEFECTO);
    }

    /** Copia con otros niveles de CL. */
    public OpcionesAnalisis conNiveles(List<NivelLetal> nuevos) {
        return new OpcionesAnalisis(modelo, log10, respuestaNatural, heterogeneidad, replicas,
                nuevos, nivelesConfianza);
    }

    /** Copia con otro tratamiento de la respuesta natural. */
    public OpcionesAnalisis conRespuestaNatural(RespuestaNatural nueva) {
        return new OpcionesAnalisis(modelo, log10, nueva, heterogeneidad, replicas, niveles,
                nivelesConfianza);
    }

    /** Copia con otro modo de réplicas. */
    public OpcionesAnalisis conReplicas(ModoReplicas nuevo) {
        return new OpcionesAnalisis(modelo, log10, respuestaNatural, heterogeneidad, nuevo, niveles,
                nivelesConfianza);
    }

    /** Copia con otro modelo. */
    public OpcionesAnalisis conModelo(Modelo nuevo) {
        return new OpcionesAnalisis(nuevo, log10, respuestaNatural, heterogeneidad, replicas, niveles,
                nivelesConfianza);
    }

    /** Copia con otro criterio de heterogeneidad. */
    public OpcionesAnalisis conHeterogeneidad(CriterioHeterogeneidad nuevo) {
        return new OpcionesAnalisis(modelo, log10, respuestaNatural, nuevo, replicas, niveles,
                nivelesConfianza);
    }

    /** Copia con o sin log10. */
    public OpcionesAnalisis conLog10(boolean nuevo) {
        return new OpcionesAnalisis(modelo, nuevo, respuestaNatural, heterogeneidad, replicas, niveles,
                nivelesConfianza);
    }
}
