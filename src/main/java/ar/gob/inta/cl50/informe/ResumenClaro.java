package ar.gob.inta.cl50.informe;

import ar.gob.inta.cl50.datos.DatosGenerales;
import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.motor.AnalizadorEnsayo;
import ar.gob.inta.cl50.motor.CodigoAdvertencia;
import ar.gob.inta.cl50.motor.ResultadoPoblacion;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.Limites;
import ar.gob.inta.cl50.motor.resistencia.DiagnosticoResistencia;
import ar.gob.inta.cl50.motor.resistencia.RazonResistencia;
import ar.gob.inta.cl50.textos.Textos;

import java.util.ArrayList;
import java.util.List;

/**
 * Resumen de los resultados en lenguaje claro (ESPECIFICACION §8.3). Lo usan el panel de
 * resultados y el informe PDF, así dicen exactamente lo mismo.
 */
public final class ResumenClaro {

    private ResumenClaro() {
    }

    /** Un párrafo por población (o por error) y, si hay referencia, uno por diagnóstico. */
    public static List<String> de(AnalizadorEnsayo.Resultado r) {
        List<String> parrafos = new ArrayList<>();
        DatosGenerales dg = r.ensayo().datosGenerales();
        String sigla = sigla(dg);
        String unidad = unidad(dg);
        for (AnalizadorEnsayo.ResultadoOError ro : r.poblaciones()) {
            parrafos.add(ro.ok() ? poblacion(ro.resultado(), sigla, unidad)
                    : Textos.texto("resumen.error", ro.nombre(),
                            Textos.texto("error." + ro.error().codigo().name(), ro.error().parametros().toArray())));
        }
        for (var e : r.diagnosticos().entrySet()) {
            parrafos.add(diagnostico(e.getKey(), e.getValue(), r.ensayo().referencia().nombre(), sigla, unidad));
        }
        return parrafos;
    }

    /** Párrafo de una población. */
    public static String poblacion(ResultadoPoblacion res, String sigla, String unidad) {
        StringBuilder sb = new StringBuilder();
        DosisLetal cl50 = res.dosisLetal(NivelLetal.CL50);
        Limites l95 = cl50.limitesA(0.95).orElse(null);
        String ic = l95 != null && l95.confiables()
                ? Textos.texto("resumen.ic", Formato.numero(l95.inferior()), Formato.numero(l95.superior()))
                : Textos.texto("resumen.sinIc");
        sb.append(Textos.texto("resumen.cl50", sigla, res.nombre(), Formato.numero(cl50.valor()), unidad, ic));
        sb.append(' ').append(Textos.texto("resumen.pendiente", Formato.decimales(res.ajuste().b(), 2),
                Formato.decimales(res.ajuste().eeB(), 2)));
        if (res.tieneAdvertencia(CodigoAdvertencia.PENDIENTE_NO_SIGNIFICATIVA)) {
            sb.append(' ').append(Textos.texto("resumen.pendienteNoSignificativa", sigla));
            return sb.toString();
        }
        boolean malAjuste = res.tieneAdvertencia(CodigoAdvertencia.AJUSTE_DEFICIENTE);
        if (res.correccionHeterogeneidad()) {
            sb.append(' ').append(Textos.texto(malAjuste ? "resumen.heterogeneidadSignificativa"
                    : "resumen.heterogeneidad", Formato.decimales(res.bondad().h(), 2)));
        } else if (res.bondad().tieneGradosDeLibertad()) {
            sb.append(' ').append(Textos.texto(malAjuste ? "resumen.ajusteMalo" : "resumen.ajusteBueno"));
        }
        return sb.toString();
    }

    private static String diagnostico(String nombre, DiagnosticoResistencia.Resultado d, String referencia,
                                      String sigla, String unidad) {
        RazonResistencia rr = d.rr50();
        RazonResistencia.Intervalo ic = rr.icCorregido();
        String clas = Textos.de("clasificacion", d.clasificacion()).toLowerCase(Textos.LOCALE);
        if (d.soloPorRr()) {
            return Textos.texto("resumen.diagnosticoSoloRr", nombre, referencia, sigla,
                    Formato.numero(rr.clReferencia()), unidad, Formato.numero(rr.clPoblacion()),
                    Formato.decimales(rr.rr(), 2), clas);
        }
        String texto = Textos.texto("resumen.diagnostico", nombre, referencia, sigla,
                Formato.numero(rr.clReferencia()), unidad, Formato.decimales(rr.rr(), 2),
                ic == null ? "—" : Formato.decimales(ic.inferior(), 2), ic == null ? "—" : Formato.decimales(ic.superior(), 2),
                clas, Textos.de("criterio", d.criterio()));
        if (!d.criteriosCoinciden()) {
            texto += " " + Textos.texto("resistencia.criteriosDifieren");
        }
        if (d.referenciaPublicada()) {
            texto += " " + Textos.texto("resistencia.publicada");
        }
        return texto;
    }

    /** "CL" o "DL" según el tipo de magnitud. */
    public static String sigla(DatosGenerales dg) {
        return dg == null || dg.tipoMagnitud() == null ? "CL" : dg.tipoMagnitud().sigla();
    }

    /** Unidad o texto vacío. */
    public static String unidad(DatosGenerales dg) {
        return dg == null || dg.unidad() == null ? "" : dg.unidad().strip();
    }
}
