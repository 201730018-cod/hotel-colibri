package mx.hotelcolibri.api.reserva;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo para facturar una reserva pagada. Para pruebas use el RFC genérico XAXX010101000. */
public record FacturaRequest(
        @NotBlank(message = "es obligatorio")
        String rfc,

        @NotBlank(message = "es obligatoria")
        @Size(max = 200, message = "admite máximo 200 caracteres")
        String razonSocial) {
}
