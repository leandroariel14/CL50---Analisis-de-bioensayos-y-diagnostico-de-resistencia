package ar.gob.inta.cl50.cli;

import ar.gob.inta.cl50.datos.Ensayo;

/** Da acceso a las pruebas de otros paquetes al ensayo de ejemplo de la línea de comandos. */
public final class EjemploAcceso {

    private EjemploAcceso() {
    }

    public static Ensayo ejemplo() {
        return LineaDeComandos.ejemplo();
    }
}
