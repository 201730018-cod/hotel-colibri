package mx.hotelcolibri.api.controller;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mx.hotelcolibri.api.error.ApiException;
import mx.hotelcolibri.api.semantica.JsonLd;
import mx.hotelcolibri.api.entity.EstadoReserva;
import mx.hotelcolibri.api.entity.Reserva;
import mx.hotelcolibri.api.dto.ReservaRequest;
import mx.hotelcolibri.api.service.ReservaService;

/** Capacidades 4, 5 y 7: crear, consultar y listar reservas, y cotizarlas en otra moneda. */
@RestController
@RequestMapping("/api/v1/reservas")
@Tag(name = "Reservas")
public class ReservaController {

    private final ReservaService servicio;

    public ReservaController(ReservaService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @Operation(summary = "Crea una reserva PENDIENTE (201 + Location). El total lo calcula el servidor")
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody ReservaRequest req) {
        Reserva r = servicio.crear(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(r.getId()).toUri();
        return ResponseEntity.created(location).body(JsonLd.reserva(r));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta una reserva (JSON-LD LodgingReservation)")
    public Map<String, Object> obtener(@PathVariable Long id) {
        return JsonLd.reserva(servicio.obtener(id));
    }

    @GetMapping
    @Operation(summary = "Lista reservas, con filtro opcional por estado o por huésped")
    public List<Map<String, Object>> listar(@RequestParam(required = false) EstadoReserva estado,
                                            @RequestParam(required = false) Long huespedId) {
        return servicio.listar(estado, huespedId).stream().map(JsonLd::reserva).toList();
    }

    // URI fija del proyecto: GET /api/v1/reservas/{id}/cotizacion?moneda=USD
    @GetMapping("/{id}/cotizacion")
    @Operation(summary = "Cotiza el total de la reserva en otra moneda (servicio SOAP de divisas)")
    public Map<String, Object> cotizacion(@PathVariable Long id, @RequestParam String moneda) {
        if (moneda == null || moneda.isBlank()) {
            throw ApiException.datosInvalidos("Indique la moneda, por ejemplo ?moneda=USD");
        }
        Reserva r = servicio.obtener(id);
        String codigo = moneda.trim().toUpperCase();
        BigDecimal precio = servicio.cotizar(r, codigo);
        return JsonLd.cotizacion(r, precio, codigo);
    }
}
