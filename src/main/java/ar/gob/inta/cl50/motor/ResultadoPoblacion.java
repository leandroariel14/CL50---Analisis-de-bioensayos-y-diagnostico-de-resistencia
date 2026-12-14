package ar.gob.inta.cl50.motor;

import ar.gob.inta.cl50.datos.NivelLetal;
import ar.gob.inta.cl50.datos.OpcionesAnalisis;
import ar.gob.inta.cl50.motor.ajuste.DatosPreparados;
import ar.gob.inta.cl50.motor.ajuste.ResultadoAjuste;
import ar.gob.inta.cl50.motor.bondad.BondadAjuste;
import ar.gob.inta.cl50.motor.dosisletal.CalculadorDosisLetal;
import ar.gob.inta.cl50.motor.dosisletal.DosisLetal;
import ar.gob.inta.cl50.motor.modelo.Enlace;

import java.util.List;
import java.util.Optional;

/**
 * Todo lo calculado para una población. Es inmutable: la interfaz y el informe solo lo leen.
 *
 * @param nombre                    nombre de la población
 * @param opciones                  opciones usadas
 * @param datos                     datos tal como entraron al ajuste
 * @param ajuste                    parámetros y covarianzas (sin H)
 * @param bondad                    χ², gl, H, p y residuos
 * @param correccionHeterogeneidad  si se aplicó la corrección por H a los límites
 * @param dosisLetales              CL pedidas en las opciones, con sus límites
 * @param advertencias              advertencias para el usuario
 */
public record ResultadoPoblacion(
        String nombre,
        OpcionesAnalisis opciones,
        DatosPreparados datos,
        ResultadoAjuste ajuste,
        BondadAjuste bondad,
        boolean correccionHeterogeneidad,
        List<DosisLetal> dosisLetales,
        List<Advertencia> advertencias) {

    public ResultadoPoblacion {
        dosisLetales = List.copyOf(dosisLetales);
        advertencias = List.copyOf(advertencias);
    }

    /** Enlace (probit/logit) usado. */
    public Enlace enlace() {
        return Enlace.de(opciones.modelo());
    }

    /** Calculador de CL con la misma corrección por heterogeneidad que este resultado. */
    public CalculadorDosisLetal calculador() {
        return new CalculadorDosisLetal(ajuste, enlace(), opciones.log10(), correccionHeterogeneidad,
                bondad.h(), bondad.gl());
    }

    /** CL de un nivel: la ya calculada si está en las opciones, o la calcula. */
    public DosisLetal dosisLetal(NivelLetal nivel) {
        return dosisLetales.stream().filter(d -> d.nivel().equals(nivel)).findFirst()
                .orElseGet(() -> calculador().calcular(nivel, opciones.nivelesConfianza()));
    }

    /** CL de un nivel con límites a los niveles de confianza dados. */
    public DosisLetal dosisLetal(NivelLetal nivel, List<Double> nivelesConfianza) {
        return calculador().calcular(nivel, nivelesConfianza);
    }

    /** ¿Hay una advertencia de este tipo? */
    public boolean tieneAdvertencia(CodigoAdvertencia codigo) {
        return advertencias.stream().anyMatch(a -> a.codigo() == codigo);
    }

    /** Primera advertencia de un tipo, si la hay. */
    public Optional<Advertencia> advertencia(CodigoAdvertencia codigo) {
        return advertencias.stream().filter(a -> a.codigo() == codigo).findFirst();
    }
}
