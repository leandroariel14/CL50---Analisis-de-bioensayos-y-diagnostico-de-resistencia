# Registro de decisiones

Cada entrada explica una decisión **no obvia**: por qué el código hace algo que, a primera vista,
podría parecer un error. **Antes de "corregir" algo de esta lista, leer su entrada.** Si se cambia
una decisión, no se borra la entrada: se agrega una nueva que la reemplace y se marca la vieja
como "Reemplazada por D-xxx".

Formato: contexto · decisión · alternativa descartada · evidencia · dónde está en el código.

---

## D-001 · La covarianza usa la información OBSERVADA, no la esperada

- **Contexto:** hay dos formas habituales de calcular la matriz de varianzas-covarianzas de un
  ajuste por máxima verosimilitud: inversa de la información esperada (Fisher) o de la observada
  (menos el hessiano).
- **Decisión:** V = inversa de la información observada.
- **Descartada:** información esperada. Da errores estándar y límites que no coinciden con
  el software de referencia a partir del tercer decimal.
- **Evidencia:** ESPECIFICACION §12.1 (ivermectina) coincide en los 6 elementos de V solo con la
  observada. Se descubrió al validar el prototipo web.
- **Código:** `AjustadorIndividual.covarianza`, `ModeloVerosimilitud.evaluar`.
- **Nota:** el algoritmo de búsqueda sí puede usar la esperada (Fisher scoring) cuando la
  observada no es definida positiva; eso no cambia el resultado final.

## D-002 · La corrección por heterogeneidad se aplica siempre que H > 1

- **Contexto:** el manual del software de referencia (p. 9) dice que la corrección se aplica solo si el χ² es
  significativo al 5 %.
- **Decisión:** por defecto, corregir siempre que H = χ²/gl > 1 (opción
  `SI_H_MAYOR_QUE_1`). Las otras reglas quedan como opción avanzada.
- **Descartada:** seguir el manual.
- **Evidencia:** el informe real de fipronil LIT 075 (§12.3) aplica la corrección con p ≈ 0,21;
  solo así coinciden sus límites.
- **Código:** `AnalizadorPoblacion.debeCorregir`.

## D-003 · Errores estándar, t y V se informan SIN H; H solo entra en los límites fiduciales

- **Decisión:** `ResultadoAjuste` guarda V sin multiplicar por H. H (y la t de Student con gl
  grados de libertad) se aplica únicamente en `CalculadorDosisLetal`.
- **Evidencia:** §12.1: EE(b) impreso = 0,200 = √0,0398994 con H = 2,38.
- **Consecuencia:** la advertencia de pendiente no significativa usa t sin H, como el software de referencia.

## D-004 · Probit 9 usa z = 4,000157

- **Contexto:** "probit 9" es la CL 99,9968 %; en teoría z = 4 (probit 9 − 5).
- **Decisión:** constante `NivelLetal.Z_PROBIT_9 = 4.000157`.
- **Evidencia:** con z = 4 las CL P9 del software de referencia no coinciden; con 4,000157 coinciden al último
  dígito en §12.1, §12.2, §12.5 y §12.6. Valor deducido de los informes.
- **En logit** no hay evidencia: se usa la inversa logística de 0,999968 (sin validar).

## D-005 · Límites con g ≥ 0,5 se marcan "no confiables" (el software de referencia no los imprime)

- **Evidencia:** en 6 casos, g = 0,408 se imprime y g = 0,532, 0,786 y 2,058 no.
- **Diferencia con el manual:** el manual dice "g mayor que 0,5"; usamos ≥. Indistinguible en la
  práctica (g = 0,5 exacto no ocurre).
- **Diferencia con el software de referencia:** El software de referencia deja el espacio en blanco; CL50 muestra el motivo.
- **Código:** `Limites.UMBRAL_G_NO_CONFIABLE`.

## D-006 · Control con 0 muertos: no se estima la respuesta natural

- **Decisión:** en modo ESTIMAR, si el control no tuvo muertos, C = 0, 2 parámetros, y el control
  no entra en el χ² (el software de referencia imprime "Not estimating natural response").
- **Evidencia:** ejemplo oficial chor.dat (§12.2): Conflict (30/0) y Viridis (40/0) coinciden
  exactamente solo con esta regla.
- **Nota:** el prototipo web no hacía esto y daba límites incorrectos en ese caso.
- **Código:** `AjustadorIndividual.ajustar`.

## D-007 · Razones de dosis letales: valor crítico 2,0 y sin H

