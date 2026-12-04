package mx.hotelcolibri.api.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.hotelcolibri.api.error.ApiException;
import mx.hotelcolibri.api.soap.DivisasClient;
import mx.hotelcolibri.api.entity.EstadoReserva;
import mx.hotelcolibri.api.entity.Habitacion;
import mx.hotelcolibri.api.repository.HabitacionRepository;
import mx.hotelcolibri.api.entity.Huesped;
import mx.hotelcolibri.api.entity.Reserva;
import mx.hotelcolibri.api.repository.ReservaRepository;
import mx.hotelcolibri.api.dto.ReservaRequest;

@Service
public class ReservaService {

    private final ReservaRepository reservas;
    private final HabitacionRepository habitaciones;
    private final HuespedService huespedes;
    private final DivisasClient divisas;

    public ReservaService(ReservaRepository reservas, HabitacionRepository habitaciones,
                          HuespedService huespedes, DivisasClient divisas) {
        this.reservas = reservas;
        this.habitaciones = habitaciones;
        this.huespedes = huespedes;
        this.divisas = divisas;
    }

    /** Capacidad 4: crear una reserva aplicando las reglas de negocio 1 a 5. */
    @Transactional
    public Reserva crear(ReservaRequest req) {
        // Regla 1: fechas
        if (!req.fechaSalida().isAfter(req.fechaEntrada())) {
            throw ApiException.datosInvalidos("La fecha de salida debe ser posterior a la de entrada");
        }
        if (req.fechaEntrada().isBefore(LocalDate.now())) {
            throw ApiException.datosInvalidos("La fecha de entrada no puede estar en el pasado");
        }

        Habitacion habitacion = habitaciones.findByNumero(req.numeroHabitacion())
                .orElseThrow(() -> ApiException.noEncontrado("La habitación " + req.numeroHabitacion() + " no existe"));
        Huesped huesped = resolverHuesped(req);

        // Regla 5: una habitación inactiva no se puede reservar
        if (!habitacion.isActiva()) {
            throw ApiException.noProcesable("Habitación inactiva",
                    "La habitación " + habitacion.getNumero() + " está inactiva y no se puede reservar");
        }
        // Regla 3: capacidad
        if (req.numHuespedes() > habitacion.getCapacidad()) {
            throw ApiException.noProcesable("Capacidad excedida",
                    "La habitación " + habitacion.getNumero() + " admite máximo " + habitacion.getCapacidad()
                            + " huésped(es) y se solicitaron " + req.numHuespedes());
        }
        // Regla 2: no traslape
        if (reservas.existeTraslape(habitacion.getId(), req.fechaEntrada(), req.fechaSalida())) {
            throw ApiException.conflicto("Habitación ocupada",
                    "La habitación " + habitacion.getNumero() + " ya está reservada en esas fechas");
        }
        // Regla 4: el total lo calcula el servidor (noches × precio por noche)
        long noches = ChronoUnit.DAYS.between(req.fechaEntrada(), req.fechaSalida());
        BigDecimal total = habitacion.getPrecioPorNoche().multiply(BigDecimal.valueOf(noches));

        return reservas.save(new Reserva(huesped, habitacion, req.fechaEntrada(), req.fechaSalida(),
                req.numHuespedes(), total));
    }

    @Transactional(readOnly = true)
    public Reserva obtener(Long id) {
        return reservas.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("La reserva " + id + " no existe"));
    }

    /** Capacidad 5: listar reservas con filtro opcional por estado o por huésped. */
    @Transactional(readOnly = true)
    public List<Reserva> listar(EstadoReserva estado, Long huespedId) {
        if (estado != null && huespedId != null) {
            return reservas.findByEstadoAndHuespedIdOrderByIdAsc(estado, huespedId);
        }
        if (estado != null) {
            return reservas.findByEstadoOrderByIdAsc(estado);
        }
        if (huespedId != null) {
            return reservas.findByHuespedIdOrderByIdAsc(huespedId);
        }
        return reservas.findAllByOrderByIdAsc();
    }

    /** Capacidad 7: cotizar el total de una reserva en otra moneda (servicio SOAP de divisas). */
    @Transactional(readOnly = true)
    public BigDecimal cotizar(Reserva reserva, String moneda) {
        return divisas.convertir(reserva.getTotalMxn(), "MXN", moneda);
    }

    private Huesped resolverHuesped(ReservaRequest req) {
        if (req.huespedId() != null) {
            return huespedes.obtener(req.huespedId());
        }
        if (req.huesped() != null) {
            return huespedes.obtenerOCrear(req.huesped());
        }
        throw ApiException.datosInvalidos("Indique el huésped con 'huespedId' o con sus datos en 'huesped'");
    }
}
