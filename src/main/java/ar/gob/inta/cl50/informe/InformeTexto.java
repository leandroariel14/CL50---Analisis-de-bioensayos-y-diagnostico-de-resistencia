package ar.gob.inta.cl50.informe;

import ar.gob.inta.cl50.Version;
import ar.gob.inta.cl50.datos.DatosGenerales;
import ar.gob.inta.cl50.datos.Ensayo;
import ar.gob.inta.cl50.datos.Grupo;
import ar.gob.inta.cl50.datos.Poblacion;
import ar.gob.inta.cl50.motor.Advertencia;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.bondad.BondadAjuste;
import ar.gob.inta.cl50.motor.comparacion.ComparadorPoblaciones;
import ar.gob.inta.cl50.motor.comparacion.RazonDosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.Limites;
import ar.gob.inta.cl50.motor.resistencia.DiagnosticoResistencia;
import ar.gob.inta.cl50.motor.resistencia.RazonResistencia;
import ar.gob.inta.cl50.persistencia.ArchivoEnsayo;
import ar.gob.inta.cl50.textos.Textos;

import java.util.Map;

/**
 * Informe en texto plano de un ensayo analizado. Lo usa el modo línea de comandos y sirve de
 * base para el informe PDF (fase 3). Sigue el orden de ESPECIFICACION §10.1; la tabla de datos
 * usada se muestra SIEMPRE (principio 2: lo cargado es lo analizado).
 */
public final class InformeTexto {

    private InformeTexto() {
    }

    public static String generar(AnalizadorEnsayo.Resultado r) {
        StringBuilder sb = new StringBuilder();
        Ensayo e = r.ensayo();
        DatosGenerales dg = e.datosGenerales();
        String sigla = dg == null ? "CL" : dg.tipoMagnitud().sigla();
        String unidad = dg == null || dg.unidad() == null ? "" : " " + dg.unidad();

        linea(sb, "=".repeat(78));
        linea(sb, "CL50 — Análisis de bioensayos y diagnóstico de resistencia (versión " + Version.VERSION + ")");
        linea(sb, "=".repeat(78));
        if (dg != null) {
            campo(sb, "Ensayo", dg.titulo());
            campo(sb, "Producto", dg.producto());
            campo(sb, "Unidad", dg.unidad());
            campo(sb, "Fecha", dg.fecha() == null ? null : dg.fecha().toString());
            campo(sb, "Investigador/a", dg.investigador());
            campo(sb, "Población/origen", dg.poblacionOrigen());
            dg.camposAdicionales().forEach((k, v) -> campo(sb, k, v));
            campo(sb, "Observaciones", dg.observaciones());
        }
        var op = e.opciones();
        campo(sb, "Modelo", op.modelo() + (op.log10() ? ", log10 de la concentración" : ", concentración sin logaritmo"));
        campo(sb, "Respuesta natural", Textos.de("respuestaNatural", op.respuestaNatural()));
        campo(sb, "Heterogeneidad", Textos.de("heterogeneidad", op.heterogeneidad()));
        campo(sb, "Réplicas", Textos.de("replicas", op.replicas()));
        campo(sb, "Huella de los datos", ArchivoEnsayo.huella(e, Version.VERSION));
        linea(sb, "");

        for (int i = 0; i < r.poblaciones().size(); i++) {
            AnalizadorEnsayo.ResultadoOError ro = r.poblaciones().get(i);
            poblacion(sb, e.poblaciones().get(i), ro, sigla, unidad);
        }

        if (r.comparacion() != null || r.errorComparacion() != null || !r.razones().isEmpty()) {
            comparacion(sb, r, sigla);
        }

        if (e.referencia() != null) {
            resistencia(sb, r, sigla, unidad);
        }
        return sb.toString();
    }

