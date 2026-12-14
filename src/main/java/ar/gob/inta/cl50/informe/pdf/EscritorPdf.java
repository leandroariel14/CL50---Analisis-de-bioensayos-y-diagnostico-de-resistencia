package ar.gob.inta.cl50.informe.pdf;

import ar.gob.inta.cl50.informe.grafico.Lienzo;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Ayudante para escribir un PDF A4 de arriba hacia abajo: títulos, párrafos con ajuste de
 * línea, tablas y gráficos, con salto de página automático. Separado de {@link InformePdf} para
 * que éste solo diga QUÉ va en el informe.
 */
final class EscritorPdf implements Closeable {

    static final float MARGEN = 50f;
    static final float TAM_NORMAL = 9.5f;
    private static final float INTERLINEA = 1.35f;
    private static final int GRIS_LINEAS = 0xAAAAAA;

    final PDDocument doc = new PDDocument();
    final Fuentes fuentes;
    private PDPage pagina;
    private PDPageContentStream cs;
    private float y;

    EscritorPdf() throws IOException {
        fuentes = Fuentes.cargar(doc);
        nuevaPagina();
    }

    float ancho() {
        return PDRectangle.A4.getWidth() - 2 * MARGEN;
    }

    void nuevaPagina() throws IOException {
        if (cs != null) {
            cs.close();
        }
        pagina = new PDPage(PDRectangle.A4);
        doc.addPage(pagina);
        cs = new PDPageContentStream(doc, pagina);
        y = PDRectangle.A4.getHeight() - MARGEN;
    }

    /** Salta de página si no entran {@code alto} puntos más. */
    void asegurar(float alto) throws IOException {
        if (y - alto < MARGEN + 20) {
            nuevaPagina();
        }
    }

    void espacio(float alto) {
        y -= alto;
    }

    // ------------------------------------------------------------------ texto

    void titulo(String texto) throws IOException {
        asegurar(40);
        espacio(6);
        linea(texto, fuentes.negrita, 14, 0x1F3B5A);
        espacio(4);
    }

    void subtitulo(String texto) throws IOException {
        asegurar(36);
        espacio(8);
        linea(texto, fuentes.negrita, 11, 0x1F3B5A);
        rayita();
        espacio(3);
    }

    void parrafo(String texto) throws IOException {
        parrafo(texto, fuentes.normal, TAM_NORMAL, 0x000000);
    }

    void parrafo(String texto, PDFont fuente, float tam, int color) throws IOException {
        for (String renglon : partir(texto, fuente, tam, ancho())) {
            asegurar(tam * INTERLINEA);
            linea(renglon, fuente, tam, color);
        }
        espacio(3);
    }

    private void linea(String texto, PDFont fuente, float tam, int color) throws IOException {
        y -= tam * INTERLINEA;
        escribir(MARGEN, y, texto, fuente, tam, color);
    }

    private void escribir(float x, float yy, String texto, PDFont fuente, float tam, int color) throws IOException {
        colorear(color);
        cs.beginText();
        cs.setFont(fuente, tam);
        cs.newLineAtOffset(x, yy);
        cs.showText(fuentes.apto(fuente, texto));
        cs.endText();
    }

    private void rayita() throws IOException {
        colorear(0x1F3B5A);
        cs.setLineWidth(0.8f);
        cs.setLineDashPattern(new float[0], 0);
        cs.moveTo(MARGEN, y - 3);
        cs.lineTo(MARGEN + ancho(), y - 3);
        cs.stroke();
        y -= 4;
    }

    private void colorear(int rgb) throws IOException {
        cs.setNonStrokingColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
        cs.setStrokingColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
    }

