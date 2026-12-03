package cl.radiojugoseo.tienda.controller;

import java.util.List;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.radiojugoseo.tienda.config.JwtUtils;
import cl.radiojugoseo.tienda.dto.CambiarEstadoPedidoRequest;
import cl.radiojugoseo.tienda.dto.CancelarPedidoRequest;
import cl.radiojugoseo.tienda.dto.PedidoResponse;
import cl.radiojugoseo.tienda.dto.ConfirmarPedidoRequest;
import cl.radiojugoseo.tienda.service.PedidoService;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    public ResponseEntity<PedidoResponse> confirmar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ConfirmarPedidoRequest resumen) {
        PedidoResponse creado = pedidoService.confirmarDesdeCarrito(
                JwtUtils.extraerUsuarioId(jwt), resumen);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/mios")
    public List<PedidoResponse> listarMios(@AuthenticationPrincipal Jwt jwt) {
        return pedidoService.listarPropios(
                JwtUtils.extraerUsuarioId(jwt));
    }

    @GetMapping
    public List<PedidoResponse> listarTodos() {
        return pedidoService.listarTodos();
    }

    @PatchMapping("/{id}/estado")
    public PedidoResponse cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoPedidoRequest request) {
        return pedidoService.cambiarEstado(
                id,
                request.getEstado(),
                request.getMotivoCancelacion());
    }

    @PatchMapping("/{id}/cancelar")
    public PedidoResponse cancelar(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication,
            @Valid @RequestBody(required = false) CancelarPedidoRequest request) {

        boolean esAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(a -> "ROLE_Administrador".equals(a.getAuthority()));

        String motivo = request != null ? request.getMotivo() : null;

        return pedidoService.cancelar(
                id,
                JwtUtils.extraerUsuarioId(jwt),
                esAdmin,
                motivo);
    }
}