    private static void poblacion(StringBuilder sb, Poblacion p, AnalizadorEnsayo.ResultadoOError ro, String sigla,
                                  String unidad) {
        linea(sb, "-".repeat(78));
        linea(sb, "Población: " + p.nombre());
        linea(sb, "-".repeat(78));
        linea(sb, "Datos cargados:");
        linea(sb, String.format("  %-16s %8s %8s %10s", "Concentración", "n", "Muertos", "Mortalidad"));
        for (Grupo g : p.grupos()) {
            String c = g.esControl() ? "0 (control)" : Formato.concentracion(g.dosis());
            linea(sb, String.format("  %-16s %8d %8d %10s", c, g.n(), g.r(), Formato.porcentaje(g.proporcion())));
        }
        if (!ro.ok()) {
            linea(sb, "");
            linea(sb, "  NO SE PUDO CALCULAR: " + Textos.de(ro.error()));
            linea(sb, "");
            return;
        }
        ResultadoPoblacion res = ro.resultado();
        ResultadoAjuste aj = res.ajuste();
        BondadAjuste bo = res.bondad();
        linea(sb, "");

        if (!res.advertencias().isEmpty()) {
            linea(sb, "Advertencias:");
            for (Advertencia a : res.advertencias()) {
                linea(sb, "  • " + Textos.de(a, sigla));
            }
            linea(sb, "");
        }

        linea(sb, sigla + (unidad.isBlank() ? "" : " (" + unidad.strip() + ")") + " y límites fiduciales:");
        StringBuilder enc = new StringBuilder(String.format("  %-8s %12s", "", "valor"));
        for (double nc : res.opciones().nivelesConfianza()) {
            enc.append(String.format("   %-25s", "IC " + Math.round(nc * 100) + " %"));
        }
        linea(sb, enc.toString());
        for (DosisLetal d : res.dosisLetales()) {
            StringBuilder f = new StringBuilder(String.format("  %-8s %12s", Textos.nivel(sigla, d.nivel().etiqueta()),
                    Formato.numero(d.valor())));
            for (Limites l : d.limites()) {
                String txt;
                if (!l.calculables()) {
                    txt = "no calculable";
                } else if (!l.confiables()) {
                    txt = "no confiable (g=" + Formato.decimales(l.g(), 2) + ")";
                } else {
                    txt = Formato.numero(l.inferior()) + " – " + Formato.numero(l.superior());
                }
                f.append(String.format("   %-25s", txt));
            }
            linea(sb, f.toString());
        }
        linea(sb, "");

        linea(sb, "Parámetros (errores estándar sin corrección por heterogeneidad, como el software de referencia):");
        linea(sb, String.format("  %-22s %12s %12s %10s", "", "valor", "EE", "t"));
        linea(sb, String.format("  %-22s %12s %12s %10s", "Intercepto (a)", Formato.decimales(aj.a(), 3),
                Formato.decimales(aj.eeA(), 3), Formato.decimales(aj.a() / aj.eeA(), 3)));
        if (aj.estimaC()) {
            linea(sb, String.format("  %-22s %12s %12s %10s", "Respuesta natural (C)", Formato.decimales(aj.c(), 3),
                    Formato.decimales(aj.eeC(), 3), Formato.decimales(aj.c() / aj.eeC(), 3)));
        } else {
            linea(sb, String.format("  %-22s %12s   %s", "Respuesta natural (C)", Formato.decimales(aj.c(), 3),
                    Textos.de("tratamientoC", aj.tratamientoC())));
        }
        linea(sb, String.format("  %-22s %12s %12s %10s", "Pendiente (b)", Formato.decimales(aj.b(), 3),
                Formato.decimales(aj.eeB(), 3), Formato.decimales(aj.tB(), 3)));
        linea(sb, "");

        linea(sb, "Bondad de ajuste:");
        linea(sb, String.format("  %-14s %7s %7s %10s %10s %8s %10s", "Concentración", "n", "r", "esperado",
                "residuo", "prob.", "res. est."));
        for (BondadAjuste.Fila f : bo.filas()) {
            linea(sb, String.format("  %-14s %7d %7d %10s %10s %8s %10s",
                    f.control() ? "control" : Formato.concentracion(f.dosis()), f.n(), f.r(),
                    Formato.decimales(f.esperado(), 2), Formato.decimales(f.residuo(), 3),
                    Formato.decimales(f.probabilidad(), 3), Formato.decimales(f.residuoEstandarizado(), 3)));
        }
        linea(sb, "  χ² = " + Formato.decimales(bo.chi2(), 4) + "   gl = " + bo.gl()
                + "   H = " + Formato.decimales(bo.h(), 4) + "   p = " + Formato.decimales(bo.p(), 4)
                + "   corrección por heterogeneidad: " + (res.correccionHeterogeneidad() ? "aplicada" : "no aplicada"));
        linea(sb, "");
    }

