# Cómo contribuir a CL50

Gracias por mejorar CL50. Estas reglas existen para que la app siga dando resultados correctos
y para que la próxima persona entienda el código.

## Reglas

1. **Los números deben coincidir con el software de referencia.** Antes de entregar cualquier cambio, correr
   `mvnw.cmd verify` (o `./mvnw verify`): todas las pruebas deben pasar. Si una prueba de
   validación falla, el cambio está mal, no la prueba.
2. **Leer [docs/DECISIONES.md](docs/DECISIONES.md) antes de tocar un cálculo.** Varias cosas que
   parecen errores son a propósito (z = 4,000157, valor crítico 2,0, información observada…).
3. **Todo en español:** comentarios, Javadoc, nombres del dominio y textos.
4. **Comentar el porqué**, no solo el qué, y citar la sección de ESPECIFICACION.md.
5. **El paquete `motor` no depende de la interfaz, archivos ni PDF.**
6. **Textos visibles en `textos.properties`**, nunca escritos en el código.
7. Constantes con nombre, nunca números sueltos.
8. Javadoc en toda clase y método público.

## Recetas

- **Cambiar un texto de pantalla:** editar `src/main/resources/ar/gob/inta/cl50/textos.properties`.
- **Agregar un caso de validación:** ver `src/test/resources/casos/LEEME.md`. Copiar un `.json`,
  cargar los datos y los valores que imprimió el software de referencia, **tal como los imprimió** (como texto).
- **Cambiar una decisión de cálculo:** agregar una entrada nueva en DECISIONES.md con la
  evidencia, actualizar METODOS.md y ESPECIFICACION.md.
- **Agregar una advertencia:** sumar el código a `CodigoAdvertencia`, su texto en
  `textos.properties` (la prueba `TextosTest` falla si falta) y la regla en `AnalizadorPoblacion`.

## Publicar una versión

1. Actualizar la versión en `pom.xml` y en `Version.java`.
2. Anotar los cambios en CHANGELOG.md.
3. Correr `mvnw.cmd verify`.
