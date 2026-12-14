---
title: "CL50 — Manual de uso"
subtitle: "Análisis de bioensayos y diagnóstico de resistencia · Laboratorio de Bioensayos y Garrapatas, INTA"
lang: es
---

# Para qué sirve

CL50 es el programa del laboratorio para analizar bioensayos. Usted carga los datos del bioensayo y el programa calcula solo:
la **CL50** (y la CL90 y la CL99) con sus intervalos de confianza, el gráfico, y la **RR50**
frente a la cepa de referencia.

Los números son **los mismos que daba el software de referencia** que usaba el laboratorio:
se comprobó con informes reales.

No hace falta preparar archivos de texto ni respetar formatos raros: se escribe en una tabla,
como en Excel.

# Lo más importante en una página

1. Abrir el programa. Aparece una pantalla con un **ensayo nuevo, vacío**.
2. Completar **Título** y **Producto** (los que tienen asterisco **\*** son obligatorios).
3. Cargar la tabla: **la primera fila es el control** (concentración 0). Una fila por
   concentración: concentración, n (expuestos) y muertos.
4. Los resultados aparecen **solos a la derecha**, mientras escribe. No hay botón "calcular".
5. Si hay referencia, elegirla abajo, en **Cepa de referencia**.
6. Tocar **Generar informe PDF** (el botón azul de arriba).
7. Tocar **Guardar** para poder abrir el ensayo otro día.

# 1. Abrir el programa

El programa viene en un archivo **CL50-…-windows-portable.zip**. No hace falta instalar Java
ni ninguna otra cosa: todo viene adentro.

1. **Copie el ZIP a su computadora** (Escritorio o Documentos). Si le llegó por OneDrive,
   primero descárguelo; no lo abra desde la nube.
2. Clic derecho sobre el ZIP → **Extraer todo…** → **Extraer**. Queda una carpeta **CL50**.
3. Entre a la carpeta y haga **doble clic en CL50.exe**.
4. La primera vez Windows puede decir **"Windows protegió su PC"**. Toque **Más información** y
   después **Ejecutar de todas formas**. Aparece porque esta versión de prueba todavía no tiene
   firma digital.

Para tenerlo a mano: clic derecho sobre **CL50.exe** → *Enviar a* → *Escritorio (crear acceso
directo)*.

> Es una **versión de prueba**. Anote lo que le resulte confuso, lo que falle o lo que falte, y
> páseselo a quien le envió el programa. Una captura de pantalla ayuda mucho.

Al abrirlo se ve esta pantalla:

![Pantalla al abrir el programa](manual/img/01-ventana-vacia.png)

- **Arriba**, los botones de uso diario: *Nuevo ensayo*, *Abrir*, *Guardar*, y a la derecha
  **Generar informe PDF**, *Exportar a Excel* y *Guardar gráfico como imagen*. Si deja el
  mouse quieto sobre un botón, aparece una ayuda de qué hace.
- **A la izquierda**, lo que usted carga: datos generales, la tabla y la referencia.
- **A la derecha**, los resultados. Al principio muestra los ensayos abiertos hace poco: un
  clic los vuelve a abrir.

# 2. Cargar un ensayo, paso a paso

## 2.1 Datos generales

- **Título del ensayo \***: por ejemplo "LIT 023 – Ivermectina".
- **Producto \***: se elige de la lista; no se escribe. Si el producto no está, elegir
  **+ Agregar producto…** al final de la lista y escribirlo **una sola vez**, revisando bien la
  ortografía: desde ahí queda en la lista para todos los ensayos y referencias. Si el nombre
  nuevo se parece mucho a uno que ya está (por ejemplo *Ivernectina* e *Ivermectina*), el
  programa pregunta si es el mismo. Así se evita que un error de tipeo impida comparar el
  ensayo con la referencia.
