# Casos de validación contra el software de referencia

Cada archivo `*.json` de esta carpeta es un caso de ESPECIFICACION §12. La prueba
`CasosReferenciaTest` los lee todos y compara lo que calcula el motor con lo que imprimió
el software de referencia. **Una versión no se publica si algún caso falla.**

## Formato

```json
{
  "nombre": "Texto corto",
  "fuente": "De dónde salen los valores esperados (informe, fecha, captura)",
  "especificacion": "§12.x",
  "opciones": {
    "modelo": "PROBIT",              // PROBIT | LOGIT
    "log10": true,
    "respuestaNatural": "ESTIMAR",   // ESTIMAR | FIJA_CONTROL | NINGUNA
    "heterogeneidad": "SI_H_MAYOR_QUE_1",
    "replicas": "SEPARADAS",
    "niveles": ["50", "P9"]          // porcentajes de CL; "P9" = probit 9
  },
  "poblaciones": [
    {
      "nombre": "IVERMECT",
      "grupos": [[0, 63, 4], [4, 142, 22]],   // [dosis, n, muertos]; dosis 0 = control
      "esperado": { ... }                     // ver abajo; solo lo que el software de referencia imprimió
    }
  ],
  "comparacion": { ... }                       // opcional, si hay 2 o más poblaciones
}
```

### Valores esperados de una población

Todos los números van **como texto, tal como los imprimió el software de referencia** (`"13.881"`,
`"0.62958E+06"`). La tolerancia se deduce del texto: ±1 en el último dígito impreso
(ESPECIFICACION §12).

| Clave | Significado |
|---|---|
| `tratamientoC` | `ESTIMADA`, `FIJA_CONTROL` o `CERO` |
| `a`, `eeA`, `b`, `eeB`, `C`, `eeC` | parámetros y errores estándar (sin H) |
| `V` | objeto con `aa`, `ab`, `bb`, `aC`, `bC`, `CC` (matriz de covarianzas sin H) |
| `chi2`, `gl`, `H` | bondad de ajuste |
| `dosis` | objeto por nivel (`"50"`, `"P9"`…) con `valor`, `limites` por nivel de confianza (`"0.90": ["inf", "sup"]`) y `sinLimites` (niveles que el software de referencia dejó en blanco) |
| `advertencias` | códigos de advertencia que deben aparecer |

### Comparación entre poblaciones

| Clave | Significado |
|---|---|
| `igualdad`, `paralelismo` | `{ "chi2": "83.29", "gl": 4, "p": "0.000" }` |
| `razones` | por población y nivel: `["razón", "inferior", "superior"]` (IC 95 %) |
| `controlIntermedio` | valores intermedios de los ajustes restringidos (no impresos por el software de referencia) |