    private static void comparacion(StringBuilder sb, AnalizadorEnsayo.Resultado r, String sigla) {
        linea(sb, "-".repeat(78));
        linea(sb, "Comparación entre poblaciones");
        linea(sb, "-".repeat(78));
        ComparadorPoblaciones.Resultado c = r.comparacion();
        if (c == null) {
            linea(sb, "  Pruebas de igualdad y paralelismo: " + Textos.de(r.errorComparacion()));
        } else {
        linea(sb, "  Igualdad (misma pendiente e intercepto): χ² = " + Formato.decimales(c.igualdad().chi2(), 2)
                + ", gl = " + c.igualdad().gl() + ", p = " + Formato.decimales(c.igualdad().p(), 3)
                + " → " + (c.igualdad().rechazada() ? "RECHAZADA" : "no rechazada"));
        linea(sb, "  Paralelismo (misma pendiente):            χ² = " + Formato.decimales(c.paralelismo().chi2(), 2)
                + ", gl = " + c.paralelismo().gl() + ", p = " + Formato.decimales(c.paralelismo().p(), 3)
                + " → " + (c.paralelismo().rechazada() ? "RECHAZADA" : "no rechazada"));
        }
        if (!r.razones().isEmpty()) {
            linea(sb, "  Razones respecto de la primera población (CL base / CL población, IC 95 %):");
            for (RazonDosisLetal rz : r.razones()) {
                linea(sb, String.format("    %-16s %-8s %8s  (%s – %s)%s", rz.poblacion(), Textos.nivel(sigla, rz.nivel().etiqueta()),
                        Formato.decimales(rz.razon(), 3), Formato.decimales(rz.inferior(), 3),
                        Formato.decimales(rz.superior(), 3), rz.significativa() ? "  *" : ""));
            }
            linea(sb, "    * el IC no incluye 1: las CL difieren.");
        }
        linea(sb, "");
    }

    private static void resistencia(StringBuilder sb, AnalizadorEnsayo.Resultado r, String sigla, String unidad) {
        var ref = r.ensayo().referencia();
        linea(sb, "-".repeat(78));
        linea(sb, "Diagnóstico de resistencia — referencia: " + ref.nombre());
        linea(sb, "Criterio: Castro-Janer et al. (2011); \"distinta\" según " + Textos.de("criterio", r.ensayo().criterio()));
        linea(sb, "-".repeat(78));
        if (r.errorReferencia() != null) {
            linea(sb, "  No se pudo usar la referencia: " + Textos.de(r.errorReferencia()));
            return;
        }
        if (r.diagnosticoSinLog10()) {
            linea(sb, "  El diagnóstico de resistencia requiere log10 de la concentración.");
            return;
        }
        for (Map.Entry<String, DiagnosticoResistencia.Resultado> en : r.diagnosticos().entrySet()) {
            DiagnosticoResistencia.Resultado d = en.getValue();
            linea(sb, "  Población " + en.getKey() + ": " + Textos.de("clasificacion", d.clasificacion()).toUpperCase(Textos.LOCALE));
            for (RazonResistencia rr : d.razones()) {
                String etiqueta = "RR" + (rr.nivel().probit9() ? " " + Textos.texto("ui.nivelProbit9") : rr.nivel().etiqueta());
                linea(sb, "    " + etiqueta + " = " + Formato.numero(rr.clPoblacion()) + " / "
                        + Formato.numero(rr.clReferencia()) + " = " + Formato.decimales(rr.rr(), 3));
                if (rr.icCorregido() != null) {
                    linea(sb, "      IC 95 % corregido por H: " + Formato.decimales(rr.icCorregido().inferior(), 3) + " – "
                            + Formato.decimales(rr.icCorregido().superior(), 3));
                }
                if (rr.icSinH() != null) {
                    linea(sb, "      IC 95 % sin corrección por heterogeneidad: " + Formato.decimales(rr.icSinH().inferior(), 3) + " – "
                            + Formato.decimales(rr.icSinH().superior(), 3));
                }
                if (rr.limitesPoblacion() != null && rr.limitesReferencia() != null) {
                    linea(sb, "      " + Textos.nivel(sigla, rr.nivel().etiqueta()) + " población IC 95 %: "
                            + Formato.numero(rr.limitesPoblacion().inferior()) + " – " + Formato.numero(rr.limitesPoblacion().superior())
                            + unidad + "; referencia: " + Formato.numero(rr.limitesReferencia().inferior()) + " – "
                            + Formato.numero(rr.limitesReferencia().superior()) + unidad
                            + (Boolean.TRUE.equals(rr.superpuestos()) ? " (se superponen)" : " (no se superponen)"));
                }
            }
            if (!d.criteriosCoinciden()) {
                linea(sb, "    ¡" + Textos.texto("resistencia.criteriosDifieren") + "!");
            }
            if (d.referenciaPublicada()) {
                linea(sb, "    " + Textos.texto("resistencia.publicada"));
            }
            if (d.soloPorRr()) {
                linea(sb, "    " + Textos.texto("resistencia.sinIcReferencia"));
            }
        }
        linea(sb, "");
    }

    private static void campo(StringBuilder sb, String nombre, String valor) {
        if (valor != null && !valor.isBlank()) {
            linea(sb, String.format("%-22s %s", nombre + ":", valor));
        }
    }

    private static void linea(StringBuilder sb, String s) {
        sb.append(s).append(System.lineSeparator());
    }
}