- **Si un producto quedó mal escrito en la lista** (por ejemplo *Ivecmetrinaa*), elegir
  **Corregir o quitar productos…** al final de la lista. Ahí se puede:
  - **Corregir el nombre…**: escribir el nombre correcto. Se corrige también en el ensayo
    abierto y en las referencias de la biblioteca. Si el nombre correcto ya estaba en la lista
    (por ejemplo *Ivermectina*), el programa ofrece unir los dos.
  - **Quitar de la lista**: solo si ningún ensayo abierto ni referencia lo usa.

  El aviso de nombre parecido salta con errores chicos (una o dos letras). Con errores grandes
  no puede, porque hay productos distintos con nombres muy parecidos (Ivermectina, Doramectina,
  Abamectina); por eso existe esta opción para corregir.
- **Unidad**: ppm, µg/ml, etc.
- **Tipo de magnitud**: *Concentración (CL)* para los LIT. Si es dosis, elegir *Dosis (DL)* y
  el programa dirá DL50 en vez de CL50.
- **Fecha del ensayo**.
- **Más datos (opcionales)**: investigador/a, origen de la población, observaciones, y los
  campos que quiera agregar (especie, método…). Todo eso sale en el informe.

## 2.2 La tabla de datos

![Ensayo cargado: a la izquierda los datos, a la derecha los resultados](manual/img/02-ventana-con-datos.png)

Cómo se carga:

- **Primera fila = control** (concentración **0**). Queda pintada de verde claro.
- Una fila por concentración: **Concentración**, **n** (larvas expuestas) y **Muertos**.
  La columna **% mort.** la calcula el programa.
- **Observación** es libre (por ejemplo "tubo volcado"). No se usa en el cálculo.
- Escriba directamente sobre la celda. **Enter** o **Tab** pasan a la siguiente.
- Los decimales van con **coma** (5,8). Si escribe con punto (5.8) también lo entiende.
- No hace falta ordenar las filas. Si quiere, clic derecho → *Ordenar por concentración*.

**Pegar en vez de escribir.** Si los datos están en Excel, selecciónelos allá, copie
(**Ctrl+C**), haga clic en la primera celda de la tabla y pegue (**Ctrl+V**). También se puede
pegar texto con los números separados por espacios, por ejemplo:

```
0     63   4
4.0   305 14
5.8   223 20
```

**Corregir errores.**

- Para borrar algunas celdas: selecciónelas y apriete **Supr**.
- Para **borrar toda la tabla**: **Ctrl+A** y después **Supr**, o clic derecho → *Vaciar la
  tabla*.
- **Ctrl+Z** deshace el último cambio (también un borrado completo).
- Clic derecho sobre la tabla: insertar fila, eliminar filas, ordenar, deshacer.

## 2.3 Si algo está mal cargado

El programa avisa de dos maneras:

![Celdas en rojo y avisos en amarillo](manual/img/04-errores.png)

- **Celda roja**: el valor no sirve (una letra en vez de un número, más muertos que
  expuestos…). Esa fila **no entra en el cálculo** hasta que la corrija. Con el mouse sobre la
  celda aparece qué pasa.
- **Recuadro amarillo a la derecha**: lista las filas con problemas y otras cosas para
  revisar (ver la sección 6).

Con filas en rojo el programa **no deja sacar el informe**, para que nunca salga un informe
con datos que no se usaron. Avisa cuál es la fila.

## 2.4 Réplicas

Si hizo réplicas de una misma concentración, cargue **una fila por réplica** con la misma
concentración. Por defecto se analizan **por separado, como en el software de referencia** (se puede cambiar en
*Opciones avanzadas → Réplicas*).

## 2.5 Varias poblaciones en el mismo ensayo

Para analizar varios LIT juntos (por ejemplo LIT 021 y LIT 023):

- Botón **+ Agregar población**. Aparece una pestaña nueva con su propia tabla.
- Cambie el **Nombre** de cada una (LIT 021, LIT 023…). No puede haber dos con el mismo nombre.
- **Duplicar** copia la población con sus datos (útil si comparten concentraciones).
- Con dos o más poblaciones, el programa también las **compara entre sí** (pruebas de igualdad
  y de paralelismo, y razones de CL50). La primera pestaña es la base de las comparaciones.

