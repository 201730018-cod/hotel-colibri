package mx.hotelcolibri.api.service;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import mx.hotelcolibri.api.error.ApiException;
import mx.hotelcolibri.api.soap.DivisasClient;
import mx.hotelcolibri.api.soap.PagosClient;
import mx.hotelcolibri.api.entity.EstadoReserva;
import mx.hotelcolibri.api.dto.FacturaRequest;
import mx.hotelcolibri.api.dto.PagoRequest;
import mx.hotelcolibri.api.entity.Reserva;
import mx.hotelcolibri.api.repository.ReservaRepository;

/**
 * Ciclo de vida de una reserva (sección 6.3): pagar, facturar, cancelar, registrar llegada y salida.
 *
 *   PENDIENTE  --pagar-->         CONFIRMADA   (Divisas.convertir + Pagos.autorizarPago)
 *   PENDIENTE  --cancelar-->      CANCELADA
 *   CONFIRMADA --cancelar-->      CANCELADA    (Pagos.reembolsarPago)
 *   CONFIRMADA --llegada-->       EN_CURSO
 *   EN_CURSO   --salida-->        FINALIZADA
 *   CONFIRMADA, EN_CURSO, FINALIZADA --facturar--> (sin cambio)  (Pagos.emitirFactura)
 *
 * Cualquier otra transición se rechaza con 409 Conflict.
 *
 * Los métodos que llaman a servicios SOAP NO son @Transactional a propósito: no se debe tener abierta
 * una transacción de base de datos mientras se espera a un servicio externo. El guardado final usa
 * saveAndFlush, que confirma en ese momento, para poder compensar si falla.
 */
@Service
public class CicloReservaService {

    private static final Logger log = LoggerFactory.getLogger(CicloReservaService.class);
    private static final String MXN = "MXN";
    private static final Set<EstadoReserva> FACTURABLES =
            EnumSet.of(EstadoReserva.CONFIRMADA, EstadoReserva.EN_CURSO, EstadoReserva.FINALIZADA);

    private final ReservaRepository reservas;
    private final ReservaService reservaService;
    private final DivisasClient divisas;
    private final PagosClient pagos;

    public CicloReservaService(ReservaRepository reservas, ReservaService reservaService,
                               DivisasClient divisas, PagosClient pagos) {
        this.reservas = reservas;
        this.reservaService = reservaService;
        this.divisas = divisas;
        this.pagos = pagos;
    }