- **Decisión:** IC 95 % de la razón = 10^(log10 razón ± 2,0·EE), con Var(m) por método delta y
  V sin H.
- **Descartadas:** 1,96 (los límites salen ~2 % más angostos); multiplicar por H (no coinciden).
- **Evidencia:** las 8 razones de chor.dat coinciden al tercer decimal solo con 2,0 y sin H,
  aunque Conflict (H = 1,25) y Lambert (H = 1,10) tienen H > 1. El manual escribe 10^(a ± 2σ)
  (IV.I, paso 4).
- **Código:** `ComparadorPoblaciones.VALOR_CRITICO_RAZON`.

## D-008 · Pruebas de igualdad y paralelismo con C fija en su valor individual

- **Decisión:** en los ajustes restringidos, la C de cada población queda fija en la Ĉ_i de su
  ajuste individual; se comparan log-verosimilitudes de las filas de dosis; sin H.
- **Evidencia:** de cinco variantes probadas en la revisión de la especificación, solo esta da
  χ² = 83,29 (igualdad) y 0,60 (paralelismo) de chor.dat. C reestimada da 83,14; C común 81,45;
  sin C 81,17.
- **Código:** `ComparadorPoblaciones.comparar`.

## D-009 · RR "corregida" y con valores publicados: también valor crítico 2,0

- **Contexto:** El software de referencia no calcula la RR contra una referencia con H ni con valores publicados:
  son agregados de CL50 (§9).
- **Decisión:** por coherencia con D-007 se usa 2,0 en todos los IC de RR. Con valores
  publicados, el EE de la referencia se estima como (semiancho mayor del IC en log10)/1,96
  (conservador: los IC de Fieller son asimétricos y suelen incluir H y t).
- **Código:** `DiagnosticoResistencia`.

## D-010 · Clasificación adicional "más susceptible que la referencia"

- **Contexto:** Castro-Janer et al. (2011) clasifican como "resistencia incipiente" toda población
  con CL50 distinta y RR50 < 2, lo que incluiría una RR50 = 0,04.
- **Decisión:** si la CL50 es distinta y RR50 < 1, la clasificación es
  `MAS_SUSCEPTIBLE_QUE_REFERENCIA`, con la sugerencia de revisar la referencia. Ese resultado
  apareció en los cálculos manuales del laboratorio (LIT 015 fipronil, RR50 = 0,035) por usar el
  límite inferior en vez de la CL50.
- **Código:** `Clasificacion`, `DiagnosticoResistencia.clasificar`.

## D-011 · Réplicas separadas por defecto; los controles siempre se suman

- **Decisión:** las filas de igual concentración se analizan por separado (como el software de referencia), salvo
  que el usuario elija "sumadas". Las filas de control (dosis 0) se suman siempre.
- **Pendiente:** el laboratorio debe confirmar el modo por defecto (ESPECIFICACION §16). No hay
  evidencia de qué hace el software de referencia con varias líneas de control.
- **Código:** `PreparadorDatos`.

## D-012 · Criterio de diagnóstico por defecto: no superposición de IC 95 %

- **Decisión:** "estadísticamente distinta" = los IC 95 % de las CL50 (con H y t) no se
  superponen. Es el criterio publicado por el laboratorio (Sarli et al. 2021).
- **Descartada como defecto:** IC de la RR sin H: ignora H y, con los H de 4 a 9 de los
  LIT reales, subestima el error hasta ~3 veces (casi todo sale "distinto").
- **Código:** `Ensayo` (defecto), `CriterioDiagnostico`.

## D-013 · Distribuciones de Apache Commons Statistics

- **Decisión:** normal, t y χ² (y sus inversas) de Commons Statistics, encapsuladas en
  `Distribuciones` (único lugar que la usa).
- **Descartada:** implementación propia (como en el prototipo web): más código que mantener y
  probar.

## D-014 · Java 25 LTS

- **Decisión:** se compila con `release 25` (LTS vigente a diciembre de 2026). Un JDK más nuevo
  sirve para compilar.

## D-015 · Reglas provisorias de advertencias de carga

- **Mortalidad no monótona:** aviso si la mortalidad cae más de 10 puntos porcentuales entre dos
  concentraciones consecutivas.
- **Fuera de escala:** con 4 o más concentraciones, aviso si la razón entre dos consecutivas
  supera 3 veces la mediana de esas razones.
- **Control alto:** 10 % aviso, 20 % aviso fuerte (no hay dato del laboratorio; valores de la
  práctica habitual).