    /** Parte un texto en renglones que entren en {@code ancho}. */
    List<String> partir(String texto, PDFont fuente, float tam, float ancho) {
        List<String> renglones = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            String prueba = actual.isEmpty() ? palabra : actual + " " + palabra;
            if (fuentes.ancho(fuente, prueba, tam) > ancho && !actual.isEmpty()) {
                renglones.add(actual.toString());
                actual = new StringBuilder(palabra);
            } else {
                actual = new StringBuilder(prueba);
            }
        }
        if (!actual.isEmpty()) {
            renglones.add(actual.toString());
        }
        return renglones;
    }

    // ------------------------------------------------------------------ tablas

    /**
     * Tabla simple: encabezado en negrita sobre fondo gris claro, filas con línea fina. Se repite
     * el encabezado si la tabla sigue en otra página.
     *
     * @param anchos  ancho relativo de cada columna
     * @param derecha columnas alineadas a la derecha (números)
     */
    void tabla(String[] encabezado, List<String[]> filas, float[] anchos, boolean[] derecha) throws IOException {
        float tam = 8.5f;
        float alto = tam * 1.9f;
        float total = 0;
        for (float a : anchos) {
            total += a;
        }
        float[] w = new float[anchos.length];
        for (int i = 0; i < anchos.length; i++) {
            w[i] = anchos[i] / total * ancho();
        }
        asegurar(alto * Math.min(3, filas.size() + 1));
        filaTabla(encabezado, w, derecha, tam, alto, true);
        for (String[] f : filas) {
            if (y - alto < MARGEN + 20) {
                nuevaPagina();
                filaTabla(encabezado, w, derecha, tam, alto, true);
            }
            filaTabla(f, w, derecha, tam, alto, false);
        }
        espacio(6);
    }

    private void filaTabla(String[] celdas, float[] w, boolean[] derecha, float tam, float alto, boolean enc)
            throws IOException {
        if (enc) {
            colorear(0xE8EEF4);
            cs.addRect(MARGEN, y - alto, ancho(), alto);
            cs.fill();
        }
        float x = MARGEN;
        PDFont f = enc ? fuentes.negrita : fuentes.normal;
        for (int i = 0; i < w.length; i++) {
            String t = i < celdas.length && celdas[i] != null ? celdas[i] : "";
            // Recortar si no entra (p. ej. una observación larga), con "…" para que se note.
            if (fuentes.ancho(f, t, tam) > w[i] - 6) {
                while (t.length() > 1 && fuentes.ancho(f, t + "…", tam) > w[i] - 6) {
                    t = t.substring(0, t.length() - 1);
                }
                t = t.strip() + "…";
            }
            float tx = derecha[i] ? x + w[i] - 4 - fuentes.ancho(f, t, tam) : x + 4;
            escribir(tx, y - alto + tam * 0.65f, t, f, tam, 0x000000);
            x += w[i];
        }
        colorear(GRIS_LINEAS);
        cs.setLineWidth(0.4f);
        cs.setLineDashPattern(new float[0], 0);
        cs.moveTo(MARGEN, y - alto);
        cs.lineTo(MARGEN + ancho(), y - alto);
        cs.stroke();
        y -= alto;
    }

    // ------------------------------------------------------------------ gráfico

    /** Dibuja un gráfico de {@code alto} puntos de alto, a todo el ancho. */
    void grafico(float alto, BiConsumer<Lienzo, float[]> dibujo) throws IOException {
        asegurar(alto + 6);
        LienzoPdf l = new LienzoPdf(cs, fuentes, MARGEN, y);
        dibujo.accept(l, new float[]{ancho(), alto});
        y -= alto + 6;
    }

    // ------------------------------------------------------------------ cierre

    /** Escribe el pie en todas las páginas: texto a la izquierda, "Página i de N" a la derecha. */
    void pie(String texto) throws IOException {
        cs.close();
        cs = null;
        int total = doc.getNumberOfPages();
        for (int i = 0; i < total; i++) {
            PDPage p = doc.getPage(i);
            try (PDPageContentStream c = new PDPageContentStream(doc, p, PDPageContentStream.AppendMode.APPEND,
                    true, true)) {
                float tam = 7.5f;
                c.setNonStrokingColor(0.35f, 0.35f, 0.35f);
                c.beginText();
                c.setFont(fuentes.normal, tam);
                c.newLineAtOffset(MARGEN, MARGEN - 22);
                c.showText(fuentes.apto(fuentes.normal, texto));
                c.endText();
                String pag = ar.gob.inta.cl50.textos.Textos.texto("pdf.pagina", i + 1, total);
                c.beginText();
                c.setFont(fuentes.normal, tam);
                c.newLineAtOffset(MARGEN + ancho() - fuentes.ancho(fuentes.normal, pag, tam), MARGEN - 22);
                c.showText(fuentes.apto(fuentes.normal, pag));
                c.endText();
            }
        }
    }

    void guardar(java.nio.file.Path destino) throws IOException {
        if (cs != null) {
            cs.close();
            cs = null;
        }
        doc.save(destino.toFile());
    }

    @Override
    public void close() throws IOException {
        doc.close();
    }
}
