package mx.hotelcolibri.api.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.hotelcolibri.api.error.ApiException;
import mx.hotelcolibri.api.entity.Huesped;
import mx.hotelcolibri.api.repository.HuespedRepository;
import mx.hotelcolibri.api.dto.HuespedRequest;

@Service
public class HuespedService {

    private final HuespedRepository huespedes;

    public HuespedService(HuespedRepository huespedes) {
        this.huespedes = huespedes;
    }

    @Transactional(readOnly = true)
    public List<Huesped> listar() {
        return huespedes.findAll();
    }

    @Transactional(readOnly = true)
    public Huesped obtener(Long id) {
        return huespedes.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("El huésped " + id + " no existe"));
    }

    @Transactional
    public Huesped crear(HuespedRequest req) {
        if (huespedes.existsByEmailIgnoreCase(req.email())) {
            throw ApiException.conflicto("Correo duplicado", "Ya existe un huésped con el correo " + req.email());
        }
        return huespedes.save(new Huesped(req.nombre().trim(), req.email().trim().toLowerCase(), req.telefono()));
    }

    @Transactional
    public Huesped modificar(Long id, HuespedRequest req) {
        Huesped h = obtener(id);
        String email = req.email().trim().toLowerCase();
        huespedes.findByEmailIgnoreCase(email)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw ApiException.conflicto("Correo duplicado", "Ya existe un huésped con el correo " + email);
                });
        h.setNombre(req.nombre().trim());
        h.setEmail(email);
        h.setTelefono(req.telefono());
        return h;
    }

    /** Busca al huésped por correo; si no existe lo da de alta (usado al crear una reserva). */
    @Transactional
    public Huesped obtenerOCrear(HuespedRequest req) {
        return huespedes.findByEmailIgnoreCase(req.email().trim())
                .orElseGet(() -> huespedes.save(
                        new Huesped(req.nombre().trim(), req.email().trim().toLowerCase(), req.telefono())));
    }
}