- Todas configurables en `AnalizadorPoblacion.Umbrales`. Revisar con el uso real.

## D-016 · Respuesta natural cuando falta el control

- **ESTIMAR sin control:** se estima C con las dosis solo si hay al menos 4 (3 parámetros + 1 gl);
  si no, C = 0 con aviso. [A VERIFICAR contra el software de referencia: observado en una prueba manual, sin caso
  en la validación.]
- **FIJA_CONTROL sin control:** C = 0 con aviso.
- **C estimada < 1e-6:** se reajusta con C = 0.

---

Las entradas siguientes salen de la revisión del motor (diciembre 2026). Ninguna cambia los
resultados de los casos de validación del software de referencia.

## D-017 · Si el ajuste con C no converge y hay control con muertos, es un error

- **Antes:** "no converge" se trataba igual que "C convergió a 0": se reajustaba con C = 0 y
  se avisaba "la mortalidad natural estimada resultó 0". Era falso y daba una pendiente
  equivocada sin error.
- **Ahora:** con control con muertos se informa `SEPARACION` (si, descontada la mortalidad del
  control, los datos quedan separados) o `NO_CONVERGE`. Sin control, se reajusta con C = 0 y
  aviso `C_NO_ESTIMABLE`.
- **Código:** `AjustadorIndividual.ajustar`.

## D-018 · El límite de pendiente para detectar separación se mide en la escala de los datos

- **Decisión:** se considera que el ajuste diverge si b·(x máx − x mín) > 1000, no si b > 1000.
- **Motivo:** sin log10, la pendiente depende de la unidad (dosis 0,0001–0,0005 dan b ≈ 10⁴ con
  datos normales). Con log10 el rango de x suele ser ~1, así que prácticamente no cambia nada.
- **Código:** `AjustadorIndividual.PENDIENTE_ESCALADA_MAXIMA`.

## D-019 · El criterio de no superposición solo usa límites confiables (g < 0,5)

- **Decisión:** si los límites 95 % de la CL50 (de la población o de la referencia) no son
  confiables, el criterio de no superposición no decide y la clasificación queda
  `INDETERMINADA` (si es el criterio elegido). Los otros criterios se informan igual.
- **Motivo:** El software de referencia no imprime esos límites (D-005); clasificar con ellos sería dar por
  buena una estimación que la propia app declara no confiable.
- **Código:** `DiagnosticoResistencia.limites95`.

## D-020 · Valores publicados de la referencia: validados

- Se exige 0 < inferior ≤ CL ≤ superior (CL50 y, si se carga, CL99 con sus dos límites). Si no,
  error `REFERENCIA_INVALIDA` y no hay diagnóstico.
- Unidad o producto de la referencia distintos de los del ensayo → `REFERENCIA_INCOMPATIBLE`
  (§9.2). Se compara sin distinguir mayúsculas y solo si ambos están cargados.

## D-021 · Pendiente: máximos locales con C estimada y datos pobres

- Con control + 3 dosis pueden existir dos máximos de la verosimilitud (p. ej. C = 0,15 y
  C = 0,30). El motor devuelve el que encuentra desde el arranque habitual. No hay evidencia de
  cuál elegiría el software de referencia. Frecuencia en simulación: ~3 cada 10 000 ensayos. **Sin resolver**:
  candidato a un segundo arranque si aparece en datos reales.

## D-022 · Fuentes del informe PDF

- El PDF usa, en este orden: fuentes incluidas en el programa (si se agregan en
  `src/main/resources/ar/gob/inta/cl50/fuentes/normal.ttf` y `negrita.ttf`), Arial o DejaVu Sans
  del sistema, y como último recurso Helvetica (sin acentos especiales: se reemplazan χ, ±, etc.).
- Por ahora no se incluye ninguna fuente: en Windows siempre está Arial. **Por qué:** las fuentes
  incrustadas hacen que el PDF se vea igual en cualquier computadora; sin incrustar, un símbolo
  como "χ²" podría no aparecer.

## D-023 · Autoguardado y carpeta de datos

- Cada 2 minutos, si hay cambios, el ensayo se guarda en `%APPDATA%\CL50\autoguardado.cl50`
  (en macOS/Linux, la carpeta equivalente). Al cerrar bien el programa se borra; si al abrir
  existe, se ofrece recuperarlo. La biblioteca de referencias vive en `%APPDATA%\CL50\referencias`.
- **Por qué:** un corte de luz no debe hacer perder un ensayo cargado a mano (§4.4).

## D-024 · La tabla se maneja como Excel

