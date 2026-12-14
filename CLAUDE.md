# CL50 — contexto para asistentes

**CL50 — Análisis de bioensayos y diagnóstico de resistencia.** App de escritorio en Java
(JavaFX) que reemplaza al software de referencia para el Laboratorio de Bioensayos y Garrapatas del INTA
(bioensayos LIT de garrapatas con ivermectina y fipronil).

**La fuente de verdad es [ESPECIFICACION.md](ESPECIFICACION.md).** Leerla antes de cambiar algo.

## Reglas que no se negocian

- **Todo en español:** interfaz, informes, documentación, comentarios y Javadoc.
- **Los números deben coincidir con el software de referencia.** Las pruebas de `ESPECIFICACION.md §12` son
  obligatorias; no se entrega nada con pruebas en rojo. No "corregir" las particularidades del
  software de referencia listadas en §7 (información observada, H > 1 siempre, z = 4,000157 en probit 9,
  g ≥ 0,5 oculta límites, valor crítico 2,0 en razones sin H, control con 0 muertos no estima C,
  EE informados sin H, pruebas LR con C fija en el valor individual).
  Cada una tiene su entrada en `docs/DECISIONES.md`.
- **El motor de cálculo no depende de la interfaz** (paquete `motor` sin JavaFX, archivos ni PDF).
- Comentarios que explican el **porqué** y citan la sección de la especificación.
- Textos de pantalla en `textos.properties`, nunca en el código.
- Nada de archivos de texto que el usuario deba formatear; **no importar archivos del software de referencia**;
  sin login; sin protocolos/series de concentraciones precargadas (el usuario carga y verifica).
- RR = CL población / CL referencia, **siempre con las CL estimadas, nunca con los límites**.

## Cómo compilar y probar

`mvnw.cmd verify` (Windows) o `./mvnw verify`: compila, corre las pruebas (validación contra
el software de referencia incluida) y arma el jar. Ver README.md, docs/METODOS.md y docs/DECISIONES.md.

Estado: fases 1 y 2 hechas y revisadas. Fase 3 (interfaz JavaFX, PDF, Excel) implementada; falta
la prueba con los laboratoristas — ver ESPECIFICACION §14. Herramientas para revisar la ventana
sin manejarla a mano (capturas en PNG): `src/test/java/.../ui/CapturaVentana`, `PruebaTecleo`,
`CapturaDialogos`, `CapturaOpciones`.

## Archivos de referencia (carpeta padre `../`, NO van al repositorio)

Son material privado del laboratorio; no se suben a GitHub.

- `Probit Bioensayo(1).html`: prototipo web con el motor validado (JavaScript). Referencia de
  cálculo, no de interfaz. Ojo: no aplica la regla "control con 0 muertos → no estimar C".
- manual del software de referencia (PDF) (ejemplo chor.dat en apéndices B–D).
- `LIT 021-23.data.txt`: archivo de datos real del software de referencia.
- `CONICET_Digital_…pdf`: Sarli et al. 2021 (criterio de resistencia, uso del software de referencia).
- `Calculo RR50 LITs.docx`, `Resultados RR50 Fipronil.docx`: cálculos manuales actuales (con el
  error de usar el límite inferior).
- Capturas de WhatsApp: comparaciones entre el software de referencia y la página web.

## Forma de trabajo acordada

Opus escribe (código, documentos); Fable revisa en los puntos clave (especificación, motor,
revisión final). Ver plan en `ESPECIFICACION.md §14`.

El usuario no es programador: explicar en español claro, sin jerga innecesaria.
