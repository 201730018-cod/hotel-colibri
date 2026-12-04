package mx.hotelcolibri.api.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mx.hotelcolibri.api.semantica.JsonLd;
import mx.hotelcolibri.api.entity.Habitacion;
import mx.hotelcolibri.api.dto.HabitacionRequest;
import mx.hotelcolibri.api.service.HabitacionService;

/**
 * Capacidades 1 y 2: alta, consulta, modificación y desactivación de habitaciones,
 * y consulta de disponibilidad. La habitación se identifica por su número.
 */
@RestController
@RequestMapping("/api/v1/habitaciones")
@Tag(name = "Habitaciones")
public class HabitacionController {

    private final HabitacionService servicio;

    public HabitacionController(HabitacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Lista las habitaciones. Con entrada, salida y huespedes devuelve solo las disponibles")
    public List<Map<String, Object>> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entrada,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate salida,
            @RequestParam(required = false, defaultValue = "1") int huespedes) {
        List<Habitacion> lista = (entrada == null && salida == null)
                ? servicio.listar()
                : servicio.disponibles(entrada, salida, huespedes);
        return lista.stream().map(JsonLd::habitacion).toList();
    }

    @GetMapping("/{numero}")
    @Operation(summary = "Consulta una habitación por su número")
    public Map<String, Object> obtener(@PathVariable String numero) {
        return JsonLd.habitacion(servicio.obtener(numero));
    }

    @PostMapping
    @Operation(summary = "Da de alta una habitación (201 + Location)")
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody HabitacionRequest req) {
        Habitacion h = servicio.crear(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{numero}").buildAndExpand(h.getNumero()).toUri();
        return ResponseEntity.created(location).body(JsonLd.habitacion(h));
    }

    @PutMapping("/{numero}")
    @Operation(summary = "Modifica tipo, capacidad, precio o estado de una habitación")
    public Map<String, Object> modificar(@PathVariable String numero, @Valid @RequestBody HabitacionRequest req) {
        return JsonLd.habitacion(servicio.modificar(numero, req));
    }

    @DeleteMapping("/{numero}")
    @Operation(summary = "Desactiva la habitación si tiene reservas (200); si no tiene, la elimina (204)")
    public ResponseEntity<Map<String, Object>> desactivar(@PathVariable String numero) {
        Habitacion h = servicio.desactivarOEliminar(numero);
        return h == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(JsonLd.habitacion(h));
    }
}
