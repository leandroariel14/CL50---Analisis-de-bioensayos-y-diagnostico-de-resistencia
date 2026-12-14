package ar.gob.inta.cl50;

import ar.gob.inta.cl50.cli.EjemploAcceso;
import ar.gob.inta.cl50.datos.DatosGenerales;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.informe.ExportadorExcel;
import ar.gob.inta.cl50.informe.Formato;
import ar.gob.inta.cl50.informe.TablasResultados;
import ar.gob.inta.cl50.informe.pdf.InformePdf;
import ar.gob.inta.cl50.informe.grafico.GraficoDosisRespuesta;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.motor.Advertencia;
import ar.gob.inta.cl50.motor.CodigoAdvertencia;
import ar.gob.inta.cl50.persistencia.ArchivoEnsayo;
import ar.gob.inta.cl50.persistencia.BibliotecaReferencias;
import ar.gob.inta.cl50.textos.Textos;
import ar.gob.inta.cl50.ui.modelo.EnsayoEditable;
import ar.gob.inta.cl50.ui.modelo.PoblacionEditable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas de las correcciones de la revisión de la fase 3 (interfaz, PDF, Excel). */
class RevisionFase3Test {

    @TempDir
    Path tmp;

    /** I1: guardar a medio cargar no pierde filas incompletas ni con error. */
    @Test
    void lasFilasPendientesSeGuardanComoBorrador() throws Exception {
        EnsayoEditable ed = new EnsayoEditable();
        PoblacionEditable p = ed.poblaciones.getFirst();
        String[][] filas = {{"0", "60", "4", ""}, {"4", "361", "", ""}, {"5,8", "382", "999", ""}, {"", "", "", "nota"}};
        for (int i = 0; i < filas.length; i++) {
            for (int c = 0; c < 4; c++) {
                p.filas().get(i).columna(c).set(filas[i][c]);
            }
        }
        Path f = tmp.resolve("a.cl50");
        ArchivoEnsayo.guardar(ed.aEnsayo(null), f);
        Ensayo leido = ArchivoEnsayo.leer(f);
        assertEquals(1, leido.poblaciones().getFirst().grupos().size(), "solo el control es válido");
        EnsayoEditable vuelta = new EnsayoEditable();
        vuelta.cargar(leido);
        var fv = vuelta.poblaciones.getFirst().filas();
        for (int i = 0; i < filas.length; i++) {
            assertEquals(List.of(filas[i]), List.of(fv.get(i).textos()), "fila " + (i + 1));
        }
    }

    /** I1: sin filas pendientes no se escribe borrador y la huella no cambia por él. */
    @Test
    void sinPendientesNoHayBorrador() throws Exception {
        Ensayo e = EjemploAcceso.ejemplo();
        EnsayoEditable ed = new EnsayoEditable();
        ed.cargar(e);
        Ensayo vuelta = ed.aEnsayo(null);
        assertNull(vuelta.poblaciones().getFirst().borrador());
        assertFalse(ArchivoEnsayo.aTexto(vuelta).contains("borrador"));
        Poblacion conBorrador = new Poblacion("X", e.poblaciones().getFirst().grupos(),
                List.of(new Poblacion.FilaTexto("1", "", "", "")));
        Ensayo e2 = new Ensayo(e.versionFormato(), e.datosGenerales(), e.opciones(),
                List.of(conBorrador, e.poblaciones().get(1)), e.referencia(), e.criterio(), null);
        Ensayo e3 = new Ensayo(e.versionFormato(), e.datosGenerales(), e.opciones(),
                List.of(new Poblacion("X", e.poblaciones().getFirst().grupos()), e.poblaciones().get(1)),
                e.referencia(), e.criterio(), null);
        assertEquals(ArchivoEnsayo.huella(e3, "v"), ArchivoEnsayo.huella(e2, "v"));
    }

    /** G3: las concentraciones chicas no se redondean a 0. */
    @Test
    void concentracionesChicas() {
        assertEquals("0,000058", Formato.concentracion(0.000058));
        assertEquals("43,96", Formato.concentracion(43.96));
        assertEquals("0,00067", Formato.exacto(0.00067));
        assertEquals("6,123456789", Formato.exacto(6.123456789));
        assertEquals("0,00340", Formato.numero(0.0034));
        assertEquals("26,902", Formato.numero(26.9021));
        var t = TablasResultados.datos(new Poblacion("P", List.of(new Grupo(0.00004, 50, 3, "0,00004", null))), "%");
        assertEquals("0,00004", t.filas().getFirst()[0], "se muestra lo tipeado");
        assertTrue(Textos.texto("advertencia.RESIDUO_ALTO", 0.000058, 2.5).contains("0,000058"));
    }

    /** I6: en ensayos de dosis las advertencias dicen DL; probit 9 con su nombre. */
    @Test
    void siglasDeDosis() {
        Advertencia a = Advertencia.de(CodigoAdvertencia.EXTRAPOLACION, "99");
        assertTrue(Textos.de(a, "DL").contains("La DL99 "), Textos.de(a, "DL"));
        assertTrue(Textos.de(a).contains("La CL99 "));
        assertTrue(Textos.de(Advertencia.de(CodigoAdvertencia.EXTRAPOLACION, "P9"), "CL").contains("99,9968 % (probit 9)"));
        assertEquals("DL90", Textos.nivel("DL", "90"));
    }

    /** I3 + smoke: el Excel y el PDF se generan, con la hoja de advertencias. */
    @Test
    void excelYPdf() throws Exception {
        var r = new AnalizadorEnsayo().analizar(EjemploAcceso.ejemplo());
        Path x = tmp.resolve("a.xlsx");
        ExportadorExcel.exportar(r, x);
        assertTrue(Files.size(x) > 1000);
        Path pdf = tmp.resolve("a.pdf");
        InformePdf.generar(r, GraficoDosisRespuesta.Opciones.porDefecto(), pdf);
        assertTrue(Files.size(pdf) > 5000);
    }

    /** I8: una referencia sin nombre es un archivo inválido, no un error que rompe la lista. */
    @Test
    void referenciaSinNombre() throws Exception {
        Path f = tmp.resolve("x.cl50ref");
        Files.writeString(f, "{\"tipo\":\"VALORES_PUBLICADOS\"}");
        assertThrows(ArchivoEnsayo.ArchivoInvalido.class, () -> BibliotecaReferencias.leer(f));
        assertTrue(new BibliotecaReferencias(tmp).listar().isEmpty());
    }

    /** I8: la biblioteca avisa si guardar pisaría otra referencia con el mismo nombre. */
    @Test
    void bibliotecaAvisaAntesDePisar() throws Exception {
        var ref = EjemploAcceso.ejemplo().referencia();
        var bib = new BibliotecaReferencias(tmp.resolve("bib"));
        assertTrue(bib.pisaria(ref).isEmpty());
        bib.guardar(ref);
        assertTrue(bib.pisaria(ref).isEmpty(), "la misma no pisa nada");
        var otra = new ar.gob.inta.cl50.datos.ReferenciaResistencia(ref.nombre(), "Otro", ref.unidad(), ref.tipo(),
                ref.datos(), ref.publicados());
        assertTrue(bib.pisaria(otra).isPresent());
    }

    @Test
    void datosGeneralesTipoDosis() {
        assertEquals("DL", DatosGenerales.TipoMagnitud.DOSIS.sigla());
    }
}
