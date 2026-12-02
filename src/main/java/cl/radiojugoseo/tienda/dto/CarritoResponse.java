package cl.radiojugoseo.tienda.dto;

import java.util.List;

import cl.radiojugoseo.tienda.entity.Carrito;

public class CarritoResponse {

    private Long id;
    private Long usuarioId;
    private List<CarritoItemResponse> items;
    private Integer total;

    public static CarritoResponse desdeEntidad(Carrito carrito) {
        CarritoResponse dto = new CarritoResponse();
        dto.id = carrito.getId();
        dto.usuarioId = carrito.getUsuarioId();
        dto.items = carrito.getItems()
                .stream()
                .map(CarritoItemResponse::desdeEntidad)
                .toList();
        dto.total = dto.items.stream()
                .mapToInt(CarritoItemResponse::getSubtotal)
                .sum();
        return dto;
    }

    public static CarritoResponse vacio(Long usuarioId) {
        CarritoResponse dto = new CarritoResponse();
        dto.id = null;
        dto.usuarioId = usuarioId;
        dto.items = List.of();
        dto.total = 0;
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public List<CarritoItemResponse> getItems() {
        return items;
    }

    public Integer getTotal() {
        return total;
    }
}