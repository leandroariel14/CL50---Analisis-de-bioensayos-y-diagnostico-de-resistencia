# CL50 — Especificación funcional y técnica

**CL50 — Análisis de bioensayos y diagnóstico de resistencia**

| | |
|---|---|
| Versión del documento | 0.2 (incorpora la revisión de Fable) |
| Fecha | 11/12/2026 |
| Estado | Revisado. Lista para la fase 2, con pendientes menores del laboratorio (§16) |
| Destinatario | Quien construya y mantenga la aplicación (personas o modelos de IA) |

> **Cómo leer este documento.** Es la fuente de verdad del proyecto. Todo lo que la app hace y
> por qué lo hace está aquí. Si el código y este documento no coinciden, uno de los dos está mal:
> se corrige y se deja constancia en `docs/DECISIONES.md`.
> Las secciones marcadas **[PENDIENTE]** esperan información del laboratorio (ver §16).

---

## 1. Contexto

El Laboratorio de Bioensayos y Garrapatas (INTA) hace bioensayos de inmersión de larvas (LIT) de
*Rhipicephalus (Boophilus) microplus* con ivermectina y fipronil, entre otros. Hoy analizan los
datos con **el software de referencia**: un programa de análisis probit/logit para
Windows, sin mantenimiento, que lee archivos de texto armados a mano.

Problemas comprobados en el uso real del software de referencia (diciembre 2026):

1. **Pierde la última dosis sin avisar** si el archivo de datos no termina con un salto de línea.
   Comprobado con LIT 021: el mismo archivo da resultados distintos con y sin líneas en blanco
   al final. Probablemente afectó también a LIT 015 (fipronil), 018, 012 y 021 (fipronil).
2. **Errores de tipeo en las concentraciones** que nadie detecta: 11,8 en lugar de 11; 34,3 en
   lugar de 34,4 (la concentración real es **34,4 ppm**; en Sarli et al. 2021 figura 32,4).
3. **La razón de resistencia (RR50) se calcula a mano en Word** y se usó el **límite inferior del
   IC 95 %** en lugar de la CL50. Eso cambia clasificaciones (LIT 023: con el límite da 1,90
   "resistencia incipiente"; con la CL50 da 2,24 "resistente").
4. Formato de archivo rígido (nombres de 8 caracteres, encabezados con `=` y `*`), interfaz
   antigua, informe en texto plano difícil de leer.

**Objetivo:** reemplazar el software de referencia por una aplicación de escritorio que dé **exactamente los mismos
resultados numéricos** (ya demostrado con un prototipo web, ver §12) pero que sea fácil para el
laboratorista, evite los errores anteriores y resuelva el diagnóstico de resistencia de punta a
punta.

Prototipo de referencia: `Probit Bioensayo(1).html` (página web, mismo motor de cálculo validado).
Es la referencia de los cálculos, **no** de la interfaz.

---

## 2. Usuarios y principios de diseño

**Usuarios:** laboratoristas e investigadores de biología/veterinaria. Saben qué es una CL50 y un
intervalo de confianza; no son programadores ni estadísticos. Usan Windows en su mayoría.

**Principios (en orden de prioridad):**

1. **Números correctos y verificables.** Mismos resultados que el software de referencia. Toda cuenta visible.
2. **Imposible perder datos en silencio.** Lo que se cargó es lo que se analizó, y el informe
   lo muestra completo.
3. **Fácil.** Cargar datos como en una planilla; resultados al instante; nada de archivos de texto
   ni formatos especiales.
4. **Explica en criollo.** Advertencias e interpretación en lenguaje claro, en español.
5. **Mantenible.** Código y documentación pensados para que otra persona lo modifique.

**Lo que NO se hace (decisiones del usuario):**

- No hay archivos `.dat` ni texto con formato especial que el usuario deba armar.
- **No se importan archivos del software de referencia.** Los ensayos se cargan de nuevo.
- No hay protocolos ni series de concentraciones precargadas: **cada laboratorista carga las
  concentraciones y las verifica** (pueden variar entre ensayos).
- No hay login ni usuarios.
- Solo español (no hace falta internacionalizar, pero los textos van en un archivo aparte, §11.4).

---

## 3. Alcance

### 3.1 Versión 1.0 (obligatorio)

- Carga de ensayos en una tabla tipo planilla, con control (dosis 0) y réplicas.
- Ajuste probit y logit por máxima verosimilitud, con o sin respuesta natural, con o sin log10 de
  la dosis; idéntico al software de referencia (§6, §7).
- Bondad de ajuste (χ²), heterogeneidad, residuos estandarizados.
- CL/DL para cualquier porcentaje (por defecto 50 y 99, más 90 y "probit 9" opcionales) con
  límites fiduciales al 90, 95 y 99 %.
- Gráfico de la curva dosis-respuesta con los datos observados.
- Varias poblaciones en un mismo análisis: pruebas de igualdad y paralelismo, razones de DL con
  IC 95 % (§6.8–6.9).
- **Diagnóstico de resistencia** contra una cepa de referencia (§9).
- Advertencias de datos sospechosos y de ajuste no válido (§8).
- Guardar/abrir ensayos en archivo propio (§5.3).
- Informe PDF y exportación a Excel (§10).
- Instaladores para Windows, macOS y Linux con Java incluido (§11).
- Manual de usuario, documento de métodos, informe de validación y guía de desarrollo (§13).

### 3.2 Fuera de alcance de la 1.0

- Importar archivos del software de referencia.
- Base de datos compartida en red, usuarios, firmas.
- Modelos distintos de probit/logit (Weibull, gompit, etc.), más de una variable explicativa.
- Actualización automática por internet.
- Otros idiomas.

---

## 4. Flujo de trabajo y pantallas

### 4.1 Flujo típico del laboratorista

1. **Nuevo ensayo** → completa los datos generales (§4.2).
2. **Carga la tabla** de concentraciones, n y muertos (§4.3). Los resultados aparecen al instante
   en el panel derecho mientras escribe.
3. Revisa las **advertencias** (§8) si las hay.
4. Opcional: agrega más poblaciones o elige una **cepa de referencia** para el diagnóstico de
   resistencia (§9).
5. **Generar informe** → paso de revisión: la app muestra la tabla de datos completa en grande y
   pregunta "¿Los datos son correctos?" → PDF.
6. **Guardar** el ensayo.

### 4.2 Datos generales del ensayo

| Campo | Obligatorio | Notas |
|---|---|---|
| Título del ensayo | Sí | Ej.: "LIT 023 – Ivermectina" |
| Producto / principio activo | Sí | Lista cerrada; los nuevos se agregan con "Agregar producto…" y aviso si el nombre se parece a uno existente (D-028) |
| Unidad | Sí | ppm, %, mg/L, µg/mL, mg/kg, µg/insecto… (lista + "otra") |
| Tipo de magnitud | Sí | **Concentración** (→ "CL") o **Dosis** (→ "DL"). Define la terminología en pantalla e informe |
| Fecha del ensayo | Sí | Por defecto, hoy |
| Investigador/a responsable | No | Aparece en el informe si se completa |
| Población / cepa / establecimiento | No | |
| Observaciones | No | Texto libre |
| Campos adicionales | No | Propuesta (a confirmar con el laboratorio), todos opcionales: especie; estadio (larva, ninfa, adulto); edad de las larvas (días); generación (F1…); origen (establecimiento, localidad, provincia, fecha de colecta); método (LIT, LPT, AIT…); tiempo de exposición; tiempo hasta la lectura; temperatura y humedad; formulación / lote del producto; solvente/diluyente; operador/a. Además, campos libres "nombre: valor" que el usuario agrega |

