package ar.gob.inta.cl50.ui;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Detecta nombres de producto casi iguales ("ivernectina" / "Ivermectina"), para ofrecer
 * corregir un error de tipeo. Solo sugiere: la decisión es del usuario.
 */
final class Parecidos {

    private Parecidos() {
    }

    /** Distintos, pero a lo sumo 2 letras de diferencia (sin contar mayúsculas, acentos ni espacios). */
    static boolean casiIguales(String a, String b) {
        if (a == null || b == null || a.isBlank() || b.isBlank()) {
            return false;
        }
        String x = normal(a);
        String y = normal(b);
        if (x.equals(y)) {
            return !a.strip().equalsIgnoreCase(b.strip()); // solo difieren acentos o espacios
        }
        int limite = Math.min(x.length(), y.length()) >= 6 ? 2 : 1;
        return distancia(x, y) <= limite;
    }

    private static String normal(String s) {
        String d = Normalizer.normalize(s.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return d.replaceAll("\\p{M}", "").replaceAll("\\s+", "");
    }

    /** Distancia de edición (Levenshtein). */
    private static int distancia(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + c);
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[b.length()];
    }
}
