package mx.hotelcolibri.api.soap;

import java.math.BigDecimal;

import mx.hotelcolibri.soap.pagos.*;

/** Cliente del servicio SOAP de pagos y facturación, construido con las clases generadas de pagos.wsdl. */
public class PagosClient extends SoapClientSupport {

    private final ObjectFactory factory = new ObjectFactory();

    public PagosClient() {
        super("pagos");
    }

    public String autorizarPago(String referencia, BigDecimal monto, String moneda, String tokenTarjeta) {
        AutorizarPago req = new AutorizarPago();
        req.setReferencia(referencia);
        req.setMonto(monto);
        req.setMoneda(moneda);
        req.setTokenTarjeta(tokenTarjeta);
        AutorizarPagoResponse res = llamar(factory.createAutorizarPago(req), "autorizarPago");
        return res.getAutorizarPagoResult();
    }

    public String consultarPago(String folioPago) {
        ConsultarPago req = new ConsultarPago();
        req.setFolioPago(folioPago);
        ConsultarPagoResponse res = llamar(factory.createConsultarPago(req), "consultarPago");
        return res.getConsultarPagoResult();
    }

    public boolean reembolsarPago(String folioPago) {
        ReembolsarPago req = new ReembolsarPago();
        req.setFolioPago(folioPago);
        ReembolsarPagoResponse res = llamar(factory.createReembolsarPago(req), "reembolsarPago");
        return Boolean.TRUE.equals(res.isReembolsarPagoResult());
    }

    public String emitirFactura(String folioPago, String rfc, String razonSocial) {
        EmitirFactura req = new EmitirFactura();
        req.setFolioPago(folioPago);
        req.setRfc(rfc);
        req.setRazonSocial(razonSocial);
        EmitirFacturaResponse res = llamar(factory.createEmitirFactura(req), "emitirFactura");
        return res.getEmitirFacturaResult();
    }
}
