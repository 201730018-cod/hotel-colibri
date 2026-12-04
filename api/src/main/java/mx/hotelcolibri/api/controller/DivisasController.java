package mx.hotelcolibri.api.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import mx.hotelcolibri.api.soap.DivisasClient;

/** Capacidad 6 (URI fija): consultar las monedas disponibles. */
@RestController
@RequestMapping("/api/v1/divisas")
@Tag(name = "Divisas")
public class DivisasController {

    private final DivisasClient divisas;

    public DivisasController(DivisasClient divisas) {
        this.divisas = divisas;
    }

    @GetMapping
    @Operation(summary = "Monedas en las que se puede cotizar y pagar")
    public Map<String, Object> monedas() {
        List<String> monedas = divisas.listarMonedas();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("monedaBase", "MXN");
        m.put("monedas", monedas);
        return m;
    }
}
