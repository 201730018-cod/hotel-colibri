package mx.hotelcolibri.api.controller;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mx.hotelcolibri.api.semantica.JsonLd;
import mx.hotelcolibri.api.entity.Huesped;
import mx.hotelcolibri.api.dto.HuespedRequest;
import mx.hotelcolibri.api.service.HuespedService;

/** Capacidad 3 (opcional): alta, consulta y modificación de huéspedes. */
@RestController
@RequestMapping("/api/v1/huespedes")
@Tag(name = "Huéspedes")
public class HuespedController {

    private final HuespedService servicio;

    public HuespedController(HuespedService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Lista los huéspedes")
    public List<Map<String, Object>> listar() {
        return servicio.listar().stream().map(JsonLd::huesped).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta un huésped")
    public Map<String, Object> obtener(@PathVariable Long id) {
        return JsonLd.huesped(servicio.obtener(id));
    }

    @PostMapping
    @Operation(summary = "Da de alta un huésped (201 + Location)")
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody HuespedRequest req) {
        Huesped h = servicio.crear(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(h.getId()).toUri();
        return ResponseEntity.created(location).body(JsonLd.huesped(h));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifica los datos de un huésped")
    public Map<String, Object> modificar(@PathVariable Long id, @Valid @RequestBody HuespedRequest req) {
        return JsonLd.huesped(servicio.modificar(id, req));
    }
}