### 4.3 Tabla de datos

- Columnas: **Concentración** · **n (expuestos)** · **Muertos** · % mortalidad (calculado, solo
  lectura) · Observación de la fila.
- La **primera fila es el control** (concentración 0), destacada visualmente. Se puede dejar
  vacía si no hubo control.
- **Réplicas:** se pueden cargar varias filas con la misma concentración (igualdad por valor
  numérico). Opción: **analizar por separado** (cada fila es un grupo, como el software de referencia) o
  **sumadas**. Ojo: a, b y las CL coinciden en ambos modos, pero χ², gl, H y los límites **no**.
  Defecto **[PENDIENTE: decide el laboratorio]**; hay casos de prueba para ambos modos. El informe
  indica el modo usado.
- Toda fila con concentración 0 es control (puede haber varias réplicas de control).
- Edición tipo planilla: Tab/Enter para avanzar, flechas, **pegar desde Excel** (varias filas y
  columnas), borrar filas, deshacer/rehacer.
- Coma o punto decimal: se aceptan los dos al escribir; se muestran con **coma** (formato
  argentino) en pantalla e informe. **No** se acepta separador de miles ("1.234" es ambiguo).
- El recálculo instantáneo valida solo filas completas, con un retardo de ~300 ms, para no
  mostrar errores mientras se escribe.
- Las filas se ordenan por concentración al analizar (sin reordenar lo que el usuario ve, salvo
  que lo pida).
- Errores por celda (borde rojo + mensaje al pasar el mouse): texto no numérico, negativo,
  muertos > n, n = 0, decimales en n o muertos.
- **"Duplicar ensayo"**: crea uno nuevo con las mismas concentraciones y n/muertos vacíos.

### 4.4 Panel de resultados

Se actualiza al instante (sin botón "Calcular"). Muestra, de arriba abajo:

1. **Resumen en lenguaje claro** (§8.3), por ejemplo: "CL50 = 15,02 ppm (IC 95 %: 12,75 – 17,56).
   El ajuste es aceptable; se aplicó corrección por heterogeneidad."
2. Advertencias (§8).
3. Tabla de CL/DL con límites.
4. Gráfico (§4.5).
5. Parámetros (intercepto, pendiente, respuesta natural) con error estándar y t.
6. Tabla de bondad de ajuste (observado, esperado, residuo estandarizado).
7. Diagnóstico de resistencia, si hay referencia (§9).

Las opciones avanzadas (modelo logit, log10 sí/no, modo de respuesta natural, criterio de
heterogeneidad, niveles de CL) están en un panel **"Opciones avanzadas"** plegado, con los valores
por defecto de §6.10.

### 4.5 Gráfico

- Eje X: concentración en escala logarítmica (o lineal si no se usa log10). Eje Y: mortalidad
  (%) en escala probit (o lineal, a elección).
- Puntos observados (mortalidad corregida por respuesta natural, opción) y curva ajustada.
- Línea punteada en la CL50 con su intervalo.
- Varias poblaciones: un color por población, leyenda.
- Exportable como imagen PNG.

### 4.6 Varias poblaciones

Un **análisis** puede contener varias poblaciones (cada una con su tabla). Pestañas o lista
lateral. La primera población es la **base** para las razones (como en el software de referencia). Cuando hay 2 o
más, se muestran las pruebas de igualdad y paralelismo y las razones de DL (§6.8–6.9).

---

## 5. Modelo de datos y archivos

### 5.1 Entidades

```
Ensayo (archivo .cl50)
 ├─ datosGenerales: título, producto, unidad, tipoMagnitud, fecha, investigador, …
 ├─ opciones: modelo, log10, respuestaNatural, heterogeneidad, nivelesCL[]
 ├─ poblaciones[]:
 │    ├─ nombre (sin límite de 8 caracteres)
 │    ├─ control: filas[] (n, muertos)        ← réplicas del control
 │    └─ filas[]: concentración, n, muertos, observación
 └─ referencia (opcional): ReferenciaResistencia (§9.2)

ReferenciaResistencia (biblioteca local, reutilizable)
 ├─ nombre (ej. "INTA A26 – Ivermectina"), producto, unidad
 ├─ tipo: DATOS_CRUDOS | VALORES_PUBLICADOS
 ├─ si datos crudos: una Población completa
 └─ si publicados: CL50, IC95 inferior y superior, (opcional) CL99 e IC, pendiente ± EE, cita bibliográfica
```

### 5.2 Biblioteca de referencias

Las cepas de referencia se guardan en una biblioteca local (carpeta de datos del usuario) para
reutilizarlas en todos los ensayos. Se pueden exportar/importar como archivo para compartirlas
entre computadoras.

### 5.3 Archivo propio `.cl50`

- **JSON en UTF-8**, legible, con un campo `"version"` del formato para poder migrarlo en el
  futuro. Nunca un formato que el usuario tenga que editar a mano.
- Guarda **solo los datos y opciones**, no los resultados (se recalculan al abrir). Así un
  arreglo futuro del motor se aplica a ensayos viejos. *Excepción:* el PDF generado es el registro
  inmutable de lo informado.
- Guardado automático de respaldo cada pocos minutos; al cerrar con cambios sin guardar, se pregunta.
- Lista de "ensayos recientes" en la pantalla inicial.
- **Escritura atómica** (archivo temporal + renombrar): los ensayos suelen estar en OneDrive.
  El autoguardado va a la carpeta de datos de la app, no junto al archivo.
- Se guarda además la versión del motor y un resumen (CL50, χ²): al reabrir con otra versión, si
  los resultados cambian, la app avisa "los resultados difieren de los informados con la vX".
- Se guarda el texto original tipeado de cada concentración.
- El hash del informe (§10.1) se calcula sobre el JSON canónico de datos + opciones + versión del
  motor.

---

## 6. Cálculos

Notación: `d` dosis o concentración; `x = log10(d)` (si la opción log10 está activa; si no,
`x = d`); `n` expuestos; `r` muertos; `F` función de distribución (probit: normal estándar Φ;
logit: logística `1/(1+e^-u)`); `f = F'`.

Referencias principales: Finney (1971); Robertson y Preisler (1992); Robertson et al. (2007);
manual del software de referencia.

### 6.1 Preparación de los datos

1. Si el modo de réplicas es "sumadas", sumar n y r de igual concentración (§4.3).
2. Separar el control (d = 0) del resto; sumar réplicas del control.
3. Si log10 está activo, d debe ser > 0 en las filas no control.
4. Requisitos mínimos: ≥ 2 concentraciones distintas para ajustar; ≥ 3 para tener grados de
   libertad en el χ² (el software de referencia exige 3; nosotros permitimos 2 con advertencia).

### 6.2 Modelo

```
P(x) = C + (1 − C) · F(a + b·x)
```

`a` intercepto, `b` pendiente, `C` respuesta natural (mortalidad del control). En el software de referencia la
escala probit se informa **sin sumar 5** (el intercepto es el de la normal estándar).

