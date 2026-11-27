package mx.hotelcolibri.api.config;

import java.math.BigDecimal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import mx.hotelcolibri.api.habitacion.Habitacion;
import mx.hotelcolibri.api.habitacion.HabitacionRepository;
import mx.hotelcolibri.api.habitacion.TipoHabitacion;

/** Al arrancar, asegura que existan las habitaciones iniciales del proyecto (sección 6.1). */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final HabitacionRepository habitaciones;

    public DatosIniciales(HabitacionRepository habitaciones) {
        this.habitaciones = habitaciones;
    }

    @Override
    @Transactional
    public void run(String... args) {
        crearSiNoExiste("101", TipoHabitacion.SENCILLA, 1, "1200.00");
        crearSiNoExiste("102", TipoHabitacion.DOBLE, 2, "1800.00");
        crearSiNoExiste("201", TipoHabitacion.SUITE, 4, "3500.00");
    }

    private void crearSiNoExiste(String numero, TipoHabitacion tipo, int capacidad, String precio) {
        if (!habitaciones.existsByNumero(numero)) {
            habitaciones.save(new Habitacion(numero, tipo, capacidad, new BigDecimal(precio)));
            log.info("Habitación inicial creada: {} {}", numero, tipo);
        }
    }
}
