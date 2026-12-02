package cl.radiojugoseo.tienda.dto;

import jakarta.validation.constraints.Size;

public class CancelarPedidoRequest {

    @Size(max = 200, message = "El motivo no puede superar los 200 caracteres.")
    private String motivo;

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}