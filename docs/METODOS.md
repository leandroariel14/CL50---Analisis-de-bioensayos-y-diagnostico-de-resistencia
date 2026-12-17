# Métodos de cálculo de CL50

Este documento describe **todas las cuentas** que hace CL50, con sus referencias y, para cada
una, **la parte del programa que la calcula**. El objetivo es que el programa **no sea una caja
cerrada**: cualquier persona puede seguir las cuentas, repetirlas con una calculadora o una
planilla, y revisar el código, que es abierto.

## En palabras simples

1. **Los datos.** Por cada concentración se cargan los individuos expuestos y los muertos. El
   control (concentración 0) dice cuánta mortalidad hay sin producto.
2. **La curva.** El programa busca la curva concentración–mortalidad que mejor explica los datos.
   Es el **análisis probit** clásico (Finney 1971): la mortalidad sigue una curva en forma de S
   cuando la concentración se mira en escala logarítmica. "Mejor" quiere decir la curva con la
   que los datos observados son más probables (**máxima verosimilitud**). La curva queda definida
   por dos números: el **intercepto** (a) y la **pendiente** (b). Si el control tiene muertos, se
   estima además la **mortalidad natural** (C).
3. **La CL50.** Es la concentración donde la curva cruza el 50 % de mortalidad. Con probit, eso
   es simplemente **CL50 = 10^(−a / b)**.
4. **El intervalo de confianza.** Dice entre qué valores está la CL50 con un 95 % de
   confianza. Se calcula con el método de **Fieller**, el estándar para este tipo de ensayo.
5. **¿Los datos se ajustan bien a la curva?** Se compara lo observado con lo que predice la
   curva (prueba **χ²**). Si los datos están más dispersos de lo esperable (heterogeneidad,
   H > 1), los intervalos se agrandan en proporción, para no dar una precisión falsa.
6. **La resistencia.** **RR50 = CL50 de la población / CL50 de la referencia susceptible**,
   siempre con las CL50 estimadas, nunca con los límites del intervalo. Por ejemplo,
   15,018 / 6,700 = 2,24. La clasificación sigue a Castro-Janer et al. (2011) y Sarli et al. (2021):
   resistente si la RR50 es 2 o más (detalle en la sección 8).

### Cómo comprobarlo uno mismo

El informe PDF trae, en "Parámetros y bondad de ajuste", el intercepto, la pendiente, sus
errores y la tabla de residuos. Con esos números se puede rehacer la cuenta principal. Ejemplo
con un ensayo real de ivermectina:

| Dato del informe | Valor |
|---|---|
| Intercepto (a) | −6,3090 |
| Pendiente (b) | 4,4126 |
| Cuenta | −a / b = 6,3090 / 4,4126 = 1,42977 |
| CL50 | 10^1,42977 = **26,90 ppm** (el informe dice 26,902) |

En Excel: `=10^(6,309/4,4126)`. La tabla de residuos permite también comprobar el χ²: es la suma
de los residuos estandarizados al cuadrado.

### Por qué confiar en los números

Los resultados se compararon con **ocho informes reales** del software que el laboratorio usaba
hasta ahora (sección 9): coinciden en todas las cifras impresas, con una diferencia máxima de
±1 en el último decimal. Esa comparación se repite automáticamente cada vez que se modifica el
programa; si un número cambiara, el programa no se arma.

El resto del documento es el detalle técnico: fórmulas exactas, decisiones y referencias.

