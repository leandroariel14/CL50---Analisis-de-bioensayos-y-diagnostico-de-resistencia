package ar.gob.inta.cl50.motor;

/**
 * Tipos de advertencia (ESPECIFICACION §8.2). Cada uno tiene una gravedad que la interfaz usa
 * para el color y el orden. Los parámetros de cada código se documentan aquí y en
 * {@code textos.properties}.
 */
public enum CodigoAdvertencia {
    /** La pendiente no es significativa (t &lt; 1,96, o g ≥ 1 al 95 %). Parámetros: t. */
    PENDIENTE_NO_SIGNIFICATIVA(Gravedad.GRAVE),
    /** Límites calculables pero poco confiables (0,5 ≤ g &lt; 1). Parámetros: nivel, g. */
    LIMITES_NO_CONFIABLES(Gravedad.AVISO),
    /** Límites no calculables (g ≥ 1). Parámetros: nivel, g. */
    LIMITES_NO_CALCULABLES(Gravedad.AVISO),
    /** χ² significativo: mal ajuste. Parámetros: χ², gl, p. */
    AJUSTE_DEFICIENTE(Gravedad.AVISO),
    /** Una fila se aparta del modelo (|residuo estandarizado| &gt; 2). Parámetros: dosis, residuo. */
    RESIDUO_ALTO(Gravedad.AVISO),
    /** Mortalidad del control por encima del primer umbral (10 %). Parámetros: porcentaje. */
    CONTROL_ALTO(Gravedad.AVISO),
    /** Mortalidad del control por encima del segundo umbral (20 %). Parámetros: porcentaje. */
    CONTROL_MUY_ALTO(Gravedad.GRAVE),
    /** La mortalidad baja marcadamente al subir la dosis. Parámetros: dosis menor, dosis mayor. */
    NO_MONOTONA(Gravedad.INFO),
    /** Una concentración parece fuera de escala (posible error de tipeo). Parámetros: dosis. */
    FUERA_DE_ESCALA(Gravedad.AVISO),
    /** La CL está fuera del rango ensayado. Parámetros: etiqueta del nivel. */
    EXTRAPOLACION(Gravedad.INFO),
    /** No hay fila de control. */
    SIN_CONTROL(Gravedad.INFO),
    /** gl ≤ 0: no se puede evaluar el ajuste. */
    SIN_GRADOS_DE_LIBERTAD(Gravedad.AVISO),
    /** Modo ESTIMAR con control sin muertos: C se fija en 0, como el software de referencia. */
    C_NO_ESTIMADA_CONTROL_CERO(Gravedad.INFO),
    /** C estimada convergió a 0: se fijó en 0. */
    C_EN_CERO(Gravedad.INFO),
    /** Modo ESTIMAR sin control y con menos de 4 dosis: C = 0. */
    C_NO_ESTIMABLE(Gravedad.AVISO),
    /** Modo FIJA_CONTROL sin control: C = 0. */
    C_FIJA_SIN_CONTROL(Gravedad.AVISO),
    /** Modo NINGUNA con control cargado: el control se ignora. */
    CONTROL_IGNORADO(Gravedad.AVISO),
    /** Sin log10, un límite resultó ≤ 0. Parámetros: etiqueta del nivel. */
    LIMITE_NEGATIVO(Gravedad.AVISO),
    /** Se aplicó la corrección por heterogeneidad. Parámetros: H. */
    HETEROGENEIDAD_APLICADA(Gravedad.INFO),
    /** El modelo logit no está validado contra el software de referencia. */
    LOGIT_NO_VALIDADO(Gravedad.INFO);

    /** Gravedad de una advertencia. */
    public enum Gravedad { INFO, AVISO, GRAVE }

    private final Gravedad gravedad;

    CodigoAdvertencia(Gravedad gravedad) {
        this.gravedad = gravedad;
    }

    public Gravedad gravedad() {
        return gravedad;
    }
}
