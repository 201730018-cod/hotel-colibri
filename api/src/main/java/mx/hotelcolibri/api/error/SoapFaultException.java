package mx.hotelcolibri.api.error;

/**
 * Un servicio SOAP respondió con un Fault (por ejemplo Client.MonedaNoSoportada).
 * El código del Fault decide el código HTTP en {@link GlobalExceptionHandler}.
 */
public class SoapFaultException extends RuntimeException {

    private final String servicio;
    private final String codigoFault;

    public SoapFaultException(String servicio, String codigoFault, String mensaje) {
        super(mensaje);
        this.servicio = servicio;
        this.codigoFault = codigoFault;
    }

    public String getServicio() { return servicio; }

    /** Código sin prefijo de espacio de nombres, ej. "Client.MonedaNoSoportada". */
    public String getCodigoFault() { return codigoFault; }
}
