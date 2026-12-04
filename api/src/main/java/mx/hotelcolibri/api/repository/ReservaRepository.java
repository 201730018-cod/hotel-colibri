package mx.hotelcolibri.api.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import mx.hotelcolibri.api.entity.EstadoReserva;
import mx.hotelcolibri.api.entity.Reserva;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    /**
     * Regla 2 (no traslape): ¿la habitación ya tiene una reserva activa (no cancelada)
     * cuyas fechas se cruzan con [entrada, salida)? La salida de una puede ser la entrada de otra.
     */
    @Query("""
            select count(r) > 0 from Reserva r
            where r.habitacion.id = :habitacionId
              and r.estado <> mx.hotelcolibri.api.entity.EstadoReserva.CANCELADA
              and r.fechaEntrada < :salida
              and r.fechaSalida > :entrada
            """)
    boolean existeTraslape(@Param("habitacionId") Long habitacionId,
                           @Param("entrada") LocalDate entrada,
                           @Param("salida") LocalDate salida);

    boolean existsByHabitacionId(Long habitacionId);

    List<Reserva> findAllByOrderByIdAsc();

    List<Reserva> findByEstadoOrderByIdAsc(EstadoReserva estado);

    List<Reserva> findByHuespedIdOrderByIdAsc(Long huespedId);

    List<Reserva> findByEstadoAndHuespedIdOrderByIdAsc(EstadoReserva estado, Long huespedId);
}