    /**
     * Composición de servicios: pagar una reserva.
     * 1) Verificar que esté PENDIENTE. 2) Si la moneda no es MXN, convertir el total con Divisas.convertir.
     * 3) Cobrar con Pagos.autorizarPago usando la referencia RES-{id}.
     * 4) Guardar folio, moneda y monto pagado, y cambiar el estado a CONFIRMADA.
     * Si cualquier paso falla, la reserva sigue PENDIENTE y el cliente recibe un error claro.
     */
    public Reserva pagar(Long id, PagoRequest req) {
        // Paso 1
        Reserva r = reservaService.obtener(id);
        if (r.getEstado() != EstadoReserva.PENDIENTE) {
            throw transicionInvalida(r, "pagar");
        }

        // Paso 2
        String moneda = req.moneda().trim().toUpperCase();
        BigDecimal monto = MXN.equals(moneda)
                ? r.getTotalMxn()
                : divisas.convertir(r.getTotalMxn(), MXN, moneda);

        // Paso 3 (si el servicio de pagos lanza un Fault, la reserva sigue PENDIENTE: aún no se guardó nada)
        String folioPago = pagos.autorizarPago(r.getCodigo(), monto, moneda, req.tokenTarjeta().trim());

        // Paso 4
        r.setFolioPago(folioPago);
        r.setMonedaPago(moneda);
        r.setMontoPagado(monto);
        r.setEstadoPago("APROBADO");
        r.setEstado(EstadoReserva.CONFIRMADA);
        try {
            return reservas.saveAndFlush(r);
        } catch (RuntimeException e) {
            // El cobro ya se aprobó pero no se pudo guardar: compensación -> reembolsar el pago
            log.error("No se pudo guardar el pago {} de la reserva {}. Se reembolsa el cobro.", folioPago, r.getCodigo(), e);
            compensarPago(folioPago, r.getCodigo());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo registrar el pago",
                    "El cobro fue revertido porque no se pudo guardar la reserva. Intente de nuevo.");
        }
    }

    /** Facturar una reserva pagada, una sola vez (regla 8). */
    public Reserva facturar(Long id, FacturaRequest req) {
        Reserva r = reservaService.obtener(id);
        if (!FACTURABLES.contains(r.getEstado())) {
            throw transicionInvalida(r, "facturar");
        }
        if (r.getFolioFactura() != null) {
            throw ApiException.conflicto("Factura duplicada",
                    "La reserva " + r.getCodigo() + " ya fue facturada con el folio " + r.getFolioFactura());
        }
        String folioFactura = pagos.emitirFactura(r.getFolioPago(), req.rfc().trim().toUpperCase(), req.razonSocial().trim());
        r.setFolioFactura(folioFactura);
        return reservas.saveAndFlush(r);
    }

    /** Cancelar: una reserva PENDIENTE se cancela sin más; una CONFIRMADA reembolsa el pago (regla 9). */
    public Reserva cancelar(Long id) {
        Reserva r = reservaService.obtener(id);
        switch (r.getEstado()) {
            case PENDIENTE -> r.setEstado(EstadoReserva.CANCELADA);
            case CONFIRMADA -> {
                // Primero se reembolsa: si el servicio de pagos falla, la reserva sigue CONFIRMADA
                pagos.reembolsarPago(r.getFolioPago());
                r.setEstadoPago(pagos.consultarPago(r.getFolioPago()));   // REEMBOLSADO
                r.setEstado(EstadoReserva.CANCELADA);
            }
            default -> throw transicionInvalida(r, "cancelar");
        }
        return reservas.saveAndFlush(r);
    }

    /** Registrar llegada (check-in): CONFIRMADA -> EN_CURSO. */
    public Reserva registrarLlegada(Long id) {
        return cambiarEstado(id, EstadoReserva.CONFIRMADA, EstadoReserva.EN_CURSO, "registrar la llegada de");
    }

    /** Registrar salida (check-out): EN_CURSO -> FINALIZADA. */
    public Reserva registrarSalida(Long id) {
        return cambiarEstado(id, EstadoReserva.EN_CURSO, EstadoReserva.FINALIZADA, "registrar la salida de");
    }

    /** Consulta el estado del pago directamente en el servicio de pagos (consultarPago). */
    public Reserva consultarPago(Long id) {
        Reserva r = reservaService.obtener(id);
        if (r.getFolioPago() == null) {
            throw ApiException.noEncontrado("La reserva " + r.getCodigo() + " no tiene un pago registrado");
        }
        String estado = pagos.consultarPago(r.getFolioPago());
        if (!estado.equals(r.getEstadoPago())) {
            r.setEstadoPago(estado);
            r = reservas.saveAndFlush(r);
        }
        return r;
    }

    private Reserva cambiarEstado(Long id, EstadoReserva desde, EstadoReserva hacia, String accion) {
        Reserva r = reservaService.obtener(id);
        if (r.getEstado() != desde) {
            throw transicionInvalida(r, accion);
        }
        r.setEstado(hacia);
        return reservas.saveAndFlush(r);
    }

    private void compensarPago(String folioPago, String referencia) {
        try {
            pagos.reembolsarPago(folioPago);
        } catch (RuntimeException e) {
            // Último recurso: queda en el log para conciliación manual
            log.error("CONCILIACIÓN MANUAL: no se pudo reembolsar el pago {} de la reserva {}", folioPago, referencia, e);
        }
    }

    private static ApiException transicionInvalida(Reserva r, String accion) {
        return ApiException.conflicto("Transición de estado inválida",
                "No se puede " + accion + " la reserva " + r.getCodigo() + " porque está " + r.getEstado());
    }
}