### 6.3 Respuesta natural: tres modos

| Modo (interno) | Opción en el software de referencia | Qué hace |
|---|---|---|
| `ESTIMAR` | "Natural Response Parameter: yes" | C es un parámetro más (3 parámetros). La fila del control entra en la verosimilitud y en el χ² |
| `FIJA_CONTROL` | "no", con control presente | C se fija en r/n del control (equivale a la corrección de Abbott). 2 parámetros. El control **no** aparece en el χ² |
| `NINGUNA` | "no", sin control | C = 0. 2 parámetros |

Reglas comprobadas contra el software de referencia:

- **Modo ESTIMAR con control de 0 muertos → El software de referencia NO estima C**: lo fija en 0, imprime "Not
  estimating natural response", usa 2 parámetros y no incluye el control en el χ². Comprobado con
  el ejemplo oficial chor.dat (Conflict y Viridis, §12.2). *El prototipo HTML no hace esto y da
  límites incorrectos en ese caso: es un error del prototipo que la app NO debe copiar.*
- Modo ESTIMAR sin fila de control: El software de referencia igual estima C a partir de las dosis **[A VERIFICAR:
  observado en una prueba manual, sin caso en §12]**. Requiere ≥ 4 dosis; con menos, C = 0 con aviso.
- C se estima en escala natural, acotada a 0 ≤ C < 1; el backtracking respeta la cota. Si
  C < 1e-6 ("converge a 0"), se fija C = 0 y se reajusta con 2 parámetros.
- Siempre: filas incluidas ≥ parámetros.
- Control con r = n (100 % de mortalidad en el control): error.

### 6.4 Estimación por máxima verosimilitud

Log-verosimilitud (binomial), sumando sobre las filas de dosis (y el control si C se estima):

```
ℓ = Σ [ r·ln P + (n − r)·ln(1 − P) ]
```

- Algoritmo: Fisher scoring / Newton-Raphson con paso amortiguado (backtracking si ℓ no mejora).
- Valores iniciales: regresión lineal de los probits/logits empíricos corregidos (con 0 % y 100 %
  ajustados a 0,25/n y 1 − 0,25/n) contra x; C inicial = r/n del control.
- Convergencia: cambio relativo de los parámetros < 1e-10 y |gradiente| < 1e-8; máximo 200
  iteraciones. Si no converge → error explicado, sin resultados.
- **Matriz de varianzas-covarianzas `V` = inversa de la información OBSERVADA** (menos el hessiano
  analítico de ℓ en el máximo), **no** la información esperada. Con la esperada los resultados NO
  coinciden con el software de referencia. Orden interno de parámetros: a, b, C.
- Error estándar = √diag(V); razón t = parámetro / EE (sin H, ver §6.6).
- Precisión numérica: calcular 1 − P como (1 − C)·F(−u), no como 1 − P, para evitar cancelación
  en filas con 100 % (LIT 021 y 023 tienen 153/153 y 191/191). No recortar P a 1e-12 como hace
  el prototipo.
- Errores explícitos: separación completa o cuasi completa (ninguna o una sola mortalidad
  intermedia entre 0 % y 100 %) → "no hay mortalidades intermedias; la pendiente no es estimable";
  b̂ ≤ 0; información observada no definida positiva.

### 6.5 Bondad de ajuste

Para cada fila incluida en el ajuste (las dosis, y el control solo si C se estima):

```
esperado = n·P        residuo = r − n·P
residuo estandarizado = (r − n·P) / √(n·P·(1 − P))
χ² = Σ residuo estandarizado²
gl = (nº de filas incluidas) − (nº de parámetros)
H (heterogeneidad) = χ² / gl
p = P(χ²_gl > χ²)
```

### 6.6 Corrección por heterogeneidad

**Regla el software de referencia real (comprobada):** si **H > 1**, se aplica **siempre**, aunque el χ² no sea
significativo (el manual dice "solo si es significativo al 5 %", pero los informes reales la
aplican con p = 0,21). Al aplicar:

- `V` se multiplica por H.
- En los límites fiduciales se usa **t de Student con gl grados de libertad** en lugar de z.

Si H ≤ 1: V sin cambios y z normal. (Opción avanzada: "solo si χ² significativo", desactivada por
defecto.)

**H solo entra en los límites fiduciales (§6.7).** Los errores estándar, las razones t y la matriz
V que se **informan** van **sin** multiplicar por H (caso 12.1: EE(b) = 0,200 = √0,0398994 con
H = 2,38). Tampoco usan H las razones (§6.9) ni las pruebas LR (§6.8). La advertencia de pendiente
no significativa (§8.2) usa la t sin H, como el software de referencia.

Si **gl ≤ 0**, H y p no existen: no se corrige, se usa z y se avisa.

### 6.7 Dosis/concentración letal y límites fiduciales (Fieller)

Para un porcentaje p: `z_p = F⁻¹(p)` (probit: cuantil normal; logit: ln(p/(1−p))).

**Probit 9** (CL 99,9968 %): El software de referencia usa internamente **z = 4,000157**, no exactamente 4.

```
m = (z_p − a) / b                    (CL en escala x; CL = 10^m si log10)
t = cuantil (1+nivel)/2 de t_gl (si se corrige heterogeneidad) o de z (si no)
g = t² · v_bb / b²
si g ≥ 1: no hay límites (la pendiente no es distinta de 0 a ese nivel)
centro = m + g·v_ab / v_bb
radio  = (t / |b|) · √( v_aa + 2m·v_ab + m²·v_bb − g·(v_aa − v_ab²/v_bb) )
límites = (centro ± radio) / (1 − g)          → 10^límite si log10
```

(`v_aa, v_ab, v_bb` son los elementos de V, ya multiplicados por H si corresponde.)

**Regla de impresión del software de referencia (comprobada en 6 casos):** si **g ≥ 0,5** en un nivel de
confianza, **no se informan los límites de ese nivel** (la columna queda vacía). g no depende de
p, así que se oculta la columna completa. Casos: g = 0,408 se imprime; g = 0,532, 0,786 y 2,058
no se imprimen. La app debe mostrar en su lugar "no confiable (g = 0,53)" con una nota explicativa,
en lugar de dejar el espacio en blanco.

### 6.8 Pruebas de hipótesis entre poblaciones (cociente de verosimilitudes)

Con k ≥ 2 poblaciones:

- **Igualdad** (misma pendiente y mismo intercepto): `LR = 2·(Σ ℓ_individuales − ℓ_común)`,
  gl = 2(k − 1). ℓ_común: un solo par (a, b) para todas (cada población conserva su C).
- **Paralelismo** (misma pendiente): ℓ con un b común e interceptos propios; gl = k − 1.
- Rechazo si p < 0,05.

**Formulación que reproduce el software de referencia** (verificada en la revisión; de cinco variantes probadas,
es la única que da exactamente chor.dat):

- ℓ_ind = Σ ℓ_i de los ajustes individuales.
- En los ajustes restringidos (b común; o a y b comunes), **C_i NO se reestima: se fija en el Ĉ_i
  del ajuste individual** (0 si no se estimó). El aporte del control es constante y se omite.
