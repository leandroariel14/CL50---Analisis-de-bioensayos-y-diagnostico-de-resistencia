package ar.gob.inta.cl50;

import ar.gob.inta.cl50.datos.CriterioHeterogeneidad;
import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.Modelo;
import ar.gob.inta.cl50.datos.ModoReplicas;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.datos.RespuestaNatural;
import ar.gob.inta.cl50.motor.AnalizadorPoblacion;
import ar.gob.inta.cl50.motor.CodigoAdvertencia;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.comparacion.ComparadorPoblaciones;
import ar.gob.inta.cl50.motor.comparacion.RazonDosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.Limites;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.json.JsonReadFeature;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Valida el motor contra los resultados impresos por el software de referencia (ESPECIFICACION §12).
 *
 * <p>Lee cada archivo de {@code src/test/resources/casos/*.json} (formato en LEEME.md de esa
 * carpeta) y genera una prueba por cada valor esperado, para que un fallo diga exactamente qué
 * número no coincide, por ejemplo: "12.1 › IVERMECT › CL50 límite 95 % superior: esperado
 * 19.404, calculado 19.4061".
 */
class CasosReferenciaTest {

    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(JsonReadFeature.ALLOW_JAVA_COMMENTS.mappedFeature());

    @TestFactory
    Stream<DynamicNode> casosDeValidacion() throws IOException, URISyntaxException {
        URL carpeta = getClass().getResource("/casos");
        List<Path> archivos;
        try (Stream<Path> s = Files.list(Path.of(carpeta.toURI()))) {
            archivos = s.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
        assertFalse(archivos.isEmpty(), "No hay casos de validación");
        List<DynamicNode> nodos = new ArrayList<>();
        for (Path archivo : archivos) {
            nodos.add(caso(archivo));
        }
        return nodos.stream();
    }

    private DynamicContainer caso(Path archivo) throws IOException {
        JsonNode caso;
        try (InputStream in = Files.newInputStream(archivo)) {
            caso = JSON.readTree(in);
        }
        String titulo = caso.path("especificacion").asText() + " " + caso.path("nombre").asText();
        OpcionesAnalisis opciones = opciones(caso.path("opciones"));
        AnalizadorPoblacion analizador = new AnalizadorPoblacion();

        List<DynamicNode> pruebas = new ArrayList<>();
        List<ResultadoPoblacion> resultados = new ArrayList<>();
        for (JsonNode pob : caso.path("poblaciones")) {
            Poblacion poblacion = poblacion(pob);
            ResultadoPoblacion r = analizador.analizar(poblacion, opciones);
            resultados.add(r);
            pruebas.add(DynamicContainer.dynamicContainer(poblacion.nombre(),
                    pruebasPoblacion(r, pob.path("esperado"))));
        }
        if (caso.has("comparacion")) {
            pruebas.add(DynamicContainer.dynamicContainer("Comparación",
                    pruebasComparacion(resultados, caso.path("comparacion"))));
        }
        return DynamicContainer.dynamicContainer(titulo, archivo.toUri(), pruebas.stream());
    }

    // ------------------------------------------------------------------ una población

    private Stream<DynamicNode> pruebasPoblacion(ResultadoPoblacion r, JsonNode esp) {
        List<DynamicNode> t = new ArrayList<>();
        ResultadoAjuste aj = r.ajuste();
        if (esp.has("tratamientoC")) {
            t.add(DynamicTest.dynamicTest("tratamiento de C",
                    () -> assertEquals(esp.get("tratamientoC").asText(), aj.tratamientoC().name())));
        }
        num(t, esp, "a", "a", aj.a());
        num(t, esp, "eeA", "EE(a)", aj.eeA());
        num(t, esp, "b", "b", aj.b());
        num(t, esp, "eeB", "EE(b)", aj.eeB());
        num(t, esp, "C", "C", aj.c());
        num(t, esp, "eeC", "EE(C)", aj.eeC());
        JsonNode v = esp.path("V");
        num(t, v, "aa", "V aa", aj.vaa());
        num(t, v, "ab", "V ab", aj.vab());
        num(t, v, "bb", "V bb", aj.vbb());
        num(t, v, "aC", "V aC", aj.vac());
        num(t, v, "bC", "V bC", aj.vbc());
        num(t, v, "CC", "V CC", aj.vcc());
        num(t, esp, "chi2", "χ²", r.bondad().chi2());
        if (esp.has("gl")) {
            t.add(DynamicTest.dynamicTest("gl",
                    () -> assertEquals(esp.get("gl").asInt(), r.bondad().gl())));
        }
        num(t, esp, "H", "H", r.bondad().h());

        Iterator<Map.Entry<String, JsonNode>> it = esp.path("dosis").fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            NivelLetal nivel = NivelLetal.parsear(e.getKey());
            DosisLetal d = r.dosisLetal(nivel, OpcionesAnalisis.NIVELES_CONFIANZA_POR_DEFECTO);
            String et = "CL" + nivel.etiqueta();
            JsonNode de = e.getValue();
            num(t, de, "valor", et, d.valor());
            Iterator<Map.Entry<String, JsonNode>> lims = de.path("limites").fields();
            while (lims.hasNext()) {
                Map.Entry<String, JsonNode> l = lims.next();
                double nc = Double.parseDouble(l.getKey());
                Limites lim = d.limitesA(nc).orElseThrow();
                String pct = Math.round(nc * 100) + " %";
                t.add(DynamicTest.dynamicTest(et + " límites " + pct + " impresos (g < 0,5)",
                        () -> assertTrue(lim.confiables(), "g = " + lim.g())));
                numTexto(t, l.getValue().get(0).asText(), et + " límite " + pct + " inferior", lim.inferior());
                numTexto(t, l.getValue().get(1).asText(), et + " límite " + pct + " superior", lim.superior());
            }
            for (JsonNode sin : de.path("sinLimites")) {
                double nc = sin.asDouble();
                Limites lim = d.limitesA(nc).orElseThrow();
                t.add(DynamicTest.dynamicTest(et + " sin límites " + Math.round(nc * 100) + " % (g ≥ 0,5)",
                        () -> assertFalse(lim.confiables(), "g = " + lim.g())));
            }
        }
        for (JsonNode adv : esp.path("advertencias")) {
            CodigoAdvertencia codigo = CodigoAdvertencia.valueOf(adv.asText());
            t.add(DynamicTest.dynamicTest("advertencia " + codigo,
                    () -> assertTrue(r.tieneAdvertencia(codigo), "Advertencias: " + r.advertencias())));
        }
        return t.stream().map(DynamicNode.class::cast);
    }

    // ------------------------------------------------------------------ comparación

    private Stream<DynamicNode> pruebasComparacion(List<ResultadoPoblacion> pobs, JsonNode esp) {
        List<DynamicNode> t = new ArrayList<>();
        ComparadorPoblaciones.Resultado c = ComparadorPoblaciones.comparar(pobs);
        JsonNode ig = esp.path("igualdad");
        num(t, ig, "chi2", "igualdad χ²", c.igualdad().chi2());
        num(t, ig, "p", "igualdad p", c.igualdad().p());
        if (ig.has("gl")) {
            t.add(DynamicTest.dynamicTest("igualdad gl", () -> assertEquals(ig.get("gl").asInt(), c.igualdad().gl())));
        }
        JsonNode par = esp.path("paralelismo");
        num(t, par, "chi2", "paralelismo χ²", c.paralelismo().chi2());
        num(t, par, "p", "paralelismo p", c.paralelismo().p());
        if (par.has("gl")) {
            t.add(DynamicTest.dynamicTest("paralelismo gl", () -> assertEquals(par.get("gl").asInt(), c.paralelismo().gl())));
        }
        JsonNode ci = esp.path("controlIntermedio");
        num(t, ci.path("paralelo"), "b", "paralelo b", c.bParalelo());
        JsonNode aPar = ci.path("paralelo").path("a");
        for (int i = 0; i < aPar.size(); i++) {
            numTexto(t, aPar.get(i).asText(), "paralelo a" + (i + 1), c.aParalelo()[i]);
        }
        num(t, ci.path("igual"), "a", "igual a", c.aIgual());
        num(t, ci.path("igual"), "b", "igual b", c.bIgual());

        Iterator<Map.Entry<String, JsonNode>> pobsIt = esp.path("razones").fields();
        while (pobsIt.hasNext()) {
            Map.Entry<String, JsonNode> pe = pobsIt.next();
            Iterator<Map.Entry<String, JsonNode>> niv = pe.getValue().fields();
            while (niv.hasNext()) {
                Map.Entry<String, JsonNode> ne = niv.next();
                NivelLetal nivel = NivelLetal.parsear(ne.getKey());
                RazonDosisLetal rz = c.razones().stream()
                        .filter(x -> x.poblacion().equals(pe.getKey()) && x.nivel().equals(nivel))
                        .findFirst().orElse(null);
                String et = "razón " + pe.getKey() + " CL" + nivel.etiqueta();
                if (rz == null) {
                    t.add(DynamicTest.dynamicTest(et, () -> fail("No se calculó")));
                    continue;
                }
                numTexto(t, ne.getValue().get(0).asText(), et, rz.razon());
                numTexto(t, ne.getValue().get(1).asText(), et + " inferior", rz.inferior());
                numTexto(t, ne.getValue().get(2).asText(), et + " superior", rz.superior());
            }
        }
        return t.stream().map(DynamicNode.class::cast);
    }

    // ------------------------------------------------------------------ utilidades

    private static void num(List<DynamicNode> t, JsonNode nodo, String clave, String nombre, double calculado) {
        if (nodo.has(clave)) {
            numTexto(t, nodo.get(clave).asText(), nombre, calculado);
        }
    }

    private static void numTexto(List<DynamicNode> t, String texto, String nombre, double calculado) {
        ValorImpreso esperado = ValorImpreso.de(texto);
        t.add(DynamicTest.dynamicTest(nombre + " = " + texto, () -> assertTrue(esperado.coincide(calculado),
                nombre + ": esperado " + texto + " (±" + esperado.tolerancia() + "), calculado " + calculado)));
    }

    static OpcionesAnalisis opciones(JsonNode o) {
        List<NivelLetal> niveles = new ArrayList<>();
        for (JsonNode n : o.path("niveles")) {
            niveles.add(NivelLetal.parsear(n.asText()));
        }
        return new OpcionesAnalisis(
                Modelo.valueOf(o.path("modelo").asText("PROBIT")),
                o.path("log10").asBoolean(true),
                RespuestaNatural.valueOf(o.path("respuestaNatural").asText("ESTIMAR")),
                CriterioHeterogeneidad.valueOf(o.path("heterogeneidad").asText("SI_H_MAYOR_QUE_1")),
                ModoReplicas.valueOf(o.path("replicas").asText("SEPARADAS")),
                niveles, OpcionesAnalisis.NIVELES_CONFIANZA_POR_DEFECTO);
    }

    static Poblacion poblacion(JsonNode p) {
        List<Grupo> grupos = new ArrayList<>();
        for (JsonNode g : p.path("grupos")) {
            grupos.add(new Grupo(g.get(0).asDouble(), g.get(1).asInt(), g.get(2).asInt()));
        }
        return new Poblacion(p.path("nombre").asText(), grupos);
    }
}
