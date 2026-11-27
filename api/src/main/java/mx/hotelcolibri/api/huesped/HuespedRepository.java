package mx.hotelcolibri.api.huesped;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HuespedRepository extends JpaRepository<Huesped, Long> {

    Optional<Huesped> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