- Igualdad: LR = 2(ℓ_ind − ℓ_igual), gl = 2(k − 1). Paralelismo: LR = 2(ℓ_ind − ℓ_paral), gl = k − 1.
- **Sin H ni t**: χ² directo.

Valores esperados de chor.dat: igualdad χ² = 83,29, gl 4, p = 0,000 (rechazada); paralelismo
χ² = 0,60, gl 2, p = 0,741 (no rechazada). Valores intermedios de control: ajuste paralelo
b = 2,6539, a = 3,6679 / 2,1166 / 3,0876; ajuste igual a = 1,8012, b = 1,5272.
(Alternativas descartadas: C reestimada por población 83,14 / 0,597 / p 0,742; C común 81,45 /
0,403; sin C 81,17 / 0,434.)

### 6.9 Razones de dosis letales (LD ratio)

El software de referencia calcula, para cada población i ≠ 1: **razón = CL_1 / CL_i** (la primera población es la
base). Fórmula **comprobada en los 8 valores del ejemplo oficial**:

```
log10(razón) = m_1 − m_i
Var(m_j) = (v_aa + 2·m_j·v_ab + m_j²·v_bb) / b_j²     (método delta; V sin multiplicar por H)
EE = √(Var(m_1) + Var(m_i))
IC 95 % = 10^(log10(razón) ± 2,0 · EE)
```

Observaciones:

- El valor crítico que reproduce el software de referencia es **2,0** (no 1,96): los 8 límites coinciden al
  tercer decimal solo con 2,0. El manual lo dice explícitamente (IV.I, paso 4: 10^(a ± 2σ)).
- **La razón no usa H**, aunque ambas poblaciones tengan H > 1 (en chor.dat Conflict H = 1,25 y
  Lambert H = 1,10; con H los límites no coinciden). Verificado.
- Una razón es significativa si su IC no incluye 1.
- **Solo con log10.** Sin log10 la app no ofrece razones ni RR (no hay evidencia de qué hace
  el software de referencia).

### 6.10 Valores por defecto

| Opción | Defecto |
|---|---|
| Modelo | Probit |
| log10 de la dosis | Sí |
| Respuesta natural | ESTIMAR (con las reglas de §6.3) |
| Heterogeneidad | Corregir siempre que H > 1 |
| CL a informar | 50 y 99 (configurable: cualquier %, 90, P9) |
| Niveles de confianza | 90, 95, 99 % (el informe resumido muestra 95 %) |

### 6.11 Precisión numérica

- Todos los cálculos en `double`. Funciones especiales propias o de una biblioteca probada
  (normal y su inversa, t de Student y su inversa, χ²): precisión mínima 1e-10 relativa.
- Las pruebas comparan contra el software de referencia con la precisión que el software de referencia imprime (3 decimales o 5
  cifras significativas).

---

## 7. Comportamientos del software de referencia a replicar o a evitar

| Comportamiento | Decisión |
|---|---|
| Covarianza con información observada | **Replicar** |
| Heterogeneidad si H > 1 aunque χ² no sea significativo | **Replicar** (defecto) |
| Probit 9 con z = 4,000157 | **Replicar** |
| C fija en r/n del control con "Natural response: no" | **Replicar** (modo FIJA_CONTROL) |
| Control con 0 muertos → no estima C | **Replicar** |
| Ocultar límites con g ≥ 0,5 | **Replicar el criterio**, pero mostrar el motivo |
| Razón de DL = CL_base / CL_i con valor crítico 2,0 | **Replicar**; además mostrar RR = CL_i / CL_ref (§9) |
| "P9" significa probit 9, no CL90 | Mostrar como "CL 99,9968 % (probit 9)" |
| Pierde la última línea sin salto de línea final | **Evitar** (no hay archivos de texto) |
| Nombres de preparación de máximo 8 caracteres | **Evitar** |
| Imprime la dosis 1,000 como "0.000" en la tabla de χ² | **Evitar** (error de formato del software de referencia) |
| Columna de límites vacía sin explicación | **Evitar** |
| Máximo 50 preparaciones / 300 grupos | Sin límite práctico |

---

## 8. Validaciones, advertencias e interpretación

### 8.1 Errores (impiden calcular; se explican en la celda y en el panel)

- Menos de 2 concentraciones distintas con datos.
- Valores no numéricos, negativos, n = 0, muertos > n, n o muertos con decimales.
- Concentración ≤ 0 fuera de la fila de control con log10 activo.
- Todas las filas con 0 % o todas con 100 % de mortalidad.
- El ajuste no converge.

### 8.2 Advertencias (se calcula igual, con aviso visible y en el informe)

| Situación | Mensaje (borrador) |
|---|---|
| **Pendiente no significativa** (t de la pendiente < 1,96) | "No hay relación dosis-respuesta clara: la pendiente no es distinta de cero. Las CL no son válidas y no deben informarse." (El manual del software de referencia dice que en este caso los datos deben excluirse.) |
| g ≥ 0,5 en un nivel | "Los límites al X % no son confiables (g = …): la estimación es muy imprecisa." |
| g ≥ 1 | "No se pueden calcular límites al X %." |
| χ² significativo (p < 0,05) | "Los datos no se ajustan bien al modelo. Revise el gráfico y los residuos." |
| Residuo estandarizado \|r\| > 2 en una fila | "La fila de X ppm se aparta del modelo (residuo = …). ¿Hay un error de carga?" |
| Mortalidad del control alta | Dos umbrales configurables. Defecto: > 10 % aviso ("Mortalidad del control alta; verifique el ensayo"); > 20 % aviso fuerte ("Muchas guías consideran inválido un ensayo con más de 20 % de mortalidad en el control"). Valores tomados de la práctica habitual (Abbott con 5–20 %); el laboratorio puede cambiarlos |
| Mortalidad que baja al subir la concentración (no monótona marcada) | Aviso suave |
| Concentraciones repetidas en filas no marcadas como réplica | "¿Es una réplica o un error de tipeo?" |
| Valor fuera de escala: la razón entre dos concentraciones consecutivas (ordenadas) supera 3 veces la mediana de esas razones (ej. 344 entre 16,8 y 43,96) | "¿Es correcto X? Parece fuera de escala." |
| g ≥ 1 al 95 % aunque t ≥ 1,96 | También dispara la advertencia de pendiente no significativa |
| CL extrapolada fuera del rango de concentraciones ensayadas | "La CL99 está fuera del rango ensayado: es una extrapolación." |
| Sin control | "No hay control: no se puede evaluar la mortalidad natural." |
| Menos de 3 concentraciones | "Con 2 concentraciones no se puede evaluar el ajuste (gl = 0)." |

### 8.3 Resumen en lenguaje claro

Texto generado que acompaña los resultados, por ejemplo:

> "La CL50 de la población LIT 023 es 15,02 ppm (IC 95 %: 12,75 – 17,56). La pendiente es
> 3,56 ± 0,33. El ajuste muestra heterogeneidad (H = 3,97), por lo que los intervalos se
> ampliaron. Comparada con la cepa de referencia INTA A26 (CL50 = 6,7 ppm), la RR50 es 2,24
> (IC 95 %: …): **población resistente** según Castro-Janer et al. (2011)."

---

## 9. Diagnóstico de resistencia

### 9.1 Criterio (Castro-Janer et al. 2011, usado en Sarli et al. 2021)

