package ar.gob.inta.cl50.motor;

/**
 * Errores que impiden calcular (ESPECIFICACION §8.1). El texto que ve el usuario está en
 * {@code textos.properties} con la clave {@code error.<NOMBRE>}; los parámetros de cada código
 * se documentan allí.
 */
public enum CodigoError {
    /** Un valor de la tabla no es un número finito. Parámetro: nº de fila. */
    VALOR_NO_NUMERICO,
    /** Concentración negativa. Parámetro: nº de fila. */
    DOSIS_NEGATIVA,
    /** n ≤ 0. Parámetro: nº de fila. */
    N_INVALIDO,
    /** Muertos negativos o mayores que n. Parámetro: nº de fila. */
    R_INVALIDO,
    /** Menos de 2 concentraciones distintas con datos. */
    POCAS_DOSIS,
    /** El control tiene 100 % de mortalidad. */
    CONTROL_TOTAL,
    /** Ninguna concentración produjo mortalidad (todas 0 %). */
    SIN_RESPUESTA,
    /** Todas las concentraciones tienen 100 % de mortalidad. */
    RESPUESTA_TOTAL,
    /** No hay mortalidades intermedias: se pasa de 0 % a 100 % y la pendiente no es estimable. */
    SEPARACION,
    /** La pendiente estimada es cero o negativa (la mortalidad no aumenta con la dosis). */
    PENDIENTE_NO_POSITIVA,
    /** El algoritmo de máxima verosimilitud no convergió. */
    NO_CONVERGE,
    /** La matriz de información no es invertible / definida positiva. */
    MATRIZ_SINGULAR,
    /** Se pidió comparar menos de 2 poblaciones. */
    POCAS_POBLACIONES,
    /** Valores publicados de la referencia incoherentes (se exige 0 &lt; inferior ≤ CL ≤ superior). */
    REFERENCIA_INVALIDA,
    /** La referencia tiene otra unidad o producto que el ensayo (§9.2). */
    REFERENCIA_INCOMPATIBLE
}