Las particularidades que reproducen al software de referencia se justifican en el documento de decisiones del proyecto (`docs/DECISIONES.md`).
La validación contra informes reales del software de referencia está en
`src/test/resources/casos/` (ver [§9](#9-validación)).

Notación: d = concentración o dosis; x = log10(d) (o x = d sin logaritmo); n = individuos
expuestos; r = muertos; F = función de distribución del modelo; f = F′.

---

## 1. Preparación de los datos

1. Se valida cada fila: números finitos, d ≥ 0, n > 0, 0 ≤ r ≤ n.
2. Las filas con d = 0 son el **control**; se suman todas (n y r).
3. Si se eligió "réplicas sumadas", se suman n y r de las filas con igual concentración. Por
   defecto se analizan por separado, como el software de referencia.
4. x = log10(d) y las filas se ordenan por d.
5. Hacen falta al menos 2 concentraciones distintas; el control no puede tener 100 % de
   mortalidad.

**Código:** `motor.ajuste.PreparadorDatos.preparar`.

## 2. Modelo

```
P(x) = C + (1 − C) · F(a + b·x)
```

- **Probit:** F = Φ, la normal estándar. Los probits **no** llevan el +5 clásico (como el software de referencia).
- **Logit:** F(u) = 1 / (1 + e^(−u)).
- a = intercepto, b = pendiente, C = respuesta natural (mortalidad del control).

**Código:** `motor.modelo.Enlace` (`Probit`, `Logit`).
**Referencias:** Finney (1971); Robertson y Preisler (1992).

## 3. Respuesta natural

| Opción | Tratamiento | Parámetros |
|---|---|---|
| Estimar, control con muertos | C se estima; la fila de control entra en la verosimilitud y en el χ² | a, b, C |
| Estimar, control sin muertos | C = 0 (como el software de referencia, D-006) | a, b |
| Estimar, sin control, ≥ 4 dosis | C se estima con las dosis | a, b, C |
| Estimar, sin control, < 4 dosis | C = 0 | a, b |
| Fija en el control | C = r/n del control (Abbott 1925); el control no entra en el χ² | a, b |
| Ninguna | C = 0; el control se ignora | a, b |

Si la C estimada resulta menor que 10⁻⁶, se reajusta con C = 0.

**Código:** `motor.ajuste.AjustadorIndividual.ajustar`.

## 4. Estimación por máxima verosimilitud

Log-verosimilitud binomial (sin la constante combinatoria):

```
ℓ(θ) = Σ [ r·ln P + (n − r)·ln(1 − P) ]
```

donde 1 − P se calcula como (1 − C)·(1 − F(u)), sin restar, para no perder precisión en filas
con 100 % de mortalidad.

- **Algoritmo:** Newton-Raphson con la información observada; si no es definida positiva, Fisher
  scoring con la esperada. El paso se reduce a la mitad hasta que ℓ no empeore. C se mantiene en
  [0, 1).
- **Valores iniciales:** regresión lineal ponderada (pesos n) de F⁻¹ de la mortalidad corregida
  por C contra x (0 % y 100 % se reemplazan por 0,25/n y 1 − 0,25/n).
- **Convergencia:** cambio relativo de los parámetros < 10⁻¹⁰ y |gradiente| < 10⁻⁸; máximo
  200 iteraciones.
- **Matriz de varianzas-covarianzas:** V = inversa de la **información observada**
  (−∂²ℓ/∂θ∂θᵀ), no de la esperada (D-001).
- **Errores estándar y t:** EE = √diag(V); t = parámetro / EE. **Sin** multiplicar por H (D-003).

Derivadas usadas (u = a + b·x):

```
∂P/∂a = (1−C)·f(u)        ∂P/∂b = (1−C)·f(u)·x        ∂P/∂C = 1 − F(u)
∂²P/∂a² = (1−C)·f′(u)     ∂²P/∂a∂b = (1−C)·f′(u)·x    ∂²P/∂b² = (1−C)·f′(u)·x²
∂²P/∂a∂C = −f(u)          ∂²P/∂b∂C = −f(u)·x          ∂²P/∂C² = 0
Control: P = C, ∂P/∂C = 1
```

**Errores** (no se calcula): ninguna mortalidad; todo 100 %; separación completa o cuasi completa
(todas las concentraciones menores con 0 % y todas las mayores con 100 %); pendiente ≤ 0; no
converge; matriz no definida positiva.

**Código:** `motor.ajuste.ModeloVerosimilitud` (ℓ y derivadas), `motor.ajuste.Maximizador`
(algoritmo), `motor.ajuste.AjustadorIndividual` (valores iniciales, V, errores).

## 5. Bondad de ajuste y heterogeneidad

Para cada fila incluida en el ajuste (las dosis y, solo si C se estimó, el control):

```
esperado = n·P      residuo = r − n·P      residuo estandarizado = (r − n·P) / √(n·P·(1 − P))
χ² = Σ residuo estandarizado²
gl = filas incluidas − parámetros
H  = χ² / gl
p  = P(χ²_gl > χ²)
```

**Corrección por heterogeneidad** (por defecto, siempre que H > 1, D-002): en los límites
fiduciales, V se multiplica por H y se usa la t de Student con gl grados de libertad en lugar de
la normal. Si gl ≤ 0 no se corrige.

**Código:** `motor.bondad.BondadAjuste.calcular`, `motor.AnalizadorPoblacion.debeCorregir`.

## 6. Concentración letal y límites fiduciales (Fieller)

Para un porcentaje p, z_p = F⁻¹(p). Para **probit 9** (99,9968 %) se usa z = 4,000157 (D-004).

```
m = (z_p − a) / b                         CL = 10^m (con log10)
t = cuantil (1 + nivel)/2 de t_gl (con corrección) o de la normal (sin ella)
g = t²·v_bb / b²
si g ≥ 1 → no hay límites
centro = m + g·v_ab / v_bb
radio  = (t / |b|) · √( v_aa + 2m·v_ab + m²·v_bb − g·(v_aa − v_ab²/v_bb) )
límites = (centro ± radio) / (1 − g)       → 10^límite (con log10)
```

(v_aa, v_ab, v_bb = elementos de V, multiplicados por H si se corrige.)

Si 0,5 ≤ g < 1 los límites se calculan pero se marcan **no confiables**; el software de referencia no los imprime
(D-005).

**Código:** `motor.dosisletal.CalculadorDosisLetal.calcular`.
**Referencia:** Finney (1971), cap. 4.

## 7. Comparación entre poblaciones

### 7.1 Pruebas de cociente de verosimilitudes (igualdad y paralelismo)

- ℓ_ind = suma de las ℓ (filas de dosis) de los ajustes individuales.
- **Paralelismo:** se ajusta con una pendiente común y un intercepto por población.
  LR = 2(ℓ_ind − ℓ_paralelo), gl = k − 1.
- **Igualdad:** un solo intercepto y una sola pendiente. LR = 2(ℓ_ind − ℓ_igual), gl = 2(k − 1).
- En ambos ajustes restringidos, la C de cada población queda **fija** en su valor individual
  (D-008). Sin H.
- Se rechaza si p < 0,05.

**Código:** `motor.comparacion.ComparadorPoblaciones.comparar`.
**Referencia:** Savin, Robertson y Russell (1977); Robertson y Preisler (1992).

### 7.2 Razones de dosis letales

Respecto de la primera población (base), como el software de referencia:

```
razón = CL_base / CL_i          log10(razón) = m_base − m_i
Var(m_j) = (v_aa + 2·m_j·v_ab + m_j²·v_bb) / b_j²       (método delta, V sin H)
IC 95 % = 10^( log10(razón) ± 2,0 · √(Var(m_base) + Var(m_i)) )
```

El valor crítico es 2,0 (D-007). Solo con log10.

**Código:** `ComparadorPoblaciones.razon`, `CalculadorDosisLetal.varianzaDelta`.

## 8. Diagnóstico de resistencia

**RR = CL población / CL referencia**, siempre con las CL estimadas, **nunca con los límites**.

```
log10 RR = m_pob − m_ref
IC 95 % = 10^( log10 RR ± 2,0 · √(Var(m_pob) + Var(m_ref)) )
```

- **Como el software de referencia:** Var sin H (es la inversa exacta de la razón de §7.2).
- **Corregido:** cada Var multiplicada por su H si H > 1.
- **Referencia con valores publicados:** Var(m_ref) = (semiancho mayor del IC 95 % en log10 / 1,96)².
  La RR es aproximada (D-009).
- **Referencia con solo la CL50** (sin intervalo, como suele publicarse): la RR50 se calcula
  igual, pero no tiene intervalo de confianza ni se puede saber si la CL50 es estadísticamente
  distinta. Se clasifica solo por la RR50, como hace el laboratorio: **RR50 ≥ 2 → resistente**;
  RR50 < 2 → "susceptible o resistencia incipiente", sin elegir entre las dos (D-027).

**¿La CL50 es distinta de la referencia?** Tres criterios, el principal elegible (por defecto el
primero, D-012):

1. Los IC 95 % de las CL50 (con H y t) **no se superponen** (Sarli et al. 2021).
2. El IC 95 % corregido de la RR50 no incluye 1.
3. El IC 95 % sin H de la RR50 no incluye 1.

**Clasificación** (Castro-Janer et al. 2011), con la RR50 sin redondear:

| CL50 distinta | RR50 | Clasificación |
|---|---|---|
| No | — | Susceptible |
| Sí | < 1 | Más susceptible que la referencia (D-010) |
| Sí | 1 a < 2 | Resistencia incipiente |
| Sí | ≥ 2 | Resistente |

**Código:** `motor.resistencia.DiagnosticoResistencia`.

## 9. Validación

Los casos de `src/test/resources/casos/` contienen datos reales y los valores que imprimió
el software de referencia. Se comparan con una tolerancia de ±1 en el último dígito impreso. Todos coinciden:

| Caso | Qué valida |
|---|---|
| §12.1 Ivermectina, ejemplo del laboratorio | C estimada, V completa, P9, límites al 99 % |
| §12.2 chor.dat (manual del software de referencia) | 3 poblaciones, control sin muertos, pruebas LR, razones |
| §12.3 Fipronil LIT 075 | C fija en el control, corrección con χ² no significativo |
| §12.4 Ivermectina LIT 021 | heterogeneidad alta, límites al 99 % no confiables |
| §12.5 LIT 021, corrida anterior | otra versión de los datos (dosis perdida por el software de referencia) |
| §12.6 Ivermectina LIT 023 | CL50 y P9 |
| §12.7 Fipronil LIT 015 | heterogeneidad alta |
| §12.8 Fipronil LIT 018 | advertencia de pendiente no significativa |

Para correr la validación: `mvnw.cmd verify` (Windows) o `./mvnw verify`.

## 10. Referencias

- Abbott, W.S. 1925. A method of computing the effectiveness of an insecticide. J. Econ. Entomol. 18: 265–267.
- Castro-Janer, E. et al. 2011. Determination of the susceptibility of *Rhipicephalus (Boophilus) microplus* to ivermectin and fipronil by larval immersion test (LIT) in Uruguay. Vet. Parasitol. 178: 148–155.
- Finney, D.J. 1971. Probit Analysis, 3.ª ed. Cambridge University Press.
- Manual de usuario del software de referencia usado hasta ahora por el laboratorio (2003).
- Robertson, J.L., Preisler, H.K. 1992. Pesticide Bioassays with Arthropods. CRC Press.
- Sarli, M. et al. 2021. Successive treatments with ivermectin (3.15%) to control the tick *Rhipicephalus (Boophilus) microplus* in cattle. Ticks Tick-borne Dis. doi:10.1016/j.ttbdis.2021.101848.
- Savin, N.E., Robertson, J.L., Russell, R.M. 1977. A critical evaluation of bioassay in insecticide research: likelihood ratio tests of dose-mortality regression. Bull. Entomol. Soc. Am. 23: 257–266.
