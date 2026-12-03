package cl.radiojugoseo.tienda.config;

import java.util.Base64;
import cl.radiojugoseo.tienda.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import static org.junit.jupiter.api.Assertions.*;

class JwtTiendaTest {
    @Test void rechazaClaveNoBase64() {
        assertThrows(IllegalStateException.class, () -> new JwtConfig().jwtDecoder("%%%"));
    }
    @Test void rechazaClaveDemasiadoCorta() {
        assertThrows(IllegalStateException.class, () -> new JwtConfig().jwtDecoder(Base64.getEncoder().encodeToString(new byte[16])));
    }
    @Test void identificaUsuarioYRechazaIdentificadorInvalido() {
        var jwt = Jwt.withTokenValue("prueba").header("alg","HS256").subject("10").build();
        assertEquals(10L, JwtUtils.extraerUsuarioId(jwt));
        var invalido = Jwt.withTokenValue("prueba").header("alg","HS256").subject("abc").build();
        assertEquals("TOKEN_INVALIDO",assertThrows(ReglaNegocioException.class,()->JwtUtils.extraerUsuarioId(invalido)).getCodigo());
        assertThrows(ReglaNegocioException.class,()->JwtUtils.extraerUsuarioId(null));
    }
}
