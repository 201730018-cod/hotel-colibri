"""
Servicio SOAP de divisas - Hotel Colibrí
Contrato (sección 5.1 del proyecto):
  Archivo y puerto : divisas_service.py · puerto 8001 · WSDL en http://localhost:8001/?wsdl
  Espacio de nombres: tns="http://hotelcolibri.mx/divisas" · name="Divisas" · clase DivisasService

Operaciones:
  listarMonedas()                         -> Array(Unicode)
  obtenerTipoCambio(origen, destino)      -> xs:decimal (6 decimales)   Faults: Client.MonedaNoSoportada
  convertir(monto, origen, destino)       -> xs:decimal (2 decimales)   Faults: Client.MonedaNoSoportada,
                                                                                 Client.MontoInvalido
"""
from decimal import Decimal, ROUND_HALF_UP
import logging

from spyne import Application, rpc, ServiceBase, Unicode, Decimal as XsDecimal, Array, Fault
from spyne.protocol.soap import Soap11
from spyne.server.wsgi import WsgiApplication

TNS = "http://hotelcolibri.mx/divisas"
PUERTO = 8001

# Tasas fijas (ficticias) del documento: pesos mexicanos por unidad de cada moneda.
TASAS_MXN = {
    "MXN": Decimal("1.00"),
    "USD": Decimal("18.00"),
    "EUR": Decimal("21.00"),
    "CAD": Decimal("13.00"),
}

DOS_DECIMALES = Decimal("0.01")
SEIS_DECIMALES = Decimal("0.000001")

# Tipos obligatorios en el WSDL (minOccurs=1, no nulos)
Moneda = Unicode(min_occurs=1, nillable=False)
Monto = XsDecimal(min_occurs=1, nillable=False)


def _tasa(codigo):
    """Regresa la tasa de la moneda o lanza Client.MonedaNoSoportada."""
    codigo_normalizado = (codigo or "").strip().upper()
    if codigo_normalizado not in TASAS_MXN:
        raise Fault(faultcode="Client.MonedaNoSoportada",
                    faultstring=f"La moneda '{codigo}' no está soportada. "
                                f"Monedas disponibles: {', '.join(TASAS_MXN)}")
    return TASAS_MXN[codigo_normalizado]


class DivisasService(ServiceBase):

    @rpc(_returns=Array(Unicode))
    def listarMonedas(ctx):
        return list(TASAS_MXN.keys())

    @rpc(Moneda, Moneda, _returns=XsDecimal(fraction_digits=6))
    def obtenerTipoCambio(ctx, origen, destino):
        # Unidades de destino por 1 unidad de origen
        tipo = _tasa(origen) / _tasa(destino)
        return tipo.quantize(SEIS_DECIMALES, rounding=ROUND_HALF_UP)

    @rpc(Monto, Moneda, Moneda, _returns=XsDecimal(fraction_digits=2))
    def convertir(ctx, monto, origen, destino):
        tasa_origen = _tasa(origen)
        tasa_destino = _tasa(destino)
        if monto is None or monto <= 0:
            raise Fault(faultcode="Client.MontoInvalido",
                        faultstring=f"El monto {monto} no es válido: debe ser mayor que cero")
        # Regla del documento: monto × tasa(origen) ÷ tasa(destino), 2 decimales, medio hacia arriba
        resultado = monto * tasa_origen / tasa_destino
        return resultado.quantize(DOS_DECIMALES, rounding=ROUND_HALF_UP)


application = Application([DivisasService], tns=TNS, name="Divisas",
                          in_protocol=Soap11(validator="lxml"),
                          out_protocol=Soap11())

wsgi_application = WsgiApplication(application)

if __name__ == "__main__":
    from wsgiref.simple_server import make_server

    logging.basicConfig(level=logging.INFO)
    # Los Faults son errores esperados del negocio: no se imprime su traza completa
    logging.getLogger("spyne.application.server").setLevel(logging.CRITICAL)

    server = make_server("0.0.0.0", PUERTO, wsgi_application)
    print(f"Servicio de divisas escuchando en http://localhost:{PUERTO}")
    print(f"WSDL disponible en http://localhost:{PUERTO}/?wsdl")
    server.serve_forever()
