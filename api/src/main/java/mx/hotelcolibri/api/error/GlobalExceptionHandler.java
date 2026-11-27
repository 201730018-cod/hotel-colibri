package mx.hotelcolibri.api.error;

import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce cada error a un código HTTP con el formato ProblemDetail, sin trazas internas
 * (tabla 6.5 del proyecto). El cliente nunca ve WSDL, Faults ni puertos de los servicios.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Faults de los servicios SOAP -> código HTTP (tabla 6.5). */
    private static final Map<String, HttpStatus> FAULTS = Map.of(
            "Client.MonedaNoSoportada", HttpStatus.BAD_REQUEST,
            "Client.RfcInvalido", HttpStatus.BAD_REQUEST,
            "Client.MontoInvalido", HttpStatus.BAD_REQUEST,
            "Client.PagoRechazado", HttpStatus.UNPROCESSABLE_CONTENT,
            "Client.TokenInvalido", HttpStatus.UNPROCESSABLE_CONTENT,
            "Client.PagoDuplicado", HttpStatus.CONFLICT,
            "Client.FacturaDuplicada", HttpStatus.CONFLICT);

    // ---------- Errores de negocio de la API (400, 404, 409, 422) ----------
    @ExceptionHandler(ApiException.class)
    public ProblemDetail negocio(ApiException e) {
        return problema(e.getStatus(), e.getTitulo(), e.getMessage());
    }

    // ---------- Fault de un servicio SOAP ----------
    @ExceptionHandler(SoapFaultException.class)
    public ProblemDetail soapFault(SoapFaultException e) {
        HttpStatus status = FAULTS.get(e.getCodigoFault());
        if (status == null) {
            // Cualquier otro Fault inesperado -> 502 Bad Gateway
            log.warn("Fault inesperado del servicio de {}: {} - {}", e.getServicio(), e.getCodigoFault(), e.getMessage());
            return problema(HttpStatus.BAD_GATEWAY, "Error en un servicio externo",
                    "El servicio de " + e.getServicio() + " no pudo completar la operación");
        }
        ProblemDetail pd = problema(status, tituloFault(e.getCodigoFault()), e.getMessage());
        pd.setProperty("codigo", e.getCodigoFault().replace("Client.", ""));
        return pd;
    }

    // ---------- Servicio SOAP apagado o sin respuesta -> 503 ----------
    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ProblemDetail noDisponible(ServicioNoDisponibleException e) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Servicio no disponible",
                e.getMessage() + ". Intente más tarde.");
    }

    // ---------- Parámetro con tipo incorrecto (ej. fecha mal escrita en la URL) -> 400 ----------
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail tipoIncorrecto(MethodArgumentTypeMismatchException e) {
        return problema(HttpStatus.BAD_REQUEST, "Datos inválidos",
                "El parámetro '" + e.getName() + "' tiene un valor inválido: " + e.getValue());
    }

    // ---------- Dato único repetido (ej. número de habitación o correo) -> 409 ----------
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridad(DataIntegrityViolationException e) {
        return problema(HttpStatus.CONFLICT, "Conflicto de datos",
                "Ya existe un registro con esos datos únicos");
    }

    // ---------- Validación de @Valid (campos faltantes, correo mal escrito...) -> 400 ----------
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detalle = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "Datos inválidos", detalle);
        return ResponseEntity.badRequest().body(pd);
    }

    // ---------- JSON mal formado, fecha o enum inválidos -> 400 ----------
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "Datos inválidos",
                "El cuerpo de la petición no es válido: revise el formato JSON, las fechas (AAAA-MM-DD) y los valores permitidos");
        return ResponseEntity.badRequest().body(pd);
    }

    // ---------- Cualquier otro error: 500 sin trazas internas ----------
    @ExceptionHandler(Exception.class)
    public ProblemDetail inesperado(Exception e) {
        log.error("Error inesperado", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                "Ocurrió un error inesperado. Intente más tarde.");
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalle) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detalle);
        pd.setTitle(titulo);
        return pd;
    }

    private static String tituloFault(String codigo) {
        return switch (codigo) {
            case "Client.MonedaNoSoportada" -> "Moneda no soportada";
            case "Client.RfcInvalido" -> "RFC inválido";
            case "Client.MontoInvalido" -> "Monto inválido";
            case "Client.PagoRechazado" -> "Pago rechazado";
            case "Client.TokenInvalido" -> "Token de tarjeta inválido";
            case "Client.PagoDuplicado" -> "Pago duplicado";
            case "Client.FacturaDuplicada" -> "Factura duplicada";
            default -> "Error del servicio";
        };
    }
}
