package mx.hotelcolibri.api.error;

/** Un servicio SOAP está apagado o no respondió (se traduce a 503). */
public class ServicioNoDisponibleException extends RuntimeException {

    private final String servicio;

    public ServicioNoDisponibleException(String servicio) {
        super("El servicio de " + servicio + " no está disponible");
        this.servicio = servicio;
    }

    public String getServicio() { return servicio; }
}