- Tipear sobre una celda empieza a editarla; Tab avanza a la derecha; Enter baja y, si la fila se
  cargó con Tab, vuelve a la columna donde se empezó (como Excel). F2 edita sin borrar.
- Una fila con un error (p. ej. muertos > n) queda marcada en rojo y **no entra en el análisis**;
  una fila incompleta se avisa en amarillo. Al guardar se avisa qué filas se pierden.
- **Por qué:** los laboratoristas cargan los datos desde planillas; cualquier otra forma de
  navegar genera errores de tipeo.

## D-025 · Las filas a medio cargar se guardan (borrador)

- Si una población tiene filas incompletas, con error o solo con observación, el `.cl50` guarda
  además la tabla tal como se tipeó (`borrador`). Al abrir se recupera exactamente esa tabla.
  El análisis usa solo las filas válidas (`grupos`); el borrador no entra en la huella.
- **Por qué:** "Duplicar ensayo" deja una plantilla con solo concentraciones; guardarla para
  completarla otro día no puede vaciar el archivo (revisión de la fase 3, I1). Lo mismo para el
  autoguardado tras un corte de luz.

## D-026 · Sin informe si hay filas que no entran en el análisis

- El PDF y el Excel (en la ventana y en la línea de comandos) no se generan si hay filas con
  error o incompletas, nombres de población vacíos o repetidos, o faltan título, producto o
  unidad. Se explica qué corregir.
- Antes de guardar o informar se confirma la celda que se está escribiendo y se recalcula en el
  acto; el PDF sale de la misma copia de resultados que se mostró en la revisión.
- **Por qué:** el defecto principal del software de referencia era perder una dosis sin avisar. Un informe que
  omite una fila tipeada es justamente eso (§8.1; revisión de la fase 3, G1 y G2).

## D-027 · Referencia con solo la CL50: clasificación por RR50, como el laboratorio

- El laboratorio tiene de INTA A26 solo la CL50 (6,7 ppm ivermectina; 0,342 fipronil), sin IC
  ni datos crudos. Antes la app exigía el IC y no se podía usar.
- Ahora los límites del IC son opcionales (van los dos o ninguno). Sin ellos se calcula la RR50
  (siempre con la CL50 estimada de la población) y se clasifica **como lo hace hoy el
  laboratorio**, por el umbral: RR50 ≥ 2 → resistente; RR50 < 2 → "RR50 menor que 2
  (susceptible o resistencia incipiente)". Pantalla e informe aclaran que se clasificó solo por
  la RR50 porque de la referencia solo se cargó la CL50.
- Decisión del laboratorio (11/12/2026), por pedido explícito. Reparo técnico pendiente de
  documentar aparte: Castro-Janer et al. (2011) exige primero que la CL50 sea estadísticamente
  distinta de la referencia, y sin el IC de la referencia eso no se puede decir; por eso con
  RR50 < 2 la app no elige entre susceptible e incipiente.
- La referencia de la biblioteca se puede corregir (botón Editar) si el valor estaba mal.

## D-028 · El producto se elige de una lista cerrada

**Problema.** El producto se escribía a mano. Un error de tipeo ("ivernectina") hacía que el
ensayo no se pudiera comparar con la referencia ("Ivermectina"), y el aviso no explicaba por qué.

**Decisión.** El producto se elige de una lista única para toda la aplicación (ensayo y
referencia). Uno nuevo se agrega con "Agregar producto…"; si se parece a uno existente (a lo sumo
2 letras de diferencia, sin contar mayúsculas ni acentos) se pregunta si es el mismo. La lista
se guarda en las preferencias del usuario y suma los productos de la biblioteca de referencias.

**Lo que NO se hace.** No se aceptan nombres parecidos como iguales por su cuenta: mezclar
productos es justamente lo que el control de compatibilidad evita. Un ensayo viejo con el
producto mal escrito lo muestra tal cual y Resultados ofrece corregirlo con un botón. La lista
vieja de "productos usados" no se arrastra, porque podía tener errores de tipeo.

**Corregir la lista.** "Corregir o quitar productos…" permite corregir un nombre (se aplica al
ensayo abierto, a la copia de su referencia y a las referencias de la biblioteca; si el nombre
correcto ya existe, se unen) y quitar uno que nadie use. El umbral del aviso no se sube: productos
reales distintos (Ivermectina, Doramectina, Abamectina) están a 3-4 letras entre sí, igual que
un error grande como "Ivecmetrinaa"; ninguna regla automática los separa.
