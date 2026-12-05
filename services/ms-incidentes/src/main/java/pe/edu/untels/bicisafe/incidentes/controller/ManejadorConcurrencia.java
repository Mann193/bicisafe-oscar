package pe.edu.untels.bicisafe.incidentes.controller;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;
import pe.edu.untels.bicisafe.commons.error.CuerpoError;

/**
 * Dos votos simultáneos del mismo usuario chocan con la restricción única; dos votos de
 * usuarios distintos sobre el mismo incidente, con el bloqueo optimista. Ambos son 409.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManejadorConcurrencia {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<CuerpoError> duplicado(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(CuerpoError.de("Ya registraste esta acción sobre el incidente.", CorrelacionId.actual()));
    }

    /** HU-11: la foto se acepta hasta 2 MB. */
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<CuerpoError> fotoGrande(org.springframework.web.multipart.MaxUploadSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body(CuerpoError.deCampo("foto", "La foto debe ser JPG o PNG de hasta 2 MB.", CorrelacionId.actual()));
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<CuerpoError> concurrencia(ObjectOptimisticLockingFailureException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(CuerpoError.de("Otro usuario votó al mismo tiempo. Intenta de nuevo.", CorrelacionId.actual()));
    }
}