# 3. Leer los resultados

La parte derecha se actualiza sola. De arriba hacia abajo:

1. **Resumen** (recuadros celestes), en palabras. Por ejemplo: *"La CL50 de la población LIT
   023 es 15,018 ppm (IC 95 %: 12,753 – 17,556)"*.
2. **Avisos** (recuadros amarillos y grises): qué revisar. Ver la sección 6.
3. **CL y límites fiduciales**: la CL50, CL90 y CL99 con sus intervalos al 90, 95 y 99 %.
4. **Gráfico** de mortalidad contra concentración, con la recta ajustada.
5. **Diagnóstico de resistencia**, si eligió una referencia.
6. **Comparación entre poblaciones**, si hay más de una.
7. Más abajo, plegados, los **detalles técnicos** (parámetros, residuos) para quien los
   necesite.

> **Atención: la CL50 es el valor del medio, no el límite inferior.** En *"15,018 (IC 95 %:
> 12,753 – 17,556)"* la CL50 es **15,018**. Los otros dos números son el intervalo.

# 4. Cepa de referencia y RR50

Para calcular la RR50 hace falta la cepa susceptible de referencia (por ejemplo, INTA A26).
Está abajo a la izquierda, en **Cepa de referencia**:

- **Elegir de la biblioteca…**: usar una referencia ya cargada antes.
- **Nueva…**: cargar una referencia por primera vez.
- **Editar…**: **corregir** la referencia (por ejemplo, si el valor estaba mal escrito).
- **Quitar**: sacar la referencia de este ensayo.

![Cargar o corregir la cepa de referencia](manual/img/05-referencia.png)

Hay dos formas de cargarla:

- **Datos crudos**: se cargan concentraciones, n y muertos de la referencia, como una
  población más. Es la forma más completa.
- **Valores cargados a mano**: se escribe la **CL50** de la referencia. Si se conoce su
  intervalo de confianza 95 %, se escriben también los dos límites; si no, se dejan vacíos.

El valor de la referencia **no está fijo en el programa**: lo escribe el laboratorio, queda
guardado en la biblioteca (si deja marcada la casilla *Guardar también en la biblioteca*) y se
puede corregir cuando haga falta con **Editar…**. La referencia tiene que tener el mismo
producto y la misma unidad que el ensayo; el producto se elige de la misma lista, y junto al
nombre de la referencia se ve su producto y su unidad. Si un ensayo guardado antes tiene el
producto mal escrito, en Resultados aparece **¿Es el mismo producto?** con un botón para
corregirlo.

**Cómo clasifica.** La cuenta es siempre **RR50 = CL50 de la población / CL50 de la
referencia**, y el programa la muestra escrita (por ejemplo *15,018 / 6,700 = 2,24*).

- Si la referencia tiene **solo la CL50**, se clasifica como hasta ahora en el laboratorio:
  **RR50 de 2 o más → resistente**; **RR50 menor que 2 → "susceptible o resistencia
  incipiente"** (sin el intervalo de la referencia no se pueden separar esos dos casos).
- Si la referencia tiene **intervalo o datos crudos**, se usa el criterio completo de
  Castro-Janer et al. (2011): primero se ve si la CL50 de la población es estadísticamente
  distinta de la de referencia, y después se mira la RR50.

# 5. Informe, Excel y guardar

- **Generar informe PDF**: arma el informe para imprimir o enviar. Si falta algo (título,
  producto, una fila en rojo, dos poblaciones con el mismo nombre), el programa dice qué es.
- **Exportar a Excel**: los mismos resultados en una planilla, con una hoja de avisos.
- **Guardar gráfico como imagen**: el gráfico solo, para una presentación.
- **Guardar** (Ctrl+S): guarda el ensayo en un archivo `.cl50`. Con **Abrir** se recupera tal
  cual, incluso con filas a medio cargar.

Así se ve la primera página del informe:

![Primera página del informe PDF](manual/img/07-informe-p1.png)

