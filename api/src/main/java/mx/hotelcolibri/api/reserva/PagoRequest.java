package mx.hotelcolibri.api.reserva;

import jakarta.validation.constraints.NotBlank;

/**
 * Cuerpo para pagar una reserva: la moneda en la que paga el huésped (MXN, USD, EUR o CAD)
 * y un token de prueba de la pasarela (tok_aprobada, tok_fondos_insuficientes, tok_rechazada).
 * El monto NO lo envía el cliente: se calcula a partir del total de la reserva.
 */
public record PagoRequest(
        @NotBlank(message = "es obligatoria (MXN, USD, EUR o CAD)")
        String moneda,

        @NotBlank(message = "es obligatorio (ej. tok_aprobada)")
        String tokenTarjeta) {
}
