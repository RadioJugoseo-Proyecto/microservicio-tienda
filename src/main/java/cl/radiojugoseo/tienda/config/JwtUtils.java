package cl.radiojugoseo.tienda.config;

import org.springframework.security.oauth2.jwt.Jwt;

import cl.radiojugoseo.tienda.exception.ReglaNegocioException;

public final class JwtUtils {

    private JwtUtils() {
    }

    public static Long extraerUsuarioId(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new ReglaNegocioException(
                    "TOKEN_INVALIDO",
                    "El token no contiene identificador de usuario.");
        }

        try {
            return Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ReglaNegocioException(
                    "TOKEN_INVALIDO",
                    "El identificador de usuario en el token no es válido.");
        }
    }
}