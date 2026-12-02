package cl.radiojugoseo.tienda.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import cl.radiojugoseo.tienda.entity.EstadoPedido;

public class CambiarEstadoPedidoRequest {

    @NotNull(message = "El nuevo estado es obligatorio.")
    private EstadoPedido estado;

    @Size(max = 200, message = "El motivo no puede superar los 200 caracteres.")
    private String motivoCancelacion;

    public EstadoPedido getEstado() {
        return estado;
    }

    public void setEstado(EstadoPedido estado) {
        this.estado = estado;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public void setMotivoCancelacion(String motivoCancelacion) {
        this.motivoCancelacion = motivoCancelacion;
    }
}