- **Susceptible:** la CL50 de la población no es estadísticamente distinta de la referencia.
- **Resistencia incipiente:** distinta y RR50 < 2.
- **Resistente:** distinta y RR50 ≥ 2.

`RR50 = CL50 población / CL50 referencia` (y RR99 análogo). **Siempre con las CL estimadas, nunca
con los límites del intervalo** (error encontrado en los cálculos manuales actuales).

### 9.2 Cepa de referencia

Dos formas de cargarla (la biblioteca guarda ambas):

1. **Datos crudos** (concentraciones, n, muertos): la app la ajusta como una población más. Es la
   forma preferida.
2. **Valores publicados** (CL50 con IC 95 %, opcional CL99 con IC y pendiente): la app estima el
   error de log10(CL50) con el **semiancho mayor** del IC en escala log (conservador, porque los
   IC de Fieller son asimétricos y suelen incluir H y t):
   `EE ≈ max(log10(sup) − log10(CL50), log10(CL50) − log10(inf)) / 1,96`.
   Pantalla e informe dicen: "RR aproximada, calculada con valores publicados de la referencia".
   Con valores publicados, el criterio exacto es el de no superposición de IC (§9.3).
3. **Solo la CL50** (sin intervalo; es lo que el laboratorio tiene hoy de INTA A26: 6,7 ppm para
   ivermectina, 0,342 para fipronil). La app calcula la RR50 con la CL50 estimada de la población
   y clasifica como el laboratorio, solo por la RR50: ≥ 2 resistente; < 2 "susceptible o
   resistencia incipiente" (sin el IC de la referencia no se separan). Pantalla e informe lo
   aclaran (D-027).

Requisitos: misma unidad, producto y modelo que el ensayo (si no, error). El `.cl50` guarda una
**copia** de la referencia usada, no un vínculo a la biblioteca (el ensayo no cambia si la
biblioteca cambia).

El laboratorio **no tiene los datos de INTA A26**: se cargarán cuando haga falta. La app no trae
ninguna referencia precargada.

### 9.3 "Estadísticamente distinta": dos criterios, ambos mostrados

1. **No superposición de los IC 95 % de las CL50** (con H y t, §6.7): el criterio **publicado**
   por el laboratorio (Sarli et al. 2021). **Criterio principal por defecto.**
2. **IC de la RR**, en dos versiones:
   - sin H (§6.9, sin H, valor crítico 2,0): réplica exacta del software de referencia;
   - **corregido por heterogeneidad** (Var_j × H_j si H_j > 1): recomendado, porque los LIT reales
     tienen H entre 4 y 9 y sin corrección el EE queda subestimado hasta ~3 veces (casi toda RR
     saldría "distinta de 1").

El criterio principal es configurable. Si los criterios no coinciden, la app lo avisa: "Los
criterios difieren; la clasificación depende del método". La clasificación usa la RR **sin
redondear** (1,996 no es ≥ 2).

### 9.4 Presentación

Tabla: población · CL50 (IC 95 %) · RR50 (IC 95 %) · CL99 (IC 95 %) · RR99 (IC 95 %) ·
clasificación · criterio. Con la cuenta escrita (ej. "RR50 = 15,018 / 6,7 = 2,24") para que el
investigador la pueda verificar.

---

## 10. Informe y exportación

### 10.1 Informe PDF

Encabezado con logo INTA **[PENDIENTE: logo vectorial]**, nombre del laboratorio, título del
ensayo, fecha, investigador (si se cargó), versión de CL50 y fecha de generación.

Contenido, en orden:

1. Resumen en lenguaje claro (§8.3) y advertencias.
2. **Tabla de datos completa usada en el análisis** (réplicas y totales, control incluido). Nunca
   se omite.
3. CL/DL con límites 90/95/99 %.
4. Gráfico.
5. Parámetros, matriz de covarianzas, bondad de ajuste.
6. Diagnóstico de resistencia (si corresponde).
7. Pruebas entre poblaciones y razones (si corresponde).
8. Métodos: modelo, opciones usadas, referencias bibliográficas.

Formato: A4, español, coma decimal. Pie de página con número de página y huella del archivo de
datos (hash corto), para trazabilidad.

### 10.2 Exportación

- **Excel (.xlsx):** una hoja con datos y otra con resultados, en celdas numéricas (no texto).
- **Gráfico:** PNG.
- **Texto sin H** (opcional, para comparar con informes viejos): mismo diseño de columnas.

---

## 11. Arquitectura técnica

### 11.1 Tecnología

| Aspecto | Elección | Motivo |
|---|---|---|
| Lenguaje | **Java 25 LTS** | Pedido del usuario; LTS vigente a dic. 2026 |
| Interfaz | **JavaFX 25** | Moderna, multiplataforma. Gráfico propio en Canvas (JavaFX no trae ejes probit ni log), con el mismo modelo dibujado en PDF vectorial |
| Tabla editable | Evaluar ControlsFX `SpreadsheetView` | Pegar desde Excel y deshacer es el mayor riesgo de la interfaz |
| Construcción | **Maven** con **Maven Wrapper** (`mvnw`) | Compila sin instalar nada más que el JDK |
| PDF | Apache **PDFBox** 3 | Libre (Apache 2.0). Incrustar fuente TTF (DejaVu o Noto): las 14 estándar no tienen χ, ≥, µ. Ayudante propio para tablas |
| Excel | **fastexcel** (dhatim) | Solo escritura, liviano (POI suma ~15 MB y complica jlink) |
| JSON | Jackson | Estándar |
| Pruebas | JUnit 5 | |
| Instaladores | **jpackage** (JDK), con Java incluido | El usuario no instala Java |
| Integración continua | GitHub Actions: compila, corre pruebas y arma instaladores de Windows (.msi), macOS (.dmg) y Linux (.deb) | Cada sistema se construye en su propio sistema |

Estadística: distribuciones de **Apache Commons Statistics** (normal, t, χ² e inversas), con
pruebas contra valores tabulados.

**Empaquetado y firma:**

- **Windows es la plataforma principal.** Instalador `.msi` por usuario
  (`--win-per-user-install`: no requiere permisos de administrador, habitual en PC
  institucionales) **y** un ZIP portátil. jpackage necesita WiX 3.x: fijar la versión en CI.
- Sin firma digital, Windows SmartScreen muestra "aplicación no reconocida". Como el código será
  abierto, evaluar firma gratuita con **SignPath Foundation**. Mientras tanto, el manual explica
  cómo abrirla igual.
- macOS (builds separados arm64 y x64) y Linux (.deb): sin firma, con instrucciones en el manual.
  Firmar en macOS requiere cuenta Apple Developer (USD 99/año).
- PDFBox y Jackson no son modulares: jlink solo para el runtime (JDK + JavaFX), la app en
  classpath, con una clase `Lanzador` que no extiende `Application`.
- **Probar un instalador mínimo en una PC del laboratorio en la fase 2**, no al final.

### 11.2 Módulos y paquetes

