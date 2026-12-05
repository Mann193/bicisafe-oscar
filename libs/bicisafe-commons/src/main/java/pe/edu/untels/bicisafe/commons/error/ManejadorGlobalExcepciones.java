package pe.edu.untels.bicisafe.commons.error;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;

/**
 * Traduce las excepciones de cualquier servicio al formato común {@link CuerpoError}.
 * Ningún detalle interno (trazas, SQL) llega al cliente.
 */
@RestControllerAdvice
public class ManejadorGlobalExcepciones {

    private static final Logger LOGGER = LoggerFactory.getLogger(ManejadorGlobalExcepciones.class);

    @ExceptionHandler(ExcepcionAplicacion.class)
    public ResponseEntity<CuerpoError> manejarAplicacion(ExcepcionAplicacion excepcion) {
        CuerpoError cuerpo = excepcion.getCampo() != null
                ? CuerpoError.deCampo(excepcion.getCampo(), excepcion.getMessage(), CorrelacionId.actual())
                : CuerpoError.de(excepcion.getMessage(), CorrelacionId.actual());
        if (excepcion.getEstadoHttp() >= 500) {
            LOGGER.warn("Error de integración: {}", excepcion.getMessage());
        }
        return ResponseEntity.status(excepcion.getEstadoHttp()).body(cuerpo);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CuerpoError> manejarValidacion(MethodArgumentNotValidException excepcion) {
        Map<String, String> errores = new LinkedHashMap<>();
        excepcion.getBindingResult().getFieldErrors()
                .forEach(error -> errores.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(CuerpoError.deCampos("Revisa los campos del formulario.", errores, CorrelacionId.actual()));
    }

    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<CuerpoError> manejarPeticionMalFormada(Exception excepcion) {
        return ResponseEntity.badRequest()
                .body(CuerpoError.de("La petición no tiene el formato esperado.", CorrelacionId.actual()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<CuerpoError> manejarArchivoGrande(MaxUploadSizeExceededException excepcion) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body(CuerpoError.de("El archivo supera el tamaño permitido.", CorrelacionId.actual()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<CuerpoError> manejarAccesoDenegado(AccessDeniedException excepcion) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(CuerpoError.de("No tienes permiso para realizar esta acción.", CorrelacionId.actual()));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<CuerpoError> manejarNoAutenticado(AuthenticationException excepcion) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(CuerpoError.de("Debes iniciar sesión para acceder a este recurso.", CorrelacionId.actual()));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<CuerpoError> manejarMetodo(HttpRequestMethodNotSupportedException excepcion) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(CuerpoError.de("Método no permitido.", CorrelacionId.actual()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<CuerpoError> manejarRutaInexistente(NoResourceFoundException excepcion) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(CuerpoError.de("Recurso no encontrado.", CorrelacionId.actual()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<CuerpoError> manejarErrorInesperado(Exception excepcion) {
        LOGGER.error("Excepción no controlada", excepcion);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(CuerpoError.de("Ocurrió un error interno. Intenta de nuevo.", CorrelacionId.actual()));
    }
}
