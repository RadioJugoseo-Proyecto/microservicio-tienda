package cl.radiojugoseo.tienda.exception;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import static org.junit.jupiter.api.Assertions.*;

class ConflictosHttpTest {
    @Test void conflictoOptimistaDevuelve409() {
        var respuesta = new GlobalExceptionHandler().manejarConcurrencia(new OptimisticLockingFailureException("Prueba"));
        assertEquals(409,respuesta.getStatusCode().value());
        assertEquals("CONFLICTO_CONCURRENCIA",((Map<?,?>)respuesta.getBody()).get("codigo"));
    }
    @Test void conflictoIntegridadDevuelve409() {
        var respuesta = new GlobalExceptionHandler().manejarIntegridad(new DataIntegrityViolationException("Prueba"));
        assertEquals(409,respuesta.getStatusCode().value());
        assertEquals("CONFLICTO_DATOS",((Map<?,?>)respuesta.getBody()).get("codigo"));
    }
}