```
ar.gob.inta.cl50
 ├─ motor        Cálculo puro. SIN dependencias de interfaz, archivos ni PDF.
 │    ├─ distribuciones   normal, t, χ², inversas
 │    ├─ modelo           Probit, Logit (interfaz Enlace: F, f, f', F⁻¹)
 │    ├─ ajuste           máxima verosimilitud, información observada
 │    ├─ bondad           χ², residuos, heterogeneidad
 │    ├─ dosisletal       CL y límites de Fieller
 │    ├─ comparacion      pruebas LR, razones de DL
 │    └─ resistencia      RR, clasificación Castro-Janer
 ├─ datos        Entidades (Ensayo, Poblacion, Fila, Referencia…) y validación
 ├─ persistencia Lectura/escritura .cl50 (JSON) y biblioteca de referencias
 ├─ informe      PDF, Excel, texto sin H
 └─ ui           JavaFX (vistas, controladores). Solo llama a motor/datos/persistencia/informe
```

Reglas:

- **El motor no conoce la interfaz.** Recibe datos y devuelve objetos de resultado inmutables
  (records). Se puede usar desde pruebas o desde línea de comandos.
- Resultados con los valores en `double`; el formateo (coma decimal, decimales) se hace solo en
  `ui` e `informe`.
- Un pequeño **modo de línea de comandos** (`cl50 --analizar archivo.cl50`) que imprime los
  resultados: útil para pruebas y para mantenimiento.

### 11.3 Comentarios y documentación del código

- **Todo en español**: comentarios, Javadoc, nombres de clases y métodos del dominio
  (`ajustarProbit`, `calcularLimitesFieller`). Palabras técnicas de Java en inglés como siempre.
- **Javadoc en toda clase y método público**, con la fórmula en notación legible y la referencia
  bibliográfica o la sección de este documento (ej. "Ver ESPECIFICACION §6.7").
- Los comentarios explican **por qué**, sobre todo en las particularidades del software de referencia
  (ej. "z = 4,000157 y no 4: así lo calcula el software de referencia, ver DECISIONES D-004").
- Constantes con nombre, nunca números sueltos (`Z_PROBIT_9 = 4.000157`,
  `UMBRAL_G_LIMITES = 0.5`, `VALOR_CRITICO_RAZON = 2.0`).

### 11.4 Textos de la interfaz

Todos los textos visibles en `src/main/resources/textos.properties` (UTF-8). Cambiar una palabra
no requiere tocar código.

### 11.5 Estructura del repositorio

```
cl50/
├─ README.md            Qué es, cómo instalar, cómo compilar
├─ CHANGELOG.md         Cambios por versión
├─ CONTRIBUIR.md        Reglas para modificar el código
├─ LICENSE             Licencia abierta (ver §16)
├─ ESPECIFICACION.md   Este documento
├─ CLAUDE.md           Contexto para asistentes de IA
├─ mvnw, mvnw.cmd, pom.xml
├─ docs/
│   ├─ MANUAL_USUARIO.md (+ PDF)
│   ├─ METODOS.md        Fórmulas, referencias, y dónde está cada una en el código
│   ├─ VALIDACION.md     Casos contra el software de referencia con resultados (generado por las pruebas)
│   ├─ ARQUITECTURA.md   Diagrama, módulos, recetas de cambios típicos
│   ├─ DECISIONES.md     Registro de decisiones (D-001, D-002…)
│   └─ referencia/       Manual del software de referencia, trabajos citados
├─ src/main/java/…
├─ src/main/resources/  textos.properties, logos, íconos
└─ src/test/java/…      + src/test/resources/casos/  (casos de validación en JSON)
```

---

## 12. Casos de validación (pruebas automáticas obligatorias)

Cada caso vive en `src/test/resources/casos/*.json` con datos, opciones y resultados esperados del
software de referencia. **Una versión no se publica si alguna prueba falla.** Tolerancia: **±1 en el último
dígito impreso por el software de referencia** (el software de referencia usa otra aritmética; los valores frontera pueden
redondear distinto). Cada caso que dependa de esa holgura se anota en `VALIDACION.md`.
Formato de impresión del software de referencia por magnitud (necesario para la exportación de texto):
0,013 · 13,881 · 878,64 · 4243,9 · 0,62958E+06 (≈ 5 cifras significativas, notación E si es grande).

Opciones salvo indicación: probit, log10 sí, respuesta natural ESTIMAR, heterogeneidad si H > 1.

### 12.1 Ivermectina, ejemplo del laboratorio (el software de referencia, 28/11/2023)

Control 63/4. Dosis (d, n, r): (4, 142, 22) (5,8, 85, 28) (11, 90, 39) (16,8, 111, 59)
(34,3, 129, 114) (43,9, 134, 114).

| Resultado | El software de referencia |
|---|---|
| a / C / b | −2,537 (0,279) / 0,065 (0,031) / 2,221 (0,200) |
| V | aa 0,778882E-01; aC −0,554062E-02; ab −0,537248E-01; CC 0,932305E-03; Cb 0,326173E-02; bb 0,398994E-01 |
| χ² / gl / H | 9,5231 / 4 / 2,3808 |
| CL50 | 13,881 — 90 %: 9,766–18,029; 95 %: 8,429–19,404; 99 %: 4,182–24,086 |
| P9 | 878,64 — 90 %: 368,45–4243,9; 95 %: 304,03–9158,7; 99 %: 196,54–0,62958E+06 |

### 12.2 Ejemplo oficial del software de referencia: chor.dat (manual, apéndices B–D)

`Conflict`: control 30/0; (0,02, 48, 12) (0,03, 50, 15) (0,05, 50, 31) (0,07, 48, 31) (0,10, 59, 52)
`Lambert`: control 359/7; (0,10, 70, 22) (0,20, 49, 27) (0,30, 50, 38) (0,50, 50, 48)
`Viridis`: control 40/0; (0,03, 68, 13) (0,05, 77, 26) (0,07, 76, 38) (0,10, 79, 55) (0,20, 79, 69)
CL: 10, 50, 90, P9.

| Prep | a | b | C | χ² / gl / H |
|---|---|---|---|---|
| Conflict | 3,593 (0,479) | 2,598 (0,353) | no se estima | 3,7541 / 3 / 1,2514 |
| Lambert | 2,306 (0,302) | 2,921 (0,403) | 0,020 (0,007) | 2,1916 / 2 / 1,0958 |
| Viridis | 2,974 (0,329) | 2,555 (0,281) | no se estima | 0,772 / 3 / 0,257 |

| CL | Conflict 90 % / 95 % | Lambert 90 % / 95 % | Viridis 90 % / 95 % / 99 % |
|---|---|---|---|
| CL10 | 0,013: 0,006–0,019 / 0,004–0,021 | 0,059: 0,023–0,089 / 0,008–0,101 | 0,022: 0,016–0,027 / 0,015–0,027 / 0,013–0,029 |
| CL50 | 0,041: 0,033–0,051 / 0,029–0,055 | 0,162: 0,118–0,206 / 0,089–0,234 | 0,069: 0,062–0,076 / 0,060–0,078 / 0,058–0,081 |
| CL90 | 0,129: 0,094–0,240 / 0,086–0,361 | 0,446: 0,324–0,877 / 0,291–1,936 | 0,218: 0,179–0,285 / 0,173–0,304 / 0,164–0,351 |
| P9 | 1,435: 0,571–9,856 / 0,458–36,456 | 3,801: 1,541–33,948 / 1,179–517,814 | 2,522: 1,449–5,585 / 1,328–6,779 / 1,134–10,446 |

Conflict y Lambert: columna 99 % vacía (g = 0,786 y 2,058).

