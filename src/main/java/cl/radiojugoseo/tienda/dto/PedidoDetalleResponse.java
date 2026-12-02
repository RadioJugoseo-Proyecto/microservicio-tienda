package cl.radiojugoseo.tienda.dto;

import cl.radiojugoseo.tienda.entity.PedidoDetalle;

public class PedidoDetalleResponse {

    private Long productoId;
    private String nombre;
    private Integer precioUnitario;
    private Integer cantidad;
    private Integer subtotal;

    public static PedidoDetalleResponse desdeEntidad(PedidoDetalle detalle) {
        PedidoDetalleResponse dto = new PedidoDetalleResponse();
        dto.productoId = detalle.getProducto().getId();
        dto.nombre = detalle.getProducto().getNombre();
        dto.precioUnitario = detalle.getPrecioUnitario();
        dto.cantidad = detalle.getCantidad();
        dto.subtotal = detalle.getPrecioUnitario() * detalle.getCantidad();
        return dto;
    }

    public Long getProductoId() {
        return productoId;
    }

    public String getNombre() {
        return nombre;
    }

    public Integer getPrecioUnitario() {
        return precioUnitario;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public Integer getSubtotal() {
        return subtotal;
    }
}