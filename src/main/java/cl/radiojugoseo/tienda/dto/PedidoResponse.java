package cl.radiojugoseo.tienda.dto;

import java.time.LocalDateTime;
import java.util.List;

import cl.radiojugoseo.tienda.entity.EstadoPedido;
import cl.radiojugoseo.tienda.entity.Pedido;

public class PedidoResponse {

    private Long id;
    private Long usuarioId;
    private LocalDateTime fechaCreacion;
    private EstadoPedido estado;
    private Integer total;
    private String motivoCancelacion;
    private List<PedidoDetalleResponse> detalles;

    public static PedidoResponse desdeEntidad(Pedido pedido) {
        PedidoResponse dto = new PedidoResponse();
        dto.id = pedido.getId();
        dto.usuarioId = pedido.getUsuarioId();
        dto.fechaCreacion = pedido.getFechaCreacion();
        dto.estado = pedido.getEstado();
        dto.total = pedido.getTotal();
        dto.motivoCancelacion = pedido.getMotivoCancelacion();
        dto.detalles = pedido.getDetalles()
                .stream()
                .map(PedidoDetalleResponse::desdeEntidad)
                .toList();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public Integer getTotal() {
        return total;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public List<PedidoDetalleResponse> getDetalles() {
        return detalles;
    }
}