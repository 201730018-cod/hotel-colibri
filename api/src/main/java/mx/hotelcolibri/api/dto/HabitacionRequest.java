package mx.hotelcolibri.api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import mx.hotelcolibri.api.entity.TipoHabitacion;

/** Cuerpo para dar de alta o modificar una habitación. */
public record HabitacionRequest(
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = "\\d{1,10}", message = "debe contener solo dígitos")
        String numero,

        @NotNull(message = "es obligatorio (SENCILLA, DOBLE o SUITE)")
        TipoHabitacion tipo,

        @NotNull(message = "es obligatoria")
        @Min(value = 1, message = "debe ser al menos 1")
        @Max(value = 10, message = "no puede ser mayor que 10")
        Integer capacidad,

        @NotNull(message = "es obligatorio")
        @DecimalMin(value = "0.01", message = "debe ser mayor que cero")
        @Digits(integer = 8, fraction = 2, message = "admite máximo 2 decimales")
        BigDecimal precioPorNoche,

        Boolean activa) {
}
