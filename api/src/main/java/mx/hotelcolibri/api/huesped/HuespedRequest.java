package mx.hotelcolibri.api.huesped;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cuerpo para dar de alta o modificar un huésped. */
public record HuespedRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 120, message = "admite máximo 120 caracteres")
        String nombre,

        @NotBlank(message = "es obligatorio")
        @Email(regexp = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$", message = "no tiene un formato de correo válido")
        String email,

        @Pattern(regexp = "^\\+?[0-9 ()-]{7,20}$", message = "no tiene un formato de teléfono válido")
        String telefono) {
}
