package mx.hotelcolibri.api.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.hotelcolibri.api.error.ApiException;
import mx.hotelcolibri.api.entity.Habitacion;
import mx.hotelcolibri.api.repository.HabitacionRepository;
import mx.hotelcolibri.api.dto.HabitacionRequest;
import mx.hotelcolibri.api.repository.ReservaRepository;

@Service
public class HabitacionService {

    private final HabitacionRepository habitaciones;
    private final ReservaRepository reservas;

    public HabitacionService(HabitacionRepository habitaciones, ReservaRepository reservas) {
        this.habitaciones = habitaciones;
        this.reservas = reservas;
    }

    @Transactional(readOnly = true)
    public List<Habitacion> listar() {
        return habitaciones.findAllByOrderByNumeroAsc();
    }

    /** Capacidad 2: habitaciones disponibles para un rango de fechas y un número de huéspedes. */
    @Transactional(readOnly = true)
    public List<Habitacion> disponibles(LocalDate entrada, LocalDate salida, int huespedes) {
        if (entrada == null || salida == null) {
            throw ApiException.datosInvalidos("Para consultar disponibilidad indique 'entrada' y 'salida'");
        }
        if (!salida.isAfter(entrada)) {
            throw ApiException.datosInvalidos("La fecha de salida debe ser posterior a la de entrada");
        }
        if (huespedes < 1) {
            throw ApiException.datosInvalidos("El número de huéspedes debe ser al menos 1");
        }
        return habitaciones.buscarDisponibles(entrada, salida, huespedes);
    }

    @Transactional(readOnly = true)
    public Habitacion obtener(String numero) {
        return habitaciones.findByNumero(numero)
                .orElseThrow(() -> ApiException.noEncontrado("La habitación " + numero + " no existe"));
    }

    @Transactional
    public Habitacion crear(HabitacionRequest req) {
        if (habitaciones.existsByNumero(req.numero())) {
            throw ApiException.conflicto("Habitación duplicada", "Ya existe la habitación " + req.numero());
        }
        Habitacion h = new Habitacion(req.numero(), req.tipo(), req.capacidad(), req.precioPorNoche());
        if (req.activa() != null) {
            h.setActiva(req.activa());
        }
        return habitaciones.save(h);
    }

    @Transactional
    public Habitacion modificar(String numero, HabitacionRequest req) {
        Habitacion h = obtener(numero);
        if (!h.getNumero().equals(req.numero())) {
            throw ApiException.datosInvalidos("El número de la habitación no se puede cambiar");
        }
        h.setTipo(req.tipo());
        h.setCapacidad(req.capacidad());
        h.setPrecioPorNoche(req.precioPorNoche());
        if (req.activa() != null) {
            h.setActiva(req.activa());
        }
        return h;
    }

    /**
     * Regla 5: las habitaciones con reservas no se borran, se desactivan.
     * @return la habitación desactivada, o null si se eliminó porque no tenía reservas.
     */
    @Transactional
    public Habitacion desactivarOEliminar(String numero) {
        Habitacion h = obtener(numero);
        if (reservas.existsByHabitacionId(h.getId())) {
            h.setActiva(false);
            return h;
        }
        habitaciones.delete(h);
        return null;
    }
}
