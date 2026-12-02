package cl.radiojugoseo.tienda.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.radiojugoseo.tienda.config.JwtUtils;
import cl.radiojugoseo.tienda.dto.ActualizarCantidadRequest;
import cl.radiojugoseo.tienda.dto.AgregarItemCarritoRequest;
import cl.radiojugoseo.tienda.dto.CarritoResponse;
import cl.radiojugoseo.tienda.service.CarritoService;

@RestController
@RequestMapping("/api/v1/carrito")
public class CarritoController {

    private final CarritoService carritoService;

    public CarritoController(CarritoService carritoService) {
        this.carritoService = carritoService;
    }

    @GetMapping
    public CarritoResponse obtener(@AuthenticationPrincipal Jwt jwt) {
        return carritoService.obtenerPorUsuario(
                JwtUtils.extraerUsuarioId(jwt));
    }

    @PostMapping("/items")
    public CarritoResponse agregarItem(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AgregarItemCarritoRequest request) {
        return carritoService.agregarItem(
                JwtUtils.extraerUsuarioId(jwt),
                request);
    }

    @PutMapping("/items/{productoId}")
    public CarritoResponse actualizarCantidad(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long productoId,
            @Valid @RequestBody ActualizarCantidadRequest request) {
        return carritoService.actualizarCantidad(
                JwtUtils.extraerUsuarioId(jwt),
                productoId,
                request);
    }

    @DeleteMapping("/items/{productoId}")
    public CarritoResponse eliminarItem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long productoId) {
        return carritoService.eliminarItem(
                JwtUtils.extraerUsuarioId(jwt),
                productoId);
    }

    @DeleteMapping
    public ResponseEntity<Void> vaciar(@AuthenticationPrincipal Jwt jwt) {
        carritoService.vaciar(JwtUtils.extraerUsuarioId(jwt));
        return ResponseEntity.noContent().build();
    }
}