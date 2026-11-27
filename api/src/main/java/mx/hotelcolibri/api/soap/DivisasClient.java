package mx.hotelcolibri.api.soap;

import java.math.BigDecimal;
import java.util.List;

import mx.hotelcolibri.soap.divisas.*;

/** Cliente del servicio SOAP de divisas, construido con las clases generadas de divisas.wsdl. */
public class DivisasClient extends SoapClientSupport {

    private final ObjectFactory factory = new ObjectFactory();

    public DivisasClient() {
        super("divisas");
    }

    public List<String> listarMonedas() {
        ListarMonedasResponse res = llamar(factory.createListarMonedas(new ListarMonedas()), "listarMonedas");
        return res.getListarMonedasResult() == null ? List.of() : res.getListarMonedasResult().getString();
    }

    public BigDecimal obtenerTipoCambio(String origen, String destino) {
        ObtenerTipoCambio req = new ObtenerTipoCambio();
        req.setOrigen(origen);
        req.setDestino(destino);
        ObtenerTipoCambioResponse res = llamar(factory.createObtenerTipoCambio(req), "obtenerTipoCambio");
        return res.getObtenerTipoCambioResult();
    }

    public BigDecimal convertir(BigDecimal monto, String origen, String destino) {
        Convertir req = new Convertir();
        req.setMonto(monto);
        req.setOrigen(origen);
        req.setDestino(destino);
        ConvertirResponse res = llamar(factory.createConvertir(req), "convertir");
        return res.getConvertirResult();
    }
}
