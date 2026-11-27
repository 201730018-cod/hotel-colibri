package mx.hotelcolibri.api.soap;

import jakarta.xml.bind.JAXBElement;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.client.core.support.WebServiceGatewaySupport;
import org.springframework.ws.soap.client.SoapFaultClientException;
import org.springframework.ws.soap.client.core.SoapActionCallback;

import mx.hotelcolibri.api.error.ServicioNoDisponibleException;
import mx.hotelcolibri.api.error.SoapFaultException;

/**
 * Base de los clientes SOAP: manda la petición generada desde el WSDL y traduce
 * los errores técnicos (Fault, servicio caído) a excepciones propias de la API.
 */
public abstract class SoapClientSupport extends WebServiceGatewaySupport {

    private final String nombreServicio;

    protected SoapClientSupport(String nombreServicio) {
        this.nombreServicio = nombreServicio;
    }

    @SuppressWarnings("unchecked")
    protected <T> T llamar(JAXBElement<?> peticion, String soapAction) {
        try {
            JAXBElement<T> respuesta = (JAXBElement<T>) getWebServiceTemplate()
                    .marshalSendAndReceive(peticion, new SoapActionCallback(soapAction));
            return respuesta.getValue();
        } catch (SoapFaultClientException e) {
            String codigo = e.getFaultCode() != null ? e.getFaultCode().getLocalPart() : "Server";
            throw new SoapFaultException(nombreServicio, codigo, e.getFaultStringOrReason());
        } catch (WebServiceIOException e) {
            throw new ServicioNoDisponibleException(nombreServicio);
        }
    }
}
