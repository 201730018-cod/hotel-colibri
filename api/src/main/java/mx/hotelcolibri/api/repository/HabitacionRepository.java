package mx.hotelcolibri.api.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import mx.hotelcolibri.api.entity.Habitacion;

public interface HabitacionRepository extends JpaRepository<Habitacion, Long> {

    Optional<Habitacion> findByNumero(String numero);

    boolean existsByNumero(String numero);

    List<Habitacion> findAllByOrderByNumeroAsc();

    /**
     * Habitaciones activas, con capacidad suficiente y sin reservas activas (no canceladas)
     * que se crucen con el rango [entrada, salida). La salida de una reserva puede coincidir
     * con la entrada de otra.
     */
    @Query("""
            select h from Habitacion h
            where h.activa = true
              and h.capacidad >= :huespedes
              and not exists (
                  select r from Reserva r
                  where r.habitacion = h
                    and r.estado <> mx.hotelcolibri.api.entity.EstadoReserva.CANCELADA
                    and r.fechaEntrada < :salida
                    and r.fechaSalida > :entrada)
            order by h.numero
            """)
    List<Habitacion> buscarDisponibles(@Param("entrada") LocalDate entrada,
                                       @Param("salida") LocalDate salida,
                                       @Param("huespedes") int huespedes);
}
