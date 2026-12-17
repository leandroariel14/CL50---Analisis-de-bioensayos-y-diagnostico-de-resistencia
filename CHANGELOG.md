# Cambios

Formato: [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/). Versiones:
[SemVer](https://semver.org/lang/es/).

## [Sin publicar]

### Agregado (pedidos del usuario, fase 3)
- La ventana se adapta a la pantalla: en una notebook se abre maximizada (antes quedaba más
  grande que la pantalla, con la barra de título fuera de la vista y sin poder arrastrarla), y
  ningún diálogo se abre fuera de la pantalla.
- Versión portátil para Windows (ZIP con CL50.exe y Java incluido; `empaquetado/armar-portable.ps1`)
  e ícono propio del programa.
- Manual de uso (`docs/MANUAL_USUARIO.md` y PDF) con capturas.
- Botones a la vista bajo el menú: Nuevo, Abrir, Guardar, **Generar informe PDF**, Exportar a
  Excel y Guardar gráfico como imagen (con ayuda al pasar el mouse).
- La cepa de referencia se puede cargar con **solo la CL50** (sin intervalo), y corregir después:
  se calcula la RR50 y se clasifica como el laboratorio, por el umbral RR50 ≥ 2 (D-027).
- Pegar texto con columnas separadas por espacios (como "4.0   305 14"), además de lo copiado de
  Excel.
- **Producto de una lista cerrada** (ensayo y referencia): se elige, no se escribe; los nuevos se
  agregan una vez con "Agregar producto…", con aviso si el nombre se parece a uno existente
  (D-028). Si un ensayo viejo tiene el producto mal escrito, Resultados ofrece corregirlo. La
  referencia muestra su producto y su unidad.
  "Corregir o quitar productos…" para arreglar un nombre mal escrito en la lista (se corrige
  también en el ensayo abierto y en la biblioteca) o quitar uno que nadie use.
  Corregido: elegir "Agregar producto…" con el mouse daba "Ocurrió un error inesperado".
- "Vaciar la tabla" en el menú del clic derecho; Ctrl+A y Supr también la borran entera (se
  puede deshacer con Ctrl+Z).

### Corregido (tercera vuelta de revisión)
- Informe PDF: las secciones se numeran sin saltos cuando alguna no corresponde; "Población:
  Población 1" en vez de "Población Población 1"; la tabla de diagnóstico no muestra columnas
  vacías si la referencia solo tiene la CL50, y "Métodos" explica que se clasificó por la RR50.
- Lo tipeado en una celda sin confirmar ya no termina en otra fila al desplazar, ordenar,
  eliminar o insertar filas; "deshacer" vuelve al estado completo anterior.
- Escape descarta siempre lo que se estaba escribiendo.
- Un respaldo automático que no se puede leer se aparta (".ilegible") en vez de ofrecerse en
  cada arranque.
- Las pruebas automáticas devuelven el portapapeles como estaba.

### Corregido (revisión de la fase 3)
- El informe PDF/Excel ya no se genera con filas que no entran en el análisis (D-026), ni con
  datos viejos: antes de guardar o informar se confirma la celda en edición y se recalcula.
- Las filas a medio cargar se guardan en el archivo y se recuperan al abrir (D-025).
- Las concentraciones chicas (0,000058) ya no se muestran redondeadas a 0; la tabla de datos
  del informe muestra lo tipeado.
- "1.234" se rechaza por ambiguo (¿1,234 o 1234?), como pide la especificación.
- En ensayos de dosis los textos dicen DL; probit 9 se nombra "99,9968 % (probit 9)".
- El Excel incluye una hoja con advertencias, parámetros, pruebas y razones.
- Nombres de población vacíos o repetidos se avisan.
- Un autoguardado por ventana; la recuperación conserva el nombre del archivo original.
- La biblioteca de referencias pregunta antes de reemplazar una con el mismo nombre.
- La tabla ya no pierde ni desvía teclas a ninguna velocidad: el recálculo ya no redibuja la
  tabla mientras se escribe (antes "361" podía quedar "61" sin aviso), Tab nunca salta a otro
  control y hacer clic en otra celda guarda lo escrito (solo Escape descarta). Prueba fija con
  tecleo simulado (`TecleoTest`).
- Recuperar un respaldo dañado ya no deja la ventana apuntando al archivo original; un doble
  clic en un `.cl50` no pisa lo recién recuperado.
- Nuevo, Abrir y Duplicar tienen en cuenta lo que se está escribiendo en una celda.
- Doble clic en un `.cl50` abre la ventana con ese ensayo.

### Agregado (fase 3: interfaz)
- Ventana principal: datos generales, tabla tipo Excel por población (tipeo directo, Tab/Enter,
  pegar desde Excel, deshacer, ordenar), resultados que se recalculan solos mientras se escribe,
  resumen en lenguaje claro, advertencias agrupadas, gráfico dosis-respuesta.
- Cepa de referencia con biblioteca (datos crudos o valores publicados).
- Opciones avanzadas (modelo, log10, mortalidad natural, heterogeneidad, réplicas, CL, criterio).
- Informe PDF (con revisión de datos previa), exportación a Excel y gráfico PNG.
- Guardar/abrir `.cl50`, recientes, duplicar ensayo, autoguardado y recuperación (D-023).
- Sin argumentos el jar abre la ventana; con argumentos, línea de comandos (`pdf`, `excel`).

### Agregado
- Motor de cálculo completo: probit y logit por máxima verosimilitud, respuesta natural
  (estimar, fija en el control, ninguna), bondad de ajuste, heterogeneidad, CL con límites de
  Fieller, pruebas de igualdad y paralelismo, razones de CL y diagnóstico de resistencia
  (Castro-Janer et al. 2011).
- Validación automática contra 8 casos del software de referencia (318 comparaciones, todas coinciden).
- Advertencias de datos y de ajuste en español.
- Archivo de ensayo `.cl50` (JSON) con escritura atómica y huella de los datos.
- Modo línea de comandos (`analizar`, `ejemplo`, `version`) con informe en texto.
- Documentación: METODOS.md, DECISIONES.md, README, CONTRIBUIR.

### Corregido (revisión del motor)
- Probabilidades extremas ya no producen "matriz singular" ni χ² = NaN.
- Un ajuste que no converge con control con muertos ya no se informa como "C = 0" (D-017).
- Sin log10, la detección de separación ya no depende de la unidad (D-018).
- El diagnóstico de resistencia no usa límites no confiables (D-019) y valida los valores
  publicados y la unidad/producto de la referencia (D-020).
- La comparación de poblaciones prueba un segundo arranque si el primero falla; las razones de
  CL se informan aunque fallen las pruebas de igualdad/paralelismo.
- El archivo `.cl50` rechaza decimales en n o muertos, versiones futuras y archivos vacíos con
  un mensaje en español.

### Agregado
- 16 pruebas nuevas: derivadas contra diferencias finitas, invariancia de unidad, prueba con
  3000 ensayos aleatorios, persistencia y línea de comandos.