Razones (base Conflict), IC 95 %:

| | CL10 | CL50 | CL90 | P9 |
|---|---|---|---|---|
| Lambert | 0,225 (0,134–0,378) | 0,255 (0,204–0,319) | 0,289 (0,190–0,440) | 0,378 (0,107–1,332) |
| Viridis | 0,616 (0,384–0,987) | 0,604 (0,495–0,737) | 0,593 (0,390–0,901) | 0,569 (0,166–1,955) |

Igualdad: χ² 83,29, gl 4, p 0,000, rechazada. Paralelismo: χ² 0,60, gl 2, p 0,741, no rechazada.

Estado: individuales y razones **reproducidos exactamente** con el motor del prototipo (aplicando
la regla "control con 0 muertos → no estimar C"). Pruebas LR reproducidas en la revisión con la
formulación de §6.8 (83,291 / 0,598 / p 0,7414).

### 12.3 Fipronil LIT 075 (informe .TXT del software de referencia)

Respuesta natural **FIJA_CONTROL**, control 37/2 (**inferido**: C = 2/37 reproduce todo, pero el
control real no está confirmado; prueba de respaldo, no bloqueante).
(0,1, 116, 8) (0,3, 51, 6) (0,6, 111, 29) (1, 130, 42) (1,5, 114, 52) (2, 172, 91) (2,5, 195, 93)
(3, 157, 77). CL 50, 90, 99, P9.

| Resultado | El software de referencia |
|---|---|
| a / b | −0,551 / 1,254 |
| χ² / H | 8,3672 / 1,3945 (corrección aplicada con p ≈ 0,21) |
| CL50 | 2,748 (95 %: 2,121–4,127) |
| CL90 / CL99 / P9 | 28,918 / 196,99 / 4259,6 |

### 12.4 Ivermectina LIT 021 (archivo `LIT 021-23.data.txt`, con salto de línea final)

Control 63/4. (4, 305, 14) (5,8, 223, 20) (8,2, 233, 13) (11, 247, 17) (16,8, 206, 66)
(34,3, 141, 74) (43,96, 128, 102) (51,4, 153, 153). CL 50, 90, 99.

| Resultado | El software de referencia |
|---|---|
| V_aa | 0,182777 |
| χ² / gl / H | 55,652 / 6 / 9,2753 |
| CL50 | 26,902 — 90 %: 21,194–32,748; 95 %: 19,403–34,647 |
| CL90 | 52,507 — 90 %: 41,747–79,646; 95 %: 39,793–96,385 |
| CL99 | 90,572 — 90 %: 64,115–186,004; 95 %: 60,121–263,855 |
| 99 % | vacío (g = 0,532) |

### 12.5 Ivermectina LIT 021, corrida anterior (sin salto de línea final: El software de referencia perdió 51,4)

Mismos datos que 12.4 pero con **11,8** en lugar de 11 y **sin** la fila 51,4.
El software de referencia: χ² 28,586, gl 5, H 5,7171; CL50 29,483 (90 %: 24,140–37,406; 95 %: 22,688–41,071);
CL90 65,407; CL99 125,242; P9 354,585 (90 % inferior 169,229, superior 1822,816).
*Sirve como prueba de que el motor coincide y como documentación del defecto del software de referencia.*

### 12.6 Ivermectina LIT 023

Control 60/4. (4, 361, 16) (5,8, 382, 37) (8,2, 352, 89) (11, 397, 142) (16,8, 363, 189)
(34,3, 180, 161) (51,4, 191, 191).
El software de referencia: CL50 15,018 (90 %: 13,245–16,954; 95 %: 12,753–17,556); P9 199,981.
Motor (a confirmar con el informe completo del software de referencia): χ² 19,8377, gl 5, H 3,9675; CL10 6,552;
CL90 34,422.

### 12.7 Fipronil LIT 015, corrida sin la última dosis

Control 100/4. (0,1, 120, 60) (0,3, 130, 65) (0,6, 214, 192) (1, 205, 184) (1,5, 209, 200)
(2, 204, 187) (2,5, 239, 224) [(3, 200, 194) — omitida por el software de referencia].
El software de referencia (sin 3,0): a 1,158, b 1,340, χ² 41,787, gl 5, H 8,3573; CL50 0,137 (90 %: 0,031–0,264;
95 %: 0,012–0,301); CL90 1,236 (90 %: 0,759–2,703; 95 %: 0,664–4,075).

### 12.8 Fipronil LIT 018: caso sin relación dosis-respuesta

Control 100/4. (0,6, 119, 7) (1, 95, 5) (1,5, 129, 26) (2, 147, 8) (2,5, 112, 8).
El software de referencia (sin 2,5): a −1,644, C 0,038, b 0,705 (EE 0,623), χ² 21,302, gl 2, H 10,6509; CL50 215
sin límites. **Prueba de la advertencia de pendiente no significativa** (§8.2): la app debe
mostrarla en ambos casos (con y sin 2,5).

### 12.9 Comparación del laboratorio (página web vs el software de referencia, CL50)

021 ivm 29,241 = 29,241 · 023 ivm 15,018 = 15,018 · 016 ivm 1,170 = 1,170 · 020 ivm
14,793 = 14,793 · 015 fipro 0,137 vs 0,138 (explicado, 12.7) · 018 ivm 21,935 vs 22,436 ·
012 ivm 2,931 vs 2,916 · 021 fipro 1,608 vs 1,801.
Nota: el 29,241 de "021 ivm" no corresponde a ninguna de las corridas de §12.4 (26,902) ni §12.5
(29,483): es otra carga de datos. Los archivos de estos ensayos **no están disponibles**, así que
esta tabla queda solo como antecedente, no como prueba automática.

### 12.10 Pruebas unitarias del motor

Además de los casos: distribuciones contra tablas (normal, t con gl 1–30 y 100, χ²), inversas
ida y vuelta, logit contra un caso publicado **[PENDIENTE: caso logit de referencia]**, y casos
límite (2 dosis, 0 % y 100 % en extremos, control 0/n, sin control, g ≥ 1).

---

## 13. Entregables de documentación

| Documento | Para quién | Contenido |
|---|---|---|
| `docs/MANUAL_USUARIO.md` + PDF | Laboratoristas | Instalación, primer ensayo paso a paso con capturas, réplicas, varias poblaciones, referencias, diagnóstico de resistencia, informe, qué significa cada advertencia, preguntas frecuentes |
| `docs/METODOS.md` | Investigadores, revisores | Todas las fórmulas de §6 y §9 con referencias, y para cada una: clase y método que la calcula |
| `docs/VALIDACION.md` | Investigadores, auditoría | Cada caso de §12: datos, valores del software de referencia, valores de CL50, diferencia. Generado por las pruebas |
| `docs/ARQUITECTURA.md` | Programadores | Diagrama de módulos, flujo de datos, recetas: agregar un campo al informe, cambiar un texto, agregar un modelo, publicar una versión |
| `docs/DECISIONES.md` | Programadores | Una entrada por decisión no obvia: contexto, decisión, alternativa descartada, evidencia. Iniciar con las de §7 |
| `README.md`, `CHANGELOG.md`, `CONTRIBUIR.md` | Todos | Estándar |

Todo en español.

---

## 14. Plan de trabajo

