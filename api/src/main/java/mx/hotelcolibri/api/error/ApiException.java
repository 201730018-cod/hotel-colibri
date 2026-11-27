package mx.hotelcolibri.api.error;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio de la API. Lleva el código HTTP que le corresponde según la tabla 6.5
 * y se convierte en una respuesta ProblemDetail en {@link GlobalExceptionHandler}.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String titulo;

    public ApiException(HttpStatus status, String titulo, String detalle) {
        super(detalle);
        this.status = status;
        this.titulo = titulo;
    }

    public HttpStatus getStatus() { return status; }
    public String getTitulo() { return titulo; }

    // ---- Atajos para los casos de la tabla 6.5 ----
    public static ApiException datosInvalidos(String detalle) {
        return new ApiException(HttpStatus.BAD_REQUEST, "Datos inválidos", detalle);
    }

    public static ApiException noEncontrado(String detalle) {
        return new ApiException(HttpStatus.NOT_FOUND, "Recurso no encontrado", detalle);
    }

    public static ApiException conflicto(String titulo, String detalle) {
        return new ApiException(HttpStatus.CONFLICT, titulo, detalle);
    }

    public static ApiException noProcesable(String titulo, String detalle) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, titulo, detalle);
    }
}
