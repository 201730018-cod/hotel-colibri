package mx.hotelcolibri.api.reserva;

import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import mx.hotelcolibri.api.huesped.HuespedRequest;

/**
 * Cuerpo para crear una reserva. El cliente NUNCA envía el precio (regla 4).
 * El huésped se indica con "huespedId" (uno ya registrado) o con sus datos en "huesped"
 * (si el correo ya existe se reutiliza; si no, se da de alta).
 */
public record ReservaRequest(
        @NotBlank(message = "es obligatorio")
        String numeroHabitacion,

        @NotNull(message = "es obligatoria (AAAA-MM-DD)")
        LocalDate fechaEntrada,

        @NotNull(message = "es obligatoria (AAAA-MM-DD)")
        LocalDate fechaSalida,

        @NotNull(message = "es obligatorio")
        @Min(value = 1, message = "debe ser al menos 1")
        Integer numHuespedes,

        Long huespedId,

        @Valid
        HuespedRequest huesped) {
}