| Fase | Quién | Entrega | Revisión |
|---|---|---|---|
| 1 | Opus | Esta especificación + `CLAUDE.md` | **Fable revisa** la especificación |
| 2 | Opus | Proyecto Maven, `motor` completo, todas las pruebas de §12 en verde, modo línea de comandos, `METODOS.md`, `DECISIONES.md` | **Fable revisa** motor y arquitectura |
| 3 | Opus | Interfaz JavaFX, persistencia, informe PDF/Excel | Prueba de los laboratoristas |
| 4 | Opus | Instaladores (GitHub Actions), manual de usuario, `ARQUITECTURA.md`, `VALIDACION.md` | **Fable: revisión final** |
| 5 | — | Versión 1.0 para el laboratorio | Feedback → 1.1 |

Agregados de la revisión:

- En la fase 2, además: instalador mínimo probado en una PC del laboratorio.
- Antes de la fase 3: **maqueta navegable** de la interfaz para que la vean los laboratoristas.
- **Criterio de aceptación de la 1.0:** uso en paralelo con el software de referencia durante N ensayos (N a
  definir) sin diferencias inexplicadas.
- `ARQUITECTURA.md` documenta el proceso de publicación de versiones y la custodia de
  certificados de firma.

---

## 15. Glosario

- **CL50 / DL50:** concentración / dosis que mata al 50 % (CL si se mide concentración, DL si dosis).
- **Respuesta natural (C):** mortalidad sin producto (control).
- **Heterogeneidad (H):** χ²/gl; > 1 indica más variabilidad de la esperada.
- **g:** índice de Finney de precisión de la pendiente; cuanto más cerca de 1, peores los límites.
- **Probit 9:** CL 99,9968 %.
- **RR50:** razón de resistencia, CL50 población / CL50 referencia.
- **LIT:** test de inmersión de larvas.

---

## 16. Pendientes y preguntas abiertas

**Decidido (11/12/2026):**

- Código en **GitHub con licencia abierta** (propuesta: MIT o Apache 2.0; ver punto 3).
- Cepa INTA A26: no hay datos; se carga cuando haga falta (§9.2).
- Archivos de LIT 016, 020, 018, 012 y 021 fipronil: no disponibles (§12.9 queda como antecedente).
- Umbral de mortalidad del control: sin dato del laboratorio; se usan 10 % / 20 % configurables (§8.2).
- Feedback: por ahora solo la comparación en Excel; el resto llegará con el uso.
- Resueltos en la revisión: pruebas LR (§6.8), H en razones (§6.9), Excel con fastexcel.

**Pendiente del laboratorio / usuario:**

1. **Logo:** solo hay un manual de marca viejo; el isologo se conservó. Conseguir el SVG oficial
   (Wikimedia Commons tiene `Logo_INTA.svg`) o el del manual, versión a color para fondo claro, e
   isotipo cuadrado para el ícono. Confirmar si el área de comunicación del INTA debe aprobar su uso.
2. Confirmar los campos adicionales propuestos en §4.2.
3. Licencia exacta (MIT o Apache 2.0 recomendadas) y titular del copyright (¿INTA? ¿autores?):
   conviene consultarlo con el área de vinculación tecnológica del INTA antes de publicar.
4. Responsable/contacto para "Acerca de" y nombre de la cuenta u organización de GitHub.
5. Modo de réplicas por defecto: por separado (como el software de referencia) o sumadas (§4.3).
6. Criterio principal de diagnóstico: no superposición de IC (defecto) o IC de la RR (§9.3).
7. Informe del software de referencia completo de LIT 023 (para confirmar los valores no impresos en la captura).
8. Si es posible: correr chor.dat y un LIT en el software de referencia con modelo **logit** y guardar el .txt
   (único modo de validar logit).

**Técnicos (fase 2):**

9. Logit: mientras no haya informe del software de referencia, validar contra un GLM binomial (R o statsmodels;
   en logit la información observada coincide con la esperada) y marcar en la interfaz "logit no
   validado contra el software de referencia". L9 en logit: z = ln(p/(1−p)) con p = 0,999968, sin verificar.
10. El manual dice "g mayor que 0,5" y usamos ≥: indistinguible en la práctica, anotado en DECISIONES.

**Pedidos del usuario (pendientes, 11/12/2026):**

11. **Gráfico apto para publicaciones:** "Guardar gráfico como imagen" (y el gráfico del PDF) debe
    salir a **300 dpi** como mínimo, para que se pueda usar en publicaciones científicas.
    Hoy se exporta a la resolución de pantalla. Considerar también un formato vectorial (SVG o PDF),
    y revisar el tamaño de letras y líneas para que se lean impresos.
12. **Tecleo muy rápido con la computadora cargada (baja prioridad):** la prueba `TecleoTest`
    falló una vez en una corrida completa ("361" quedó "1"); repetida, pasa. Probablemente el
    campo de edición se cerró entre dos teclas y la siguiente abrió una edición nueva. No se pudo
    reproducir y se dejó de investigar por decisión del usuario (caso muy improbable con tecleo
    humano). Si un laboratorista ve un número "recortado", retomar desde acá.

---

## 17. Referencias

- Abbott, W.S. 1925. A method of computing the effectiveness of an insecticide. J. Econ. Entomol. 18: 265–267.
- Castro-Janer, E., Rifran, L., González, P., Niell, C., Piaggio, J., Gil, A., Schumaker, T.T.S. 2011. Determination of the susceptibility of *Rhipicephalus (Boophilus) microplus* (Acari: Ixodidae) to ivermectin and fipronil by larval immersion test (LIT) in Uruguay. Vet. Parasitol. 178: 148–155. https://doi.org/10.1016/j.vetpar.2010.12.035
- Finney, D.J. 1971. Probit Analysis, 3rd ed. Cambridge University Press.
- Klafke, G.M., Castro-Janer, E., Mendes, M.C., Namindome, A., Schumaker, T.T.S. 2012. Applicability of in vitro bioassays for the diagnosis of ivermectin resistance in *Rhipicephalus microplus*. Vet. Parasitol. 184: 212–220.
- Manual de usuario del software de referencia usado hasta ahora por el laboratorio (2003).
- Robertson, J.L., Preisler, H.K. 1992. Pesticide Bioassays with Arthropods. CRC Press.
- Robertson, J.L., Russell, R.M., Preisler, H.K., Savin, N.E. 2007. Bioassays with Arthropods, 2nd ed. CRC Press.
- Sarli, M., Miró, M.V., Rossner, M.V., Nava, S., Lifschitz, A. 2021. Successive treatments with ivermectin (3.15%) to control the tick *Rhipicephalus (Boophilus) microplus* in cattle: pharmacokinetic and efficacy assessment. Ticks Tick-borne Dis. https://doi.org/10.1016/j.ttbdis.2021.101848
- Savin, N.E., Robertson, J.L., Russell, R.M. 1977. A critical evaluation of bioassay in insecticide research: likelihood ratio tests of dose-mortality regression. Bull. Entomol. Soc. Am. 23: 257–266.
- Torrents, J., Sarli, M., Rossner, M.V., et al. 2020. Resistance of the cattle tick *Rhipicephalus (Boophilus) microplus* to ivermectin in Argentina. Res. Vet. Sci. 132: 332–337.
