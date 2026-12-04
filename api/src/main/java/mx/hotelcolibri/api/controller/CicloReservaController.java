package mx.hotelcolibri.api.controller;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mx.hotelcolibri.api.semantica.JsonLd;
import mx.hotelcolibri.api.service.CicloReservaService;
import mx.hotelcolibri.api.dto.FacturaRequest;
import mx.hotelcolibri.api.dto.PagoRequest;
import mx.hotelcolibri.api.entity.Reserva;

/**
 * Capacidades 8, 9 y 10: pagar, facturar, cancelar, registrar llegada y registrar salida.
 * Las acciones del ciclo de vida se modelan como sub-recursos (sustantivos) de la reserva:
 * se CREA un pago, una factura, una cancelación, una llegada o una salida. Así no hay verbos en la URI.
 */
@RestController
@RequestMapping("/api/v1/reservas/{id}")
@Tag(name = "Ciclo de vida de la reserva")
public class CicloReservaController {

    private final CicloReservaService ciclo;

    public CicloReservaController(CicloReservaService ciclo) {
        this.ciclo = ciclo;
    }

    @PostMapping("/pago")
    @Operation(summary = "Paga una reserva PENDIENTE en la moneda elegida (compone Divisas.convertir + Pagos.autorizarPago)")
    public Map<String, Object> pagar(@PathVariable Long id, @Valid @RequestBody PagoRequest req) {
        return JsonLd.reserva(ciclo.pagar(id, req));
    }

    @GetMapping("/pago")
    @Operation(summary = "Consulta el pago de la reserva y su estado en el servicio de pagos (consultarPago)")
    public Map<String, Object> consultarPago(@PathVariable Long id) {
        Reserva r = ciclo.consultarPago(id);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reservationId", r.getCodigo());
        m.put("folioPago", r.getFolioPago());
        m.put("monedaPago", r.getMonedaPago());
        m.put("montoPagado", r.getMontoPagado());
        m.put("estadoPago", r.getEstadoPago());
        return m;
    }

    @PostMapping("/factura")
    @Operation(summary = "Factura una reserva pagada, una sola vez (Pagos.emitirFactura). 201 + Location")
    public ResponseEntity<Map<String, Object>> facturar(@PathVariable Long id, @Valid @RequestBody FacturaRequest req) {
        Reserva r = ciclo.facturar(id, req);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/reservas/{id}").buildAndExpand(r.getId()).toUri();
        return ResponseEntity.created(location).body(JsonLd.reserva(r));
    }

    @PostMapping("/cancelacion")
    @Operation(summary = "Cancela la reserva; si estaba CONFIRMADA reembolsa el pago (Pagos.reembolsarPago)")
    public Map<String, Object> cancelar(@PathVariable Long id) {
        return JsonLd.reserva(ciclo.cancelar(id));
    }

    @PostMapping("/llegada")
    @Operation(summary = "Registra la llegada (check-in): CONFIRMADA -> EN_CURSO")
    public Map<String, Object> llegada(@PathVariable Long id) {
        return JsonLd.reserva(ciclo.registrarLlegada(id));
    }

    @PostMapping("/salida")
    @Operation(summary = "Registra la salida (check-out): EN_CURSO -> FINALIZADA")
    public Map<String, Object> salida(@PathVariable Long id) {
        return JsonLd.reserva(ciclo.registrarSalida(id));
    }
}
