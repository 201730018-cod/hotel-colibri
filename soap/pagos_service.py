"""
Servicio SOAP de pagos y facturación - Hotel Colibrí
Contrato (sección 5.2 del proyecto):
  Archivo y puerto : pagos_service.py · puerto 8002 · WSDL en http://localhost:8002/?wsdl
  Espacio de nombres: tns="http://hotelcolibri.mx/pagos" · name="Pagos" · clase PagosService

Operaciones:
  autorizarPago(referencia, monto, moneda, tokenTarjeta) -> folio del pago (PAG-000001)
      Faults: Client.MontoInvalido, Client.MonedaNoSoportada, Client.TokenInvalido,
              Client.PagoRechazado, Client.PagoDuplicado
  consultarPago(folioPago)                -> APROBADO o REEMBOLSADO        Faults: Client.PagoInexistente
  reembolsarPago(folioPago)               -> true (xs:boolean)             Faults: Client.PagoInexistente,
                                                                                    Client.PagoYaReembolsado
  emitirFactura(folioPago, rfc, razonSocial) -> folio de factura (FAC-000001)
      Faults: Client.PagoInexistente, Client.PagoNoFacturable, Client.RfcInvalido, Client.FacturaDuplicada

Los datos se guardan en memoria (diccionarios). No se usan números de tarjeta, solo tokens de prueba.
"""
from decimal import Decimal
import logging
import re

from spyne import Application, rpc, ServiceBase, Unicode, Decimal as XsDecimal, Boolean, Fault
from spyne.protocol.soap import Soap11
from spyne.server.wsgi import WsgiApplication

TNS = "http://hotelcolibri.mx/pagos"
PUERTO = 8002

MONEDAS = {"MXN", "USD", "EUR", "CAD"}

# Tokens de prueba (como una pasarela en modo de pruebas)
TOKEN_APROBADO = "tok_aprobada"
TOKENS_RECHAZADOS = {
    "tok_fondos_insuficientes": "Fondos insuficientes",
    "tok_rechazada": "Tarjeta rechazada por el banco emisor",
}

APROBADO = "APROBADO"
REEMBOLSADO = "REEMBOLSADO"

# RFC: 3 o 4 letras, 6 dígitos y 3 caracteres alfanuméricos (ej. XAXX010101000)
RFC_REGEX = re.compile(r"^[A-ZÑ&]{3,4}\d{6}[A-Z0-9]{3}$")

# ---- Almacenamiento en memoria ----
pagos = {}          # folioPago -> {referencia, monto, moneda, estado}
facturas = {}       # folioFactura -> {folioPago, rfc, razonSocial}
_contador = {"pago": 0, "factura": 0}

Texto = Unicode(min_occurs=1, nillable=False)
Monto = XsDecimal(min_occurs=1, nillable=False)


def _siguiente_folio(tipo, prefijo):
    _contador[tipo] += 1
    return f"{prefijo}-{_contador[tipo]:06d}"


def _buscar_pago(folio_pago):
    if folio_pago not in pagos:
        raise Fault(faultcode="Client.PagoInexistente",
                    faultstring=f"El pago {folio_pago} no existe")
    return pagos[folio_pago]


class PagosService(ServiceBase):

    @rpc(Texto, Monto, Texto, Texto, _returns=Unicode)
    def autorizarPago(ctx, referencia, monto, moneda, tokenTarjeta):
        # 1) Validación de datos
        if monto is None or monto <= 0:
            raise Fault(faultcode="Client.MontoInvalido",
                        faultstring=f"El monto {monto} no es válido: debe ser mayor que cero")
        moneda = (moneda or "").strip().upper()
        if moneda not in MONEDAS:
            raise Fault(faultcode="Client.MonedaNoSoportada",
                        faultstring=f"La moneda '{moneda}' no está soportada. "
                                    f"Monedas disponibles: {', '.join(sorted(MONEDAS))}")
        if tokenTarjeta != TOKEN_APROBADO and tokenTarjeta not in TOKENS_RECHAZADOS:
            raise Fault(faultcode="Client.TokenInvalido",
                        faultstring=f"El token de tarjeta '{tokenTarjeta}' no es válido")

        # 2) Regla: una referencia no puede tener dos pagos aprobados
        if any(p["referencia"] == referencia and p["estado"] == APROBADO for p in pagos.values()):
            raise Fault(faultcode="Client.PagoDuplicado",
                        faultstring=f"La referencia {referencia} ya tiene un pago aprobado")

        # 3) Autorización simulada
        if tokenTarjeta in TOKENS_RECHAZADOS:
            raise Fault(faultcode="Client.PagoRechazado",
                        faultstring=f"Pago rechazado: {TOKENS_RECHAZADOS[tokenTarjeta]}")

        folio = _siguiente_folio("pago", "PAG")
        pagos[folio] = {"referencia": referencia, "monto": Decimal(monto),
                        "moneda": moneda, "estado": APROBADO}
        logging.info("Pago aprobado %s · %s · %s %s", folio, referencia, monto, moneda)
        return folio

    @rpc(Texto, _returns=Unicode)
    def consultarPago(ctx, folioPago):
        return _buscar_pago(folioPago)["estado"]

    @rpc(Texto, _returns=Boolean)
    def reembolsarPago(ctx, folioPago):
        pago = _buscar_pago(folioPago)
        if pago["estado"] == REEMBOLSADO:
            raise Fault(faultcode="Client.PagoYaReembolsado",
                        faultstring=f"El pago {folioPago} ya fue reembolsado")
        pago["estado"] = REEMBOLSADO
        logging.info("Pago reembolsado %s", folioPago)
        return True

    @rpc(Texto, Texto, Texto, _returns=Unicode)
    def emitirFactura(ctx, folioPago, rfc, razonSocial):
        pago = _buscar_pago(folioPago)
        rfc = (rfc or "").strip().upper()
        if not RFC_REGEX.match(rfc):
            raise Fault(faultcode="Client.RfcInvalido",
                        faultstring=f"El RFC '{rfc}' no tiene un formato válido "
                                    f"(3 o 4 letras, 6 dígitos y 3 caracteres alfanuméricos)")
        if pago["estado"] != APROBADO:
            raise Fault(faultcode="Client.PagoNoFacturable",
                        faultstring=f"El pago {folioPago} está {pago['estado']} y no se puede facturar")
        if any(f["folioPago"] == folioPago for f in facturas.values()):
            raise Fault(faultcode="Client.FacturaDuplicada",
                        faultstring=f"El pago {folioPago} ya tiene una factura emitida")

        folio = _siguiente_folio("factura", "FAC")
        facturas[folio] = {"folioPago": folioPago, "rfc": rfc, "razonSocial": razonSocial}
        logging.info("Factura emitida %s para el pago %s", folio, folioPago)
        return folio


application = Application([PagosService], tns=TNS, name="Pagos",
                          in_protocol=Soap11(validator="lxml"),
                          out_protocol=Soap11())

wsgi_application = WsgiApplication(application)

if __name__ == "__main__":
    from wsgiref.simple_server import make_server

    logging.basicConfig(level=logging.INFO)
    # Los Faults son errores esperados del negocio: no se imprime su traza completa
    logging.getLogger("spyne.application.server").setLevel(logging.CRITICAL)

    server = make_server("0.0.0.0", PUERTO, wsgi_application)
    print(f"Servicio de pagos escuchando en http://localhost:{PUERTO}")
    print(f"WSDL disponible en http://localhost:{PUERTO}/?wsdl")
    server.serve_forever()