**Si se corta la luz o se cierra el programa sin guardar:** el programa hace una copia de
respaldo sola cada 2 minutos. Al volver a abrirlo, pregunta si quiere recuperar el
trabajo.

# 6. Qué significa cada aviso

**Recuadro amarillo = revisar. Recuadro gris = para su información.**

| Aviso | Qué significa | Qué hacer |
|---|---|---|
| *Los datos no se ajustan bien al modelo* | Los puntos se apartan mucho de la recta. | Mire el gráfico. Suele deberse a una fila mal cargada o a un ensayo con problemas. |
| *La fila de concentración X se aparta del modelo* | Esa fila en particular está lejos de lo esperado. | Revise que n y muertos estén bien copiados. |
| *Hay heterogeneidad: los intervalos se ampliaron* | Los datos varían más de lo esperable; el programa lo compensa (igual que el software de referencia). | Nada; es informativo. |
| *Los límites al 99 % no son confiables* | La estimación es muy imprecisa a ese nivel. El software de referencia tampoco los informa. | Informe con el 95 %. |
| *La CL99 está fuera del rango ensayado: es una extrapolación* | Ninguna concentración llegó tan alto; el valor sale de prolongar la recta. | Tomarlo con cautela. |
| *Mortalidad del control alta / muy alta* | El control murió más de lo normal. Con más de 20 % muchas guías invalidan el ensayo. | Revise el ensayo. |
| *El control no tuvo muertos: la mortalidad natural se fijó en 0* | Igual que el software de referencia. | Nada. |
| *La mortalidad baja de la concentración X a la Y* | A más producto murieron menos. | Verifique la carga. |
| *¿Es correcta la concentración X?* | Parece fuera de escala (¿una coma corrida?). | Verifique el número. |
| *No hay una relación dosis-respuesta clara* | La mortalidad casi no cambia con la concentración. | **No informe esas CL.** |
| *¿Es con punto de miles?* | Escribió algo como 1.234: ¿mil doscientos o uno coma dos? | Escriba 1234 o 1,234. |
| *Fila incompleta* | Falta concentración, n o muertos. | Complétela o bórrela. |

Errores que impiden calcular una población (aparecen en el resumen):

- **Hacen falta al menos 2 concentraciones distintas** además del control.
- **Ninguna concentración produjo mortalidad**, o **todas tienen 100 %**: no se puede trazar
  la curva. Hacen falta concentraciones intermedias.
- **El control tiene 100 % de mortalidad**: el ensayo no es válido.

# 7. Opciones avanzadas

Están abajo a la izquierda, plegadas. **Vienen configuradas igual que el software de referencia**: no hace
falta tocarlas. Si se cambió algo por error, el botón **Volver a los valores por defecto** lo arregla.

![Opciones avanzadas (abiertas)](manual/img/06-opciones.png)

Lo que más se puede llegar a usar: en **CL a calcular** se marcan otras CL (CL10, CL90,
probit 9) o se escriben otros porcentajes.

# 8. Preguntas frecuentes

**¿Tengo que apretar algún botón para calcular?** No. Calcula solo mientras escribe.

**Cargué todo mal, ¿borro fila por fila?** No: **Ctrl+A** y **Supr** borran toda la tabla.
Si se arrepiente, **Ctrl+Z**.

**¿Puedo abrir los archivos de datos del programa anterior?** No. Se copian los números a la
tabla (se puede pegar el texto con los números separados por espacios, tal como está en esos
archivos).

**El botón "Generar informe PDF" no hace el informe.** Lea el mensaje: dice qué falta (por
ejemplo, el producto o una fila en rojo).

**¿Dónde quedó la referencia que cargué?** En la biblioteca: **Elegir de la biblioteca…**.

**La referencia tenía un valor equivocado.** **Editar…**, corregir el número, **Aceptar**. Si
estaba en la biblioteca, el programa pregunta si reemplaza la anterior.

**¿Los resultados son iguales a los del software que usábamos antes?** Sí, con los mismos datos y las opciones por
defecto.
