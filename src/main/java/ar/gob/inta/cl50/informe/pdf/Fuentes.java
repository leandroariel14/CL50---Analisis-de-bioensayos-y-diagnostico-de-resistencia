package ar.gob.inta.cl50.informe.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Fuentes del PDF. Las 14 fuentes estándar de PDF no tienen χ, ≥ ni µ, así que se incrusta una
 * TrueType (ESPECIFICACION §11.1, DECISIONES D-022):
 *
 * <ol>
 *   <li>una incluida en la aplicación ({@code /ar/gob/inta/cl50/fuentes/normal.ttf} y
 *       {@code negrita.ttf}), si existe;</li>
 *   <li>si no, una del sistema (Arial en Windows y macOS, DejaVu en Linux);</li>
 *   <li>si no hay ninguna, Helvetica estándar, reemplazando los símbolos que no tiene
 *       (χ → "chi", ≥ → "&gt;=", …).</li>
 * </ol>
 */
final class Fuentes {

    private static final String RECURSO = "/ar/gob/inta/cl50/fuentes/";

    private static final List<String[]> DEL_SISTEMA = List.of(
            new String[]{"C:/Windows/Fonts/arial.ttf", "C:/Windows/Fonts/arialbd.ttf"},
            new String[]{"/System/Library/Fonts/Supplemental/Arial.ttf",
                    "/System/Library/Fonts/Supplemental/Arial Bold.ttf"},
            new String[]{"/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"},
            new String[]{"/usr/share/fonts/dejavu/DejaVuSans.ttf", "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf"});

    private static final Map<Character, String> REEMPLAZOS = Map.of(
            'χ', "chi", '≥', ">=", '≤', "<=", 'µ', "u", '•', "-", '→', "->", '−', "-", '×', "x");

    final PDFont normal;
    final PDFont negrita;

    private Fuentes(PDFont normal, PDFont negrita) {
        this.normal = normal;
        this.negrita = negrita;
    }

    static Fuentes cargar(PDDocument doc) throws IOException {
        try (InputStream n = Fuentes.class.getResourceAsStream(RECURSO + "normal.ttf");
             InputStream b = Fuentes.class.getResourceAsStream(RECURSO + "negrita.ttf")) {
            if (n != null && b != null) {
                return new Fuentes(PDType0Font.load(doc, n), PDType0Font.load(doc, b));
            }
        }
        for (String[] par : DEL_SISTEMA) {
            Path n = Path.of(par[0]);
            Path b = Path.of(par[1]);
            if (Files.isReadable(n) && Files.isReadable(b)) {
                return new Fuentes(PDType0Font.load(doc, n.toFile()), PDType0Font.load(doc, b.toFile()));
            }
        }
        return new Fuentes(new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD));
    }

    /** Texto apto para la fuente: reemplaza los caracteres que no puede mostrar. */
    String apto(PDFont fuente, String texto) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char ch = texto.charAt(i);
            if (ch == '\t' || ch == '\n' || ch == '\r') {
                sb.append(' ');
                continue;
            }
            if (puede(fuente, ch)) {
                sb.append(ch);
            } else {
                sb.append(REEMPLAZOS.getOrDefault(ch, "?"));
            }
        }
        return sb.toString();
    }

    private static boolean puede(PDFont fuente, char ch) {
        try {
            fuente.encode(String.valueOf(ch));
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }

    /** Ancho del texto en puntos. */
    float ancho(PDFont fuente, String texto, float tamano) {
        try {
            return fuente.getStringWidth(apto(fuente, texto)) / 1000f * tamano;
        } catch (IOException | IllegalArgumentException e) {
            return texto.length() * tamano * 0.5f;
        }
    }
}
