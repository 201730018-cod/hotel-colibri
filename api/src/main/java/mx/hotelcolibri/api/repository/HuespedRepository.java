package mx.hotelcolibri.api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import mx.hotelcolibri.api.entity.Huesped;

public interface HuespedRepository extends JpaRepository<Huesped, Long> {

    Optional<Huesped> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
