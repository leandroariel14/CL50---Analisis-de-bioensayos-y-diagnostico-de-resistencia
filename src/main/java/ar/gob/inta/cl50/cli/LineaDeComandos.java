package ar.gob.inta.cl50.cli;

import ar.gob.inta.cl50.Version;
import ar.gob.inta.cl50.datos.CriterioDiagnostico;
import ar.gob.inta.cl50.datos.DatosGenerales;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.ReferenciaResistencia;
import ar.gob.inta.cl50.datos.ValoresPublicados;
import ar.gob.inta.cl50.informe.ExportadorExcel;
import ar.gob.inta.cl50.informe.InformeTexto;
import ar.gob.inta.cl50.informe.grafico.GraficoDosisRespuesta;
import ar.gob.inta.cl50.informe.pdf.InformePdf;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.persistencia.ArchivoEnsayo;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Modo línea de comandos (ESPECIFICACION §11.2). Útil para pruebas, mantenimiento y para
 * verificar resultados sin abrir la interfaz.
 *
 * <pre>
 *   java -jar cl50.jar analizar ensayo.cl50     imprime el informe en texto
 *   java -jar cl50.jar ejemplo ejemplo.cl50     crea un archivo de ejemplo
 *   java -jar cl50.jar version
 * </pre>
 */
public final class LineaDeComandos {

    private LineaDeComandos() {
    }

    public static void main(String[] args) {
        System.exit(ejecutar(args));
    }

    /** Ejecuta un comando y devuelve el código de salida (0 = bien). */
    static int ejecutar(String[] args) {
        if (args.length == 0) {
            ayuda();
            return 1;
        }
        try {
            switch (args[0]) {
                case "analizar" -> {
                    if (args.length != 2) {
                        ayuda();
                        return 1;
                    }
                    Ensayo e = ArchivoEnsayo.leer(Path.of(args[1]));
                    avisarBorradores(e);
                    System.out.print(InformeTexto.generar(new AnalizadorEnsayo().analizar(e)));
                    return 0;
                }
                case "ejemplo" -> {
                    if (args.length != 2) {
                        ayuda();
                        return 1;
                    }
                    ArchivoEnsayo.guardar(ejemplo(), Path.of(args[1]));
                    System.out.println("Ejemplo guardado en " + args[1]);
                    return 0;
                }
                case "pdf", "excel" -> {
                    if (args.length != 3) {
                        ayuda();
                        return 1;
                    }
                    Ensayo e = ArchivoEnsayo.leer(Path.of(args[1]));
                    // Igual que en la ventana: no hay informe con filas que no entran en el análisis.
                    if (avisarBorradores(e)) {
                        return 1;
                    }
                    var r = new AnalizadorEnsayo().analizar(e);
                    if (args[0].equals("pdf")) {
                        InformePdf.generar(r, GraficoDosisRespuesta.Opciones.porDefecto(), Path.of(args[2]));
                    } else {
                        ExportadorExcel.exportar(r, Path.of(args[2]));
                    }
                    System.out.println("Guardado en " + args[2]);
                    return 0;
                }
                case "version", "--version" -> {
                    System.out.println("CL50 " + Version.VERSION);
                    return 0;
                }
                default -> {
                    ayuda();
                    return 1;
                }
            }
        } catch (ArchivoEnsayo.ArchivoInvalido e) {
            System.err.println(e.getMessage());
            return 2;
        } catch (IOException e) {
            System.err.println("No se pudo leer o escribir el archivo: " + e.getMessage());
            return 2;
        } catch (RuntimeException e) {
            // Un error inesperado no debe terminar con un volcado ilegible.
            System.err.println("Error inesperado: " + e);
            return 3;
        }
    }

    private static void ayuda() {
        System.out.println("""
                CL50 %s — Análisis de bioensayos y diagnóstico de resistencia

                Uso:
                  java -jar cl50.jar analizar ARCHIVO.cl50   Analiza un ensayo e imprime el informe
                  java -jar cl50.jar ejemplo ARCHIVO.cl50    Crea un ensayo de ejemplo
                  java -jar cl50.jar pdf ARCHIVO.cl50 INFORME.pdf     Genera el informe PDF
                  java -jar cl50.jar excel ARCHIVO.cl50 DATOS.xlsx    Exporta a Excel
                  java -jar cl50.jar version                 Muestra la versión
                """.formatted(Version.VERSION));
    }

    /**
     * Ensayo de ejemplo con los LIT 021 y 023 de ivermectina. La referencia es FICTICIA (solo
     * para mostrar el diagnóstico): no son valores de la cepa INTA A26.
     */
    static Ensayo ejemplo() {
        Map<String, String> extra = new LinkedHashMap<>();
        extra.put("Especie", "Rhipicephalus (Boophilus) microplus");
        extra.put("Método", "LIT (inmersión de larvas)");
        DatosGenerales dg = new DatosGenerales("Ejemplo – Ivermectina LIT 021 y 023", "Ivermectina", "ppm",
                DatosGenerales.TipoMagnitud.CONCENTRACION, LocalDate.of(2026, 12, 11), null, null,
                "Archivo de ejemplo generado por CL50.", extra);
        Poblacion lit021 = new Poblacion("LIT 021", List.of(new Grupo(0, 63, 4), new Grupo(4, 305, 14),
                new Grupo(5.8, 223, 20), new Grupo(8.2, 233, 13), new Grupo(11, 247, 17), new Grupo(16.8, 206, 66),
                new Grupo(34.3, 141, 74), new Grupo(43.96, 128, 102), new Grupo(51.4, 153, 153)));
        Poblacion lit023 = new Poblacion("LIT 023", List.of(new Grupo(0, 60, 4), new Grupo(4, 361, 16),
                new Grupo(5.8, 382, 37), new Grupo(8.2, 352, 89), new Grupo(11, 397, 142), new Grupo(16.8, 363, 189),
                new Grupo(34.3, 180, 161), new Grupo(51.4, 191, 191)));
        ReferenciaResistencia ref = new ReferenciaResistencia("Referencia FICTICIA de ejemplo", "Ivermectina", "ppm",
                ReferenciaResistencia.Tipo.VALORES_PUBLICADOS, null,
                new ValoresPublicados(6.7, 5.9, 7.6, null, null, null, "Valores inventados para el ejemplo"));
        OpcionesAnalisis op = OpcionesAnalisis.porDefecto()
                .conNiveles(List.of(NivelLetal.CL50, NivelLetal.CL90, NivelLetal.CL99));
        return new Ensayo(Ensayo.VERSION_FORMATO, dg, op, List.of(lit021, lit023), ref,
                CriterioDiagnostico.NO_SUPERPOSICION, null);
    }

    /**
     * Avisa (por la salida de errores) qué poblaciones tienen filas incompletas o con error
     * guardadas como borrador, que no se analizan.
     *
     * @return {@code true} si hay alguna
     */
    private static boolean avisarBorradores(Ensayo e) {
        boolean hay = false;
        for (var p : e.poblaciones()) {
            if (p.borrador() != null) {
                System.err.println(ar.gob.inta.cl50.textos.Textos.texto("cli.filasPendientes", p.nombre()));
                hay = true;
            }
        }
        return hay;
    }
}
