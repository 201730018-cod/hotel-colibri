package mx.hotelcolibri.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;

import mx.hotelcolibri.api.soap.DivisasClient;
import mx.hotelcolibri.api.soap.PagosClient;

/** Configura un cliente SOAP por servicio, cada uno con su propio marshaller y URL. */
@Configuration
public class SoapConfig {

    @Bean
    public DivisasClient divisasClient(@Value("${soap.divisas.url}") String url) {
        DivisasClient client = new DivisasClient();
        Jaxb2Marshaller marshaller = marshaller("mx.hotelcolibri.soap.divisas");
        client.setDefaultUri(url);
        client.setMarshaller(marshaller);
        client.setUnmarshaller(marshaller);
        return client;
    }

    @Bean
    public PagosClient pagosClient(@Value("${soap.pagos.url}") String url) {
        PagosClient client = new PagosClient();
        Jaxb2Marshaller marshaller = marshaller("mx.hotelcolibri.soap.pagos");
        client.setDefaultUri(url);
        client.setMarshaller(marshaller);
        client.setUnmarshaller(marshaller);
        return client;
    }

    private static Jaxb2Marshaller marshaller(String paquete) {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath(paquete);
        try {
            marshaller.afterPropertiesSet();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo crear el marshaller para " + paquete, e);
        }
        return marshaller;
    }
}
