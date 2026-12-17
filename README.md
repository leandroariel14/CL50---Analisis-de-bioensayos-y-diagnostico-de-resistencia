# CL50 — Análisis de bioensayos y diagnóstico de resistencia

Aplicación de escritorio para analizar bioensayos dosis-respuesta (probit/logit) y diagnosticar
resistencia a acaricidas e insecticidas. Sus resultados se
verificaron contra los informes del software de referencia que usaba el laboratorio.

Desarrollada para el Laboratorio de Bioensayos y Garrapatas del INTA.

> **Estado:** versión 0.1 en desarrollo. El motor de cálculo está completo y validado; la
> interfaz gráfica, el informe PDF y los instaladores están en preparación
> (ver [ESPECIFICACION.md §14](ESPECIFICACION.md)).

## Qué calcula

- CL50, CL90, CL99, probit 9 o cualquier porcentaje, con límites fiduciales al 90, 95 y 99 %.
- Respuesta natural (mortalidad del control) estimada, fija o nula.
- Bondad de ajuste χ², heterogeneidad y residuos.
- Comparación de poblaciones: pruebas de igualdad y paralelismo, razones de CL.
- Diagnóstico de resistencia (RR50, RR99) frente a una cepa de referencia, con el criterio de
  Castro-Janer et al. (2011).

Cómo se calcula cada cosa: [docs/METODOS.md](docs/METODOS.md).

## Versión portátil para Windows

`powershell -ExecutionPolicy Bypass -File empaquetado\armar-portable.ps1` arma
`target/CL50-<versión>-windows-portable.zip`: una carpeta con `CL50.exe`, Java incluido, el
manual y un LEEME. Se descomprime y se abre con doble clic. El instalador `.msi` queda para la
fase 4 (necesita WiX).

## Para desarrolladores

Solo hace falta un **JDK 25 o más nuevo**. Maven se descarga solo (Maven Wrapper).

```
mvnw.cmd verify          (Windows)
./mvnw verify            (macOS / Linux)
```

Esto compila, corre todas las pruebas (incluida la validación contra el software de referencia) y arma
`target/cl50-<versión>.jar`.

Abrir el programa (ventana):

```
java -jar target/cl50-0.1.0-SNAPSHOT.jar
```

Modo línea de comandos (con argumentos):

```
java -jar target/cl50-0.1.0-SNAPSHOT.jar ejemplo ejemplo.cl50
java -jar target/cl50-0.1.0-SNAPSHOT.jar analizar ejemplo.cl50
java -jar target/cl50-0.1.0-SNAPSHOT.jar pdf ejemplo.cl50 informe.pdf
java -jar target/cl50-0.1.0-SNAPSHOT.jar excel ejemplo.cl50 datos.xlsx
```

## Documentación

| Documento | Para quién |
|---|---|
| [docs/MANUAL_USUARIO.md](docs/MANUAL_USUARIO.md) (+ PDF) | Laboratoristas: cómo usar el programa paso a paso |
| [ESPECIFICACION.md](ESPECIFICACION.md) | Fuente de verdad: qué hace la app y por qué |
| [docs/METODOS.md](docs/METODOS.md) (+ PDF) | Cómo calcula el programa: resumen en palabras simples, cómo comprobar las cuentas, fórmulas, referencias y dónde está cada una en el código |
| [docs/DECISIONES.md](docs/DECISIONES.md) | Por qué el código hace cosas que parecen errores. **Leer antes de "corregir" un cálculo** |
| [CONTRIBUIR.md](CONTRIBUIR.md) | Reglas para modificar el código |
| [CHANGELOG.md](CHANGELOG.md) | Cambios por versión |
| `src/test/resources/casos/LEEME.md` | Cómo agregar un caso de validación |

## Estructura del código

```
ar.gob.inta.cl50
 ├─ datos         Entidades de entrada (Ensayo, Poblacion, Grupo, opciones)
 ├─ motor         Cálculo puro, sin interfaz ni archivos
 │   ├─ distribuciones  normal, t, χ²
 │   ├─ modelo          probit y logit
 │   ├─ algebra         matrices
 │   ├─ ajuste          máxima verosimilitud
 │   ├─ bondad          χ² y residuos
 │   ├─ dosisletal      CL y límites de Fieller
 │   ├─ comparacion     pruebas LR y razones
 │   └─ resistencia     RR y clasificación
 ├─ persistencia  archivo .cl50 (JSON)
 ├─ informe       informe en texto (luego PDF)
 ├─ textos        textos visibles (textos.properties)
 └─ cli           modo línea de comandos
```

## Licencia

Código abierto. Licencia a definir (ver ESPECIFICACION §16